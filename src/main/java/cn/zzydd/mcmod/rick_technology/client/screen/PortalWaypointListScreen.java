package cn.zzydd.mcmod.rick_technology.client.screen;

import cn.zzydd.mcmod.rick_technology.client.waypoint.WaypointColors;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.network.WaypointListRequestPayload;
import cn.zzydd.mcmod.rick_technology.network.WaypointMutationPayload;
import cn.zzydd.mcmod.rick_technology.network.WaypointOrderPayload;
import cn.zzydd.mcmod.rick_technology.network.ModNetworking;
import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypoint;
import cn.zzydd.mcmod.rick_technology.waypoint.WaypointSortMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PortalWaypointListScreen extends Screen {
    private static final int WIDTH = 360;
    private static final int HEIGHT = 242;
    private static final int ROW_HEIGHT = 22;
    private final PortalGunScreen parent;
    private final InteractionHand hand;
    private final PortalGunTier tier;
    private final boolean defaultHorizontal;
    private final List<PortalWaypoint> waypoints = new ArrayList<>();
    private EditBox search;
    private WaypointSortMode sortMode = WaypointSortMode.TIME;
    private boolean descending = true;
    private int scroll;
    private int maximum = 100;
    private Button customSortButton;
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
                button -> createWaypoint()).bounds(left + 10, top + 30, 58, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.portal_history"),
                button -> minecraft.setScreen(new PortalHistoryScreen(this, parent, hand)))
                .bounds(left + 70, top + 30, 58, 20).build());
        search = new EditBox(font, left + 130, top + 30, 74, 20,
                Component.translatable("gui.rick_technology.waypoint_search"));
        search.setHint(Component.translatable("gui.rick_technology.waypoint_search"));
        search.setResponder(value -> scroll = 0);
        addRenderableWidget(search);
        customSortButton = addRenderableWidget(Button.builder(sortText(WaypointSortMode.CUSTOM),
                button -> selectSort(WaypointSortMode.CUSTOM)).bounds(left + 206, top + 30, 46, 20).build());
        nameSortButton = addRenderableWidget(Button.builder(sortText(WaypointSortMode.NAME),
                button -> selectSort(WaypointSortMode.NAME)).bounds(left + 254, top + 30, 46, 20).build());
        timeSortButton = addRenderableWidget(Button.builder(sortText(WaypointSortMode.TIME),
                button -> selectSort(WaypointSortMode.TIME)).bounds(left + 302, top + 30, 48, 20).build());
        ModNetworking.channel().sendToServer(new WaypointListRequestPayload(hand));
    }

    public void acceptWaypoints(int maximum, WaypointSortMode sortMode,
                                boolean descending, List<PortalWaypoint> entries) {
        this.maximum = maximum;
        this.sortMode = sortMode;
        this.descending = descending;
        waypoints.clear();
        waypoints.addAll(entries);
        updateSortButtons();
        clampScroll();
    }

    private Component sortText(WaypointSortMode mode) {
        String key = switch (mode) {
            case CUSTOM -> "gui.rick_technology.sort_custom";
            case NAME -> "gui.rick_technology.sort_name";
            case TIME -> "gui.rick_technology.sort_time";
        };
        String arrow = sortMode == mode && mode != WaypointSortMode.CUSTOM
                ? (descending ? "▼" : "▲") : "";
        return Component.translatable(key, arrow);
    }

    private void selectSort(WaypointSortMode mode) {
        if (sortMode == mode && mode != WaypointSortMode.CUSTOM) descending = !descending;
        else {
            sortMode = mode;
            descending = mode == WaypointSortMode.TIME;
        }
        updateSortButtons();
        scroll = 0;
        ModNetworking.channel().sendToServer(new WaypointOrderPayload(WaypointOrderPayload.Action.SET_SORT,
                hand, WaypointMutationPayload.NEW_ID, sortMode, descending));
    }

    private void updateSortButtons() {
        if (customSortButton == null) return;
        customSortButton.setMessage(sortText(WaypointSortMode.CUSTOM));
        nameSortButton.setMessage(sortText(WaypointSortMode.NAME));
        timeSortButton.setMessage(sortText(WaypointSortMode.TIME));
    }

    private List<PortalWaypoint> visibleEntries() {
        String filter = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        var stream = waypoints.stream().filter(entry -> entry.name().toLowerCase(Locale.ROOT).contains(filter));
        if (sortMode == WaypointSortMode.CUSTOM) return stream.toList();
        Comparator<PortalWaypoint> comparator = sortMode == WaypointSortMode.TIME
                ? Comparator.comparingLong(PortalWaypoint::createdAt)
                : Comparator.comparing(PortalWaypoint::name, String.CASE_INSENSITIVE_ORDER);
        if (descending) comparator = comparator.reversed();
        return stream.sorted(comparator).toList();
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

    private boolean canMove(PortalWaypoint entry, int direction) {
        if (sortMode != WaypointSortMode.CUSTOM || search == null || !search.getValue().isBlank()) return false;
        int index = waypoints.indexOf(entry);
        return index >= 0 && index + direction >= 0 && index + direction < waypoints.size();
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
            if (mouseX >= left + 186 && mouseX < left + 204 && canMove(entry, -1)) {
                playButtonSound();
                ModNetworking.channel().sendToServer(new WaypointOrderPayload(WaypointOrderPayload.Action.MOVE_UP,
                        hand, entry.id(), sortMode, descending));
                return true;
            }
            if (mouseX >= left + 206 && mouseX < left + 224 && canMove(entry, 1)) {
                playButtonSound();
                ModNetworking.channel().sendToServer(new WaypointOrderPayload(WaypointOrderPayload.Action.MOVE_DOWN,
                        hand, entry.id(), sortMode, descending));
                return true;
            }
            if (mouseX >= left + 226 && mouseX < left + 266) {
                playButtonSound();
                parent.applyWaypoint(entry);
                minecraft.setScreen(parent);
                return true;
            }
            if (mouseX >= left + 268 && mouseX < left + 306) {
                playButtonSound();
                minecraft.setScreen(new PortalWaypointEditScreen(this, hand, entry, false));
                return true;
            }
            if (mouseX >= left + 308 && mouseX < left + 350) {
                playButtonSound();
                minecraft.setScreen(new ClearConfirmScreen(confirmed -> {
                    minecraft.setScreen(this);
                    if (confirmed) ModNetworking.channel().sendToServer(new WaypointMutationPayload(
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
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll -= (int)Math.signum(delta);
        clampScroll();
        return true;
    }

    private void clampScroll() { scroll = Mth.clamp(scroll, 0, Math.max(0, visibleEntries().size() - 6)); }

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
            graphics.fill(left + 10, y, left + 350, y + 19, 0xFF10191E);
            graphics.fill(left + 15, y + 5, left + 24, y + 14, WaypointColors.argb(entry.color()));
            graphics.drawString(font, font.plainSubstrByWidth(entry.name(), 150), left + 29, y + 6,
                    WaypointColors.argb(entry.color()), false);
            drawMiniButton(graphics, left + 186, y, 18, Component.literal("▲"), canMove(entry, -1));
            drawMiniButton(graphics, left + 206, y, 18, Component.literal("▼"), canMove(entry, 1));
            drawMiniButton(graphics, left + 226, y, 40, Component.translatable("gui.rick_technology.select"), true);
            drawMiniButton(graphics, left + 268, y, 38, Component.translatable("gui.rick_technology.edit"), true);
            drawMiniButton(graphics, left + 308, y, 42, Component.translatable("gui.rick_technology.delete"), true);
        }
        graphics.drawString(font, Component.translatable("gui.rick_technology.waypoint_count",
                waypoints.size(), maximum), left + 10, top + 220, 0xFFB9CED7, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawMiniButton(GuiGraphics graphics, int x, int y, int width, Component text, boolean active) {
        graphics.fill(x, y, x + width, y + 19, active ? 0xFF56636A : 0xFF303A3F);
        graphics.drawCenteredString(font, text, x + width / 2, y + 6, active ? 0xFFFFFFFF : 0xFF7C858A);
    }

    private void playButtonSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public void renderBackground(GuiGraphics graphics) {
        // The panel draws its own clear dim layer before Screen.render() is called.
        // Keeping this empty prevents Screen.render() from applying the vanilla blur a second time.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
