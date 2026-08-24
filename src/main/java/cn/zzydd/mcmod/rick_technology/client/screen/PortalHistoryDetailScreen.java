package cn.zzydd.mcmod.rick_technology.client.screen;

import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.portal.PortalStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import cn.zzydd.mcmod.rick_technology.client.api.RickTechnologyClientApi;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class PortalHistoryDetailScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int BASE_HEIGHT = 236;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private final PortalHistoryScreen parent;
    private final PortalHistoryEntry entry;
    private Button backButton;

    public PortalHistoryDetailScreen(PortalHistoryScreen parent, PortalHistoryEntry entry) {
        super(Component.translatable("gui.rick_technology.history_detail_title"));
        this.parent = parent;
        this.entry = entry;
    }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2;
        int panelHeight = panelHeight();
        int top = (height - panelHeight) / 2;
        backButton = addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.history_back"),
                button -> minecraft.setScreen(parent)).bounds(left + 105, top + panelHeight - 32, 90, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x88000000);
        int panelHeight = panelHeight();
        int left = (width - WIDTH) / 2;
        int top = (height - panelHeight) / 2;
        if (backButton != null) backButton.setY(top + panelHeight - 32);
        graphics.fill(left, top, left + WIDTH, top + panelHeight, 0xF0131B22);
        graphics.fill(left + 3, top + 3, left + WIDTH - 3, top + panelHeight - 3, 0xFF24343D);
        graphics.drawString(font, title, left + 12, top + 11, 0xFFFFFFFF, false);

        graphics.fill(left + 12, top + 30, left + 288, top + 62, 0xFF10191E);
        graphics.fill(left + 18, top + 37, left + 29, top + 55, styleColor(entry.style()));
        graphics.drawString(font, Component.translatable("gui.rick_technology.history_style",
                Component.translatable(styleKey(entry.style()))), left + 36, top + 35, 0xFFD5E4EA, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.history_created",
                TIME_FORMAT.format(Instant.ofEpochMilli(entry.createdAt()))),
                left + 36, top + 48, 0xFFB9CED7, false);

        int sourceY = top + 69;
        drawEndpoint(graphics, left + 12, sourceY,
                Component.translatable("gui.rick_technology.history_source_title"), entry.source());
        int destinationY = sourceY + endpointHeight(entry.source()) + 6;
        drawEndpoint(graphics, left + 12, destinationY,
                Component.translatable("gui.rick_technology.history_destination_title"), entry.destination());
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawEndpoint(GuiGraphics graphics, int x, int y, Component heading,
                              PortalHistoryEntry.Endpoint endpoint) {
        var saveInfo = RickTechnologyClientApi.externalSaveDisplayInfo(endpoint.dimension());
        graphics.fill(x, y, x + 276, y + endpointHeight(endpoint), 0xFF10191E);
        graphics.drawString(font, heading, x + 6, y + 5, 0xFFFFFFFF, false);
        Component dimension = Component.translatable("gui.rick_technology.history_dimension",
                RickTechnologyClientApi.displayDimension(endpoint.dimension()).toString());
        graphics.drawString(font, font.plainSubstrByWidth(dimension.getString(), 260),
                x + 6, y + 18, 0xFFB9CED7, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.history_coordinates",
                endpoint.x(), endpoint.y(), endpoint.z()), x + 6, y + 31, 0xFFB9CED7, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.history_direction",
                Component.translatable(endpoint.horizontal()
                        ? "gui.rick_technology.history_horizontal"
                        : "gui.rick_technology.history_vertical")), x + 6, y + 44, 0xFFB9CED7, false);
        saveInfo.ifPresent(info -> {
            Component saveName = Component.translatable("gui.rick_technology.history_save_name", info.name());
            Component folder = Component.translatable("gui.rick_technology.history_save_folder", info.folder());
            graphics.drawString(font, font.plainSubstrByWidth(saveName.getString(), 260),
                    x + 6, y + 57, 0xFFB9CED7, false);
            graphics.drawString(font, font.plainSubstrByWidth(folder.getString(), 260),
                    x + 6, y + 70, 0xFFB9CED7, false);
        });
    }

    private int endpointHeight(PortalHistoryEntry.Endpoint endpoint) {
        return RickTechnologyClientApi.externalSaveDisplayInfo(endpoint.dimension()).isPresent() ? 83 : 57;
    }

    private int panelHeight() {
        return BASE_HEIGHT + endpointHeight(entry.source()) - 57 + endpointHeight(entry.destination()) - 57;
    }

    private String styleKey(PortalStyle style) {
        return switch (style) {
            case BLUE -> "gui.rick_technology.history_style_blue";
            case GREEN -> "gui.rick_technology.history_style_green";
            case YELLOW -> "gui.rick_technology.history_style_yellow";
        };
    }

    private int styleColor(PortalStyle style) {
        return switch (style) {
            case BLUE -> 0xFF2FAEFF;
            case GREEN -> 0xFF62F04B;
            case YELLOW -> 0xFFFFD339;
        };
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
