package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology_btc.menu.ExternalPlayerInventoryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class ExternalPlayerInventoryScreen extends AbstractContainerScreen<ExternalPlayerInventoryMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "minecraft", "textures/gui/container/generic_54.png");
    public ExternalPlayerInventoryScreen(ExternalPlayerInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageHeight = 185; inventoryLabelY = 91;
    }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, 4 * 18 + 17);
        graphics.blit(TEXTURE, leftPos, topPos + 4 * 18 + 17, 0, 126, imageWidth, 96);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY);
    }
}
