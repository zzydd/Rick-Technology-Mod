package cn.zzydd.mcmod.rick_technology.client.screen;

import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryStore;
import cn.zzydd.mcmod.rick_technology.network.PortalHistoryListRequestPayload;
import cn.zzydd.mcmod.rick_technology.network.PortalHistoryMutationPayload;
import cn.zzydd.mcmod.rick_technology.portal.PortalStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class PortalHistoryScreen extends Screen {
    private static final int WIDTH = 380;
    private static final int HEIGHT = 242;
    private static final int ROW_HEIGHT = 34;
    private static final int VISIBLE_ROWS = 5;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private final PortalWaypointListScreen parent;
    private final PortalGunScreen gunScreen;
    private final InteractionHand hand;
    private final List<PortalHistoryEntry> entries = new ArrayList<>();
    private int scroll;
    private int totalEntries;
    private boolean requestInFlight;

    public PortalHistoryScreen(PortalWaypointListScreen parent, PortalGunScreen gunScreen, InteractionHand hand) {
        super(Component.translatable("gui.rick_technology.portal_history_title"));
        this.parent = parent;
        this.gunScreen = gunScreen;
        this.hand = hand;
    }

    public InteractionHand hand() { return hand; }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.history_clear"), button -> {
            if (entries.isEmpty()) return;
            minecraft.setScreen(new ClearConfirmScreen(confirmed -> {
                minecraft.setScreen(this);
                if (confirmed) PacketDistributor.sendToServer(new PortalHistoryMutationPayload(
                        PortalHistoryMutationPayload.Action.CLEAR, hand, PortalHistoryMutationPayload.NO_ID));
            }, Component.translatable("gui.rick_technology.history_clear_title"),
                    Component.translatable("gui.rick_technology.history_clear_prompt")));
        }).bounds(left + 300, top + 8, 70, 20).build());
        requestPage(0);
    }

    public void acceptPage(int offset, int total, List<PortalHistoryEntry> received) {
        requestInFlight = false;
        totalEntries = Math.max(0, total);
        if (offset == 0) {
            entries.clear();
            entries.addAll(received);
        } else if (offset == entries.size()) {
            entries.addAll(received);
        } else if (offset > entries.size()) {
            requestPage(0);
        }
        clampScroll();
    }

    private void requestPage(int offset) {
        if (requestInFlight) return;
        requestInFlight = true;
        PacketDistributor.sendToServer(new PortalHistoryListRequestPayload(hand, Math.max(0, offset)));
    }

    private void requestNextPageIfNeeded() {
        if (!requestInFlight && entries.size() < totalEntries
                && scroll + VISIBLE_ROWS >= entries.size()) {
            requestPage(entries.size());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = scroll + row;
            if (index >= entries.size()) break;
            int y = top + 38 + row * ROW_HEIGHT;
            if (mouseY < y || mouseY >= y + 30) continue;
            PortalHistoryEntry entry = entries.get(index);
            if (mouseX >= left + 208 && mouseX < left + 248) {
                playButtonSound();
                minecraft.setScreen(new PortalHistoryDetailScreen(this, entry));
                return true;
            }
            if (mouseX >= left + 250 && mouseX < left + 284) {
                if (!canApply(entry.source())) return true;
                playButtonSound();
                gunScreen.applyHistoryEndpoint(entry.source());
                minecraft.setScreen(gunScreen);
                return true;
            }
            if (mouseX >= left + 286 && mouseX < left + 320) {
                if (!canApply(entry.destination())) return true;
                playButtonSound();
                gunScreen.applyHistoryEndpoint(entry.destination());
                minecraft.setScreen(gunScreen);
                return true;
            }
            if (mouseX >= left + 322 && mouseX < left + 350) {
                playButtonSound();
                minecraft.setScreen(new ClearConfirmScreen(confirmed -> {
                    minecraft.setScreen(this);
                    if (confirmed) PacketDistributor.sendToServer(new PortalHistoryMutationPayload(
                            PortalHistoryMutationPayload.Action.DELETE, hand, entry.id()));
                }, Component.translatable("gui.rick_technology.history_delete_title"),
                        Component.translatable("gui.rick_technology.history_delete_prompt")));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int)Math.signum(scrollY);
        clampScroll();
        requestNextPageIfNeeded();
        return true;
    }

    private void clampScroll() {
        scroll = Math.clamp(scroll, 0, Math.max(0, entries.size() - VISIBLE_ROWS));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x88000000);
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xF0131B22);
        graphics.fill(left + 3, top + 3, left + WIDTH - 3, top + HEIGHT - 3, 0xFF24343D);
        graphics.drawString(font, title, left + 10, top + 13, 0xFFFFFFFF, false);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = scroll + row;
            if (index >= entries.size()) break;
            PortalHistoryEntry entry = entries.get(index);
            int y = top + 38 + row * ROW_HEIGHT;
            graphics.fill(left + 10, y, left + 370, y + 30, 0xFF10191E);
            graphics.fill(left + 15, y + 5, left + 23, y + 25, styleColor(entry.style()));
            graphics.drawString(font, TIME_FORMAT.format(Instant.ofEpochMilli(entry.createdAt())),
                    left + 29, y + 11, 0xFFD5E4EA, false);
            drawMiniButton(graphics, left + 208, y + 5, 40,
                    Component.translatable("gui.rick_technology.history_detail"));
            drawMiniButton(graphics, left + 250, y + 5, 34,
                    Component.translatable("gui.rick_technology.history_source"), canApply(entry.source()));
            drawMiniButton(graphics, left + 286, y + 5, 34,
                    Component.translatable("gui.rick_technology.history_destination"), canApply(entry.destination()));
            drawMiniButton(graphics, left + 322, y + 5, 28, Component.literal("×"));
        }
        graphics.drawString(font, Component.translatable("gui.rick_technology.history_count",
                totalEntries, PortalHistoryStore.maximum()), left + 10, top + 218, 0xFFB9CED7, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private int styleColor(PortalStyle style) {
        return switch (style) {
            case BLUE -> 0xFF2FAEFF;
            case GREEN -> 0xFF62F04B;
            case YELLOW -> 0xFFFFD339;
        };
    }

    private void drawMiniButton(GuiGraphics graphics, int x, int y, int width, Component text) {
        drawMiniButton(graphics, x, y, width, text, true);
    }

    private void drawMiniButton(GuiGraphics graphics, int x, int y, int width, Component text, boolean active) {
        graphics.fill(x, y, x + width, y + 20, active ? 0xFF56636A : 0xFF343B3F);
        graphics.drawCenteredString(font, text, x + width / 2, y + 6,
                active ? 0xFFFFFFFF : 0xFF777777);
    }

    private boolean canApply(PortalHistoryEntry.Endpoint endpoint) {
        return gunScreen.portalGunTier() == PortalGunTier.EVIL_MORTY
                || !RickTechnologyApi.isExternalDimension(endpoint.dimension());
    }

    private void playButtonSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
