package cn.zzydd.mcmod.rick_technology.block.entity;

import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.menu.AetherCrystalGeneratorMenu;
import cn.zzydd.mcmod.rick_technology.registry.ModBlockEntities;
import cn.zzydd.mcmod.rick_technology.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.EnumMap;
import java.util.Map;

public final class AetherCrystalGeneratorBlockEntity extends BlockEntity implements MenuProvider, IEnergyStorage {
    public static final int CAPACITY = 2_000_000;
    public static final int GENERATION_RATE = 500;
    public static final int MAX_FUEL_ENERGY = 72_000_000;
    public static final int FUEL_LOAD_INTERVAL = 1;
    public static final int FUEL_SLOT = 0;
    public static final int CHARGE_SLOT = 1;

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FUEL_SLOT ? fuelTicks(stack) > 0 : stack.getItem() instanceof PortalGunItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == CHARGE_SLOT ? 1 : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int energy;
    private int fuelEnergyRemaining;
    private int fuelLoadCooldown;
    private boolean active;
    private long outputTick = Long.MIN_VALUE;
    private int gunOutputThisTick;
    private int externalOutputThisTick;
    private final Map<Direction, BlockCapabilityCache<IEnergyStorage, Direction>> neighborEnergyCaches =
            new EnumMap<>(Direction.class);
    @Nullable
    private UUID lastUserId;

    public AetherCrystalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AETHER_CRYSTAL_GENERATOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AetherCrystalGeneratorBlockEntity generator) {
        generator.resetOutputCounter(level.getGameTime());
        boolean wasActive = generator.active;
        if (generator.fuelLoadCooldown > 0) generator.fuelLoadCooldown--;
        generator.ensureFuelLoaded();
        generator.active = false;

        // Consumers always draw from the buffer first; generation replenishes it afterwards.
        if (generator.energy > 0) {
            generator.chargeGun();
            generator.pushToNeighbors();
        }

        if (generator.energy < CAPACITY && generator.fuelEnergyRemaining > 0) {
            int generated = Math.min(GENERATION_RATE,
                    Math.min(CAPACITY - generator.energy, generator.fuelEnergyRemaining));
            generator.energy += generated;
            generator.fuelEnergyRemaining -= generated;
            generator.active = generated > 0;
            if (generated > 0 && level instanceof ServerLevel serverLevel && generator.lastUserId != null) {
                ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(generator.lastUserId);
                if (player != null) {
                    ModAdvancements.grant(player, ModAdvancements.AETHER_ENERGY);
                    generator.lastUserId = null;
                }
            }
            generator.setChanged();
        }
        if (wasActive != generator.active) generator.setChanged();
    }

    private void ensureFuelLoaded() {
        if (fuelLoadCooldown > 0) return;
        ItemStack fuel = items.getStackInSlot(FUEL_SLOT);
        int addedEnergy = fuelEnergy(fuel);
        if (!fuel.isEmpty() && addedEnergy > 0
                && fuelEnergyRemaining <= MAX_FUEL_ENERGY - addedEnergy) {
            fuel.shrink(1);
            fuelEnergyRemaining += addedEnergy;
            fuelLoadCooldown = FUEL_LOAD_INTERVAL;
            setChanged();
        }
    }

    public static int fuelTicks(ItemStack stack) {
        if (stack.is(ModItems.AETHER_CRYSTAL.get())) return 12_000;
        if (stack.is(ModItems.SUB_AETHER_CRYSTAL.get())) return 48_000;
        if (stack.is(ModItems.SUPER_AETHER_CRYSTAL.get())) return 144_000;
        return 0;
    }

    public static int fuelEnergy(ItemStack stack) {
        return fuelTicks(stack) * GENERATION_RATE;
    }

    private void chargeGun() {
        ItemStack stack = items.getStackInSlot(CHARGE_SLOT);
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null) return;
        int available = Math.min(energy, GENERATION_RATE - gunOutputThisTick);
        int sent = storage.receiveEnergy(available, false);
        if (sent > 0) {
            energy -= sent;
            gunOutputThisTick += sent;
            setChanged();
        }
    }

    private void pushToNeighbors() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        ensureNeighborEnergyCaches(serverLevel);
        for (Direction direction : Direction.values()) {
            int available = availableExternalOutput();
            if (available <= 0) break;
            IEnergyStorage target = neighborEnergyCaches.get(direction).getCapability();
            if (target != null && target.canReceive()) consumeExternalOutput(target.receiveEnergy(available, false));
        }
    }

    private void ensureNeighborEnergyCaches(ServerLevel serverLevel) {
        if (!neighborEnergyCaches.isEmpty()) return;
        for (Direction direction : Direction.values()) {
            neighborEnergyCaches.put(direction, BlockCapabilityCache.create(
                    Capabilities.EnergyStorage.BLOCK,
                    serverLevel,
                    worldPosition.relative(direction),
                    direction.getOpposite(),
                    () -> !isRemoved(),
                    () -> {}));
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) ensureNeighborEnergyCaches(serverLevel);
    }

    private int availableExternalOutput() {
        return Math.min(energy, Math.max(0, GENERATION_RATE - externalOutputThisTick));
    }

    private void consumeExternalOutput(int amount) {
        amount = Math.min(amount, availableExternalOutput());
        if (amount <= 0) return;
        energy -= amount;
        externalOutputThisTick += amount;
        setChanged();
    }

    private void resetOutputCounter(long gameTime) {
        if (outputTick != gameTime) {
            outputTick = gameTime;
            gunOutputThisTick = 0;
            externalOutputThisTick = 0;
        }
    }

    public ItemStackHandler items() { return items; }
    public int burnTimeRemaining() { return fuelEnergyRemaining; }
    public int burnTimeTotal() { return MAX_FUEL_ENERGY; }
    public boolean active() { return active; }

    public void restoreStoredState(int storedEnergy, int fuelEnergy) {
        energy = Math.clamp(storedEnergy, 0, CAPACITY);
        fuelEnergyRemaining = Math.clamp(fuelEnergy, 0, MAX_FUEL_ENERGY);
        fuelLoadCooldown = 0;
        setChanged();
    }

    public void recordUser(ServerPlayer player) {
        lastUserId = player.getUUID();
    }

    public SimpleContainer asContainer() {
        SimpleContainer container = new SimpleContainer(items.getSlots());
        for (int slot = 0; slot < items.getSlots(); slot++) container.setItem(slot, items.getStackInSlot(slot));
        return container;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.rick_technology.aether_crystal_generator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AetherCrystalGeneratorMenu(id, inventory, this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.clamp(tag.getInt("Energy"), 0, CAPACITY);
        if (tag.contains("FuelEnergy")) {
            fuelEnergyRemaining = Math.clamp(tag.getInt("FuelEnergy"), 0, MAX_FUEL_ENERGY);
        } else {
            // Preserve generators placed during the initial test build, where fuel was stored as ticks.
            fuelEnergyRemaining = (int) Math.clamp(
                    (long) Math.max(0, tag.getInt("BurnTime")) * GENERATION_RATE, 0L, (long) MAX_FUEL_ENERGY);
        }
        fuelLoadCooldown = Math.clamp(tag.getInt("FuelLoadCooldown"), 0, FUEL_LOAD_INTERVAL);
        items.deserializeNBT(registries, tag.getCompound("Inventory"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.putInt("FuelEnergy", fuelEnergyRemaining);
        tag.putInt("FuelLoadCooldown", fuelLoadCooldown);
        tag.put("Inventory", items.serializeNBT(registries));
    }

    @Override public int receiveEnergy(int maxReceive, boolean simulate) { return 0; }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (level != null) resetOutputCounter(level.getGameTime());
        int extracted = Math.min(Math.max(0, maxExtract), availableExternalOutput());
        if (!simulate) consumeExternalOutput(extracted);
        return extracted;
    }

    @Override public int getEnergyStored() { return energy; }
    @Override public int getMaxEnergyStored() { return CAPACITY; }
    @Override public boolean canExtract() { return true; }
    @Override public boolean canReceive() { return false; }
}
