package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = RickTechnologyBeyondTheCurve.MOD_ID, value = Dist.CLIENT)
public final class BoundaryHud {
    private static final int PANEL_COLOR = 0x78000000;
    private static final long ABSOLUTE_BORDER = 30_000_000L;
    private static final long FAR_LANDS_WARNING = 33_554_000L;
    private static final long FAR_LANDS = 33_554_432L;
    private static final long CODE_LIMIT_WARNING = 2_147_483_000L;

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        long magnitude = Math.max(Math.abs((long)Math.floor(minecraft.player.getX())),
                Math.abs((long)Math.floor(minecraft.player.getZ())));
        String translationKey;
        if (magnitude >= CODE_LIMIT_WARNING) {
            translationKey = "hud.rick_technology_btc.near_code_limit";
        } else if (magnitude >= FAR_LANDS) {
            translationKey = "hud.rick_technology_btc.far_lands";
        } else if (magnitude >= FAR_LANDS_WARNING) {
            translationKey = "hud.rick_technology_btc.near_far_lands";
        } else if (magnitude >= ABSOLUTE_BORDER) {
            translationKey = "hud.rick_technology_btc.outside_absolute_border";
        } else if (!minecraft.level.getWorldBorder().isWithinBounds(minecraft.player.getBoundingBox())) {
            translationKey = "hud.rick_technology_btc.outside_world_border";
        } else {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        Component message = Component.translatable(translationKey);
        int width = minecraft.font.width(message);
        int centerX = graphics.guiWidth() / 2;
        int y = 12;
        graphics.fill(centerX - width / 2 - 7, y - 4, centerX + width / 2 + 7, y + 13, PANEL_COLOR);
        // The font shadow occupies one extra pixel below the glyphs, so a
        // one-pixel visual offset centers the complete rendered text in the panel.
        graphics.drawString(minecraft.font, message, centerX - width / 2, y + 1, 0xFFFFFFFF, true);

        int blockX = (int)Math.floor(minecraft.player.getX());
        int blockZ = (int)Math.floor(minecraft.player.getZ());
        if (!FarLandsNoiseCoordinates.isMapped(blockX, blockZ)) return;
        // Terrain here is vanilla noise sampled at these 64-bit coordinates.
        Component noise = Component.translatable("hud.rick_technology_btc.noise_coordinate",
                String.format(java.util.Locale.ROOT, "%,d", FarLandsNoiseCoordinates.map(blockX)),
                String.format(java.util.Locale.ROOT, "%,d", FarLandsNoiseCoordinates.map(blockZ)));
        int noiseWidth = minecraft.font.width(noise);
        int noiseY = y + 19;
        graphics.fill(centerX - noiseWidth / 2 - 7, noiseY - 4, centerX + noiseWidth / 2 + 7, noiseY + 13, PANEL_COLOR);
        graphics.drawString(minecraft.font, noise, centerX - noiseWidth / 2, noiseY + 1, 0xFFFFFFFF, true);
    }

    private BoundaryHud() {
    }
}
