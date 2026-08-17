package cn.zzydd.mcmod.rick_technology.client.screen;

import cn.zzydd.mcmod.rick_technology.client.waypoint.WaypointColors;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.network.WaypointListRequestPayload;
import cn.zzydd.mcmod.rick_technology.network.WaypointMutationPayload;
import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypoint;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PortalWaypointListScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 220;
    private static final int ROW_HEIGHT = 22;
    private final PortalGunScreen parent;
    private final InteractionHand hand;
    private final PortalGunTier tier;
    private final boolean defaultHorizontal;
    private final List<PortalWaypoint> waypoints = new ArrayList<>();
    private EditBox search;
    private boolean sortByTime = true;
    private boolean descending = true;
    private int scroll;
    private int maximum = 100;
    private Button nameSortButton;
    private Button timeSortButton;

    public PortalWaypointListScreen(PortalGunScreen parent, InteractionHand hand,
                                    PortalGunTier tier, boolean defaultHorizontal) {
        super(Component.translatable("gui.rick_technology.waypoints"));
        this.parent = parent;
        this.hand = hand;
        this.tier = tier;
        this.defaultHorizontal = defaultHorizontal;
    }

    public InteractionHand hand() { return hand; }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.waypoint_create"),
                        button -> createWaypoint()).bounds(left + 10, top + 30, 72, 20).build());
        search = new EditBox(font, left + 86, top + 30, 88, 20,
                Component.translatable("gui.rick_technology.waypoint_search"));
        search.setHint(Component.translatable("gui.rick_technology.waypoint_search"));
        search.setResponder(value -> scroll = 0);
        addRenderableWidget(search);
        nameSortButton = addRenderableWidget(Button.builder(nameSortText(), button -> {
            if (!sortByTime) descending = !descending; else { sortByTime = false; descending = false; }
            updateSortButtons();
        }).bounds(left + 178, top + 30, 52, 20).build());
        timeSortButton = addRenderableWidget(Button.builder(timeSortText(), button -> {
            if (sortByTime) descending = !descending; else { sortByTime = true; descending = true; }
            updateSortButtons();
        }).bounds(left + 234, top + 30, 56, 20).build());
        PacketDistributor.sendToServer(new WaypointListRequestPayload(hand));
    }

    public void acceptWaypoints(int maximum, List<PortalWaypoint> entries) {
        this.maximum = maximum;
        waypoints.clear();
        waypoints.addAll(entries);
        clampScroll();
    }

    private Component nameSortText() {
        return Component.translatable("gui.rick_technology.sort_name", !sortByTime ? arrow() : "");
    }

    private Component timeSortText() {
        return Component.translatable("gui.rick_technology.sort_time", sortByTime ? arrow() : "");
    }

    private String arrow() { return descending ? "▼" : "▲"; }

    private void updateSortButtons() {
        nameSortButton.setMessage(nameSortText());
        timeSortButton.setMessage(timeSortText());
        scroll = 0;
    }

    private List<PortalWaypoint> visibleEntries() {
        String filter = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        Comparator<PortalWaypoint> comparator = sortByTime
                ? Comparator.comparingLong(PortalWaypoint::createdAt)
                : Comparator.comparing(PortalWaypoint::name, String.CASE_INSENSITIVE_ORDER);
        if (descending) comparator = comparator.reversed();
        return waypoints.stream().filter(entry -> entry.name().toLowerCase(Locale.ROOT).contains(filter))
                .sorted(comparator).toList();
    }

    private void createWaypoint() {
        if (minecraft == null || minecraft.player == null || waypoints.size() >= maximum) return;
        int number = 1;
        while (containsDefaultName(number)) number++;
        String name = Component.translatable("gui.rick_technology.waypoint_default_name", number).getString();
        PortalWaypoint draft = new PortalWaypoint(WaypointMutationPayload.NEW_ID, name,
                minecraft.player.getBlockX(), minecraft.player.getBlockY(), minecraft.player.getBlockZ(),
                minecraft.player.level().dimension().location(), defaultHorizontal,
                WaypointColors.defaultFor(tier), System.currentTimeMillis());
        minecraft.setScreen(new PortalWaypointEditScreen(this, hand, draft, true));
    }

    private boolean containsDefaultName(int number) {
        String candidate = Component.translatable("gui.rick_technology.waypoint_default_name", number).getString();
        return waypoints.stream().anyMatch(entry -> entry.name().equals(candidate));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        List<PortalWaypoint> entries = visibleEntries();
        for (int row = 0; row < 6; row++) {
            int index = scroll + row;
            if (index >= entries.size()) break;
            int y = top + 58 + row * ROW_HEIGHT;
            if (mouseY < y || mouseY >= y + 19) continue;
            PortalWaypoint entry = entries.get(index);
            if (mouseX >= left + 180 && mouseX < left + 218) {
                playButtonSound();
                parent.applyWaypoint(entry);
                minecraft.setScreen(parent);
                return true;
            }
            if (mouseX >= left + 220 && mouseX < left + 256) {
                playButtonSound();
                minecraft.setScreen(new PortalWaypointEditScreen(this, hand, entry, false));
                return true;
            }
            if (mouseX >= left + 258 && mouseX < left + 290) {
                playButtonSound();
                minecraft.setScreen(new ClearConfirmScreen(confirmed -> {
                    minecraft.setScreen(this);
                    if (confirmed) PacketDistributor.sendToServer(new WaypointMutationPayload(
                            WaypointMutationPayload.Action.DELETE, hand, entry.id(), "", 0, 0, 0,
                            entry.dimension(), false, 0));
                }, Component.translatable("gui.rick_technology.waypoint_delete_title"),
                        Component.translatable("gui.rick_technology.waypoint_delete_prompt", entry.name())));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int)Math.signum(scrollY);
        clampScroll();
        return true;
    }

    private void clampScroll() { scroll = Math.clamp(scroll, 0, Math.max(0, visibleEntries().size() - 6)); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x88000000);
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xF0131B22);
        graphics.fill(left + 3, top + 3, left + WIDTH - 3, top + HEIGHT - 3, 0xFF24343D);
        graphics.drawString(font, title, left + 10, top + 11, 0xFFFFFFFF, false);
        List<PortalWaypoint> entries = visibleEntries();
        for (int row = 0; row < 6; row++) {
            int index = scroll + row;
            if (index >= entries.size()) break;
            PortalWaypoint entry = entries.get(index);
            int y = top + 58 + row * ROW_HEIGHT;
            graphics.fill(left + 10, y, left + 290, y + 19, 0xFF10191E);
            graphics.fill(left + 15, y + 5, left + 24, y + 14, WaypointColors.argb(entry.color()));
            graphics.drawString(font, font.plainSubstrByWidth(entry.name(), 145), left + 29, y + 6,
                    WaypointColors.argb(entry.color()), false);
            drawMiniButton(graphics, left + 180, y, 38, Component.translatable("gui.rick_technology.select"));
            drawMiniButton(graphics, left + 220, y, 36, Component.translatable("gui.rick_technology.edit"));
            drawMiniButton(graphics, left + 258, y, 32, Component.translatable("gui.rick_technology.delete"));
        }
        graphics.drawString(font, Component.translatable("gui.rick_technology.waypoint_count",
                waypoints.size(), maximum), left + 10, top + 198, 0xFFB9CED7, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawMiniButton(GuiGraphics graphics, int x, int y, int width, Component text) {
        graphics.fill(x, y, x + width, y + 19, 0xFF56636A);
        graphics.drawCenteredString(font, text, x + width / 2, y + 6, 0xFFFFFFFF);
    }

    private void playButtonSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The panel draws its own clear dim layer before Screen.render() is called.
        // Keeping this empty prevents Screen.render() from applying the vanilla blur a second time.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
