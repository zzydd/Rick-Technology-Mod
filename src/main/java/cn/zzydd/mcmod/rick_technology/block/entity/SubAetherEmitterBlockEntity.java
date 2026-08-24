package cn.zzydd.mcmod.rick_technology.block.entity;

import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.menu.SubAetherEmitterMenu;
import cn.zzydd.mcmod.rick_technology.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import cn.zzydd.mcmod.rick_technology.world.SubAetherInterference;
import cn.zzydd.mcmod.rick_technology.portal.PortalPairService;

public final class SubAetherEmitterBlockEntity extends BlockEntity implements MenuProvider, IEnergyStorage {
    private int energy;
    private int radius;
    private boolean active;
    private boolean interferenceScanRequired = true;
    private EmitterRedstoneMode redstoneMode = EmitterRedstoneMode.IGNORED;

    public SubAetherEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUB_AETHER_EMITTER.get(), pos, state);
        radius = tier().defaultRadius();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SubAetherEmitterBlockEntity emitter) {
        int capacity = emitter.tier().capacity();
        if (emitter.energy > capacity) {
            emitter.energy = capacity;
            emitter.setChanged();
        }
        if (emitter.radius < emitter.tier().minRadius()
                || emitter.radius > ServerConfig.maxEmitterRadius(emitter.tier())) {
            emitter.setRadius(emitter.radius);
        }
        int cost = emitter.energyCost();
        boolean wasActive = emitter.active;
        emitter.active = emitter.energy >= cost && emitter.redstoneMode.allowsOperation(level, pos);
        if (emitter.active) {
            emitter.energy -= cost;
            emitter.setChanged();
            if (!wasActive || emitter.interferenceScanRequired) {
                PortalPairService.closeInterferedPortals(
                        level, pos.getCenter(), emitter.radius, emitter.tier().blocksAllPortalGuns());
                emitter.interferenceScanRequired = false;
            }
        } else if (wasActive) {
            emitter.interferenceScanRequired = true;
            emitter.setChanged();
        }
    }

    public int radius() { return radius; }
    public boolean active() { return active; }
    public EmitterRedstoneMode redstoneMode() { return redstoneMode; }
    public EmitterTier tier() {
        return getBlockState().is(cn.zzydd.mcmod.rick_technology.registry.ModBlocks.SUPER_AETHER_EMITTER.get())
                ? EmitterTier.SUPER_AETHER : EmitterTier.SUB_AETHER;
    }
    public int energyCost() { return tier().energyCost(radius); }

    public void setRadius(int radius) {
        this.radius = Math.clamp(radius, tier().minRadius(), ServerConfig.maxEmitterRadius(tier()));
        interferenceScanRequired = true;
        setChanged();
    }

    public void setRedstoneMode(EmitterRedstoneMode redstoneMode) {
        this.redstoneMode = redstoneMode;
        interferenceScanRequired = true;
        setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            active = false;
            interferenceScanRequired = true;
            SubAetherInterference.register(this);
        }
    }

    @Override
    public void setRemoved() {
        SubAetherInterference.unregister(this);
        super.setRemoved();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(tier() == EmitterTier.SUPER_AETHER
                ? "container.rick_technology.super_aether_emitter"
                : "container.rick_technology.sub_aether_emitter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SubAetherEmitterMenu(containerId, inventory, this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.clamp(tag.getInt("Energy"), 0, tier().capacity());
        int loadedRadius = tag.contains("Radius") ? tag.getInt("Radius") : tier().defaultRadius();
        radius = Math.clamp(loadedRadius, tier().minRadius(), ServerConfig.maxEmitterRadius(tier()));
        active = false;
        interferenceScanRequired = true;
        redstoneMode = EmitterRedstoneMode.byId(tag.getInt("RedstoneMode"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.putInt("Radius", radius);
        tag.putInt("RedstoneMode", redstoneMode.ordinal());
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = Math.min(Math.max(0, maxReceive), Math.max(0, tier().capacity() - energy));
        if (!simulate && received > 0) {
            energy += received;
            setChanged();
        }
        return received;
    }

    @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
    @Override public int getEnergyStored() { return energy; }
    @Override public int getMaxEnergyStored() { return tier().capacity(); }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return true; }
}
