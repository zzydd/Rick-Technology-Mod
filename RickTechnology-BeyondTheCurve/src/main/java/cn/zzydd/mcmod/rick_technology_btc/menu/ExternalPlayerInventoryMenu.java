package cn.zzydd.mcmod.rick_technology_btc.menu;

import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import cn.zzydd.mcmod.rick_technology_btc.registry.BtcMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ExternalPlayerInventoryMenu extends AbstractContainerMenu {
    private final Container external;
    private final Inventory playerInventory;
    private final int initialHash;

    public ExternalPlayerInventoryMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(36));
    }

    public ExternalPlayerInventoryMenu(int id, Inventory inventory, Container external) {
        super(BtcMenus.EXTERNAL_PLAYER_INVENTORY.get(), id);
        this.external = external;
        this.playerInventory = inventory;
        checkContainerSize(external, 36);
        external.startOpen(inventory.player);
        for (int row = 0; row < 4; row++) for (int column = 0; column < 9; column++)
            addSlot(new Slot(external, column + row * 9, 8 + column * 18, 18 + row * 18));
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 103 + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, 8 + column * 18, 161));
        initialHash = hash(external);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem(); result = stack.copy();
            if (index < 36) {
                if (!moveItemStackTo(stack, 36, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, 36, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        }
        return result;
    }

    @Override public boolean stillValid(Player player) { return ExternalWorldManager.hasMount(player.getServer()); }

    @Override public void removed(Player player) {
        super.removed(player);
        external.stopOpen(player);
        if (player instanceof ServerPlayer serverPlayer && hash(external) != initialHash)
            ExternalWorldManager.saveExternalInventory(serverPlayer, external);
    }

    private static int hash(Container container) {
        int hash = 1;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            hash = 31 * hash + (stack.isEmpty() ? 0
                    : stack.getItem().hashCode() * 31 + (stack.getTag() == null ? 0 : stack.getTag().hashCode()));
        }
        return hash;
    }
}
