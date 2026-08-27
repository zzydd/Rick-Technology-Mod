package cn.zzydd.mcmod.rick_technology.menu;

import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

public final class PortalGunMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final InteractionHand hand;
    private final PortalGunTier tier;
    private final PortalGunData.Target initialTarget;
    private final int initialSourcePortalDistance;
    private final SplitIntData energyData;
    private final DataSlot fluidData = DataSlot.standalone();

    public PortalGunMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)],
                new PortalGunData.Target(buffer.readInt(), buffer.readInt(), buffer.readInt(),
                        buffer.readResourceLocation(), buffer.readBoolean()), buffer.readVarInt());
    }

    public PortalGunMenu(int id, Inventory inventory, InteractionHand hand, PortalGunData.Target initialTarget,
                         int initialSourcePortalDistance) {
        super(ModMenus.PORTAL_GUN.get(), id);
        this.inventory = inventory;
        this.hand = hand;
        ItemStack stack = inventory.player.getItemInHand(hand);
        this.tier = stack.getItem() instanceof PortalGunItem gun ? gun.tier() : PortalGunTier.PROTOTYPE;
        this.initialTarget = initialTarget;
        this.initialSourcePortalDistance = Math.clamp(initialSourcePortalDistance,
                PortalGunData.minSourcePortalDistance(), PortalGunData.maxSourcePortalDistance());

        energyData = inventory.player.level().isClientSide
                ? SplitIntData.client(PortalGunData.energy(stack))
                : SplitIntData.server(() -> PortalGunData.energy(inventory.player.getItemInHand(hand)));
        addDataSlot(energyData.lowSlot());
        addDataSlot(energyData.highSlot());
        addDataSlot(fluidData).set(PortalGunData.fluid(stack));
    }

    public InteractionHand hand() { return hand; }
    public PortalGunTier tier() { return tier; }
    public PortalGunData.Target initialTarget() { return initialTarget; }
    public int initialSourcePortalDistance() { return initialSourcePortalDistance; }
    public int energy() { return energyData.get(); }
    public int fluid() { return fluidData.get(); }

    @Override
    public void broadcastChanges() {
        if (!inventory.player.level().isClientSide) {
            ItemStack gunStack = inventory.player.getItemInHand(hand);
            fluidData.set(PortalGunData.fluid(gunStack));
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand).getItem() instanceof PortalGunItem gun && gun.tier() == tier
                && (tier != PortalGunTier.RICK
                || !RickTechnologyApi.isExternalDimension(player.level().dimension().location()));
    }

}
