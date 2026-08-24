package cn.zzydd.mcmod.rick_technology.client.screen;

import cn.zzydd.mcmod.rick_technology.client.waypoint.WaypointColors;
import cn.zzydd.mcmod.rick_technology.network.WaypointMutationPayload;
import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypoint;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public final class PortalWaypointEditScreen extends Screen {
    private static final int WIDTH = 260;
    private static final int HEIGHT = 236;
    private final PortalWaypointListScreen parent;
    private final InteractionHand hand;
    private final PortalWaypoint original;
    private final boolean creating;
    private EditBox nameInput;
    private EditBox xInput;
    private EditBox yInput;
    private EditBox zInput;
    private List<ResourceLocation> dimensions = List.of();
    private int dimensionIndex;
    private boolean horizontal;
    private int color;
    private Button dimensionButton;
    private Button directionButton;
    private Button colorButton;

    public PortalWaypointEditScreen(PortalWaypointListScreen parent, InteractionHand hand,
                                    PortalWaypoint original, boolean creating) {
        super(Component.translatable(creating
                ? "gui.rick_technology.waypoint_create_title"
                : "gui.rick_technology.waypoint_edit_title"));
        this.parent = parent;
        this.hand = hand;
        this.original = original;
        this.creating = creating;
    }

    @Override
    protected void init() {
        String currentName = nameInput == null ? original.name() : nameInput.getValue();
        String currentX = xInput == null ? Integer.toString(original.x()) : xInput.getValue();
        String currentY = yInput == null ? Integer.toString(original.y()) : yInput.getValue();
        String currentZ = zInput == null ? Integer.toString(original.z()) : zInput.getValue();
        ResourceLocation currentDimension = dimensionButton == null ? original.dimension() : dimensions.get(dimensionIndex);
        boolean currentHorizontal = directionButton == null ? original.horizontal() : horizontal;
        int currentColor = colorButton == null ? original.color() : color;
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        nameInput = new EditBox(font, left + 72, top + 30, 174, 18, Component.empty());
        nameInput.setMaxLength(PortalWaypoint.MAX_NAME_LENGTH);
        nameInput.setValue(currentName);
        addRenderableWidget(nameInput);
        xInput = coordinateBox(left + 30, top + 67, currentX);
        yInput = coordinateBox(left + 105, top + 67, currentY);
        zInput = coordinateBox(left + 180, top + 67, currentZ);

        ArrayList<ResourceLocation> available = new ArrayList<>();
        if (minecraft != null && minecraft.getConnection() != null) {
            minecraft.getConnection().levels().stream().map(key -> key.location())
                    .sorted(Comparator.comparing(ResourceLocation::toString)).forEach(available::add);
        }
        if (!available.contains(currentDimension)) available.add(currentDimension);
        dimensions = List.copyOf(available);
        dimensionIndex = Math.max(0, dimensions.indexOf(currentDimension));
        dimensionButton = addRenderableWidget(Button.builder(dimensionText(), button -> {
            dimensionIndex = (dimensionIndex + 1) % dimensions.size();
            button.setMessage(dimensionText());
        }).bounds(left + 72, top + 97, 174, 20).build());

        horizontal = currentHorizontal;
        directionButton = addRenderableWidget(Button.builder(directionText(), button -> {
            horizontal = !horizontal;
            button.setMessage(directionText());
        }).bounds(left + 72, top + 123, 174, 20).build());

        color = currentColor;
        colorButton = addRenderableWidget(Button.builder(colorText(), button -> {
            color = (color + 1) % PortalWaypoint.COLOR_COUNT;
            button.setMessage(colorText());
        }).bounds(left + 72, top + 149, 174, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.confirm"), button -> save())
                .bounds(left + 42, top + 201, 78, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.cancel"), button -> cancel())
                .bounds(left + 140, top + 201, 78, 20).build());
    }

    private EditBox coordinateBox(int x, int y, String value) {
        EditBox box = new EditBox(font, x, y, 58, 18, Component.empty());
        box.setMaxLength(11);
        box.setFilter(text -> text.isEmpty() || text.equals("-") || text.matches("-?\\d+"));
        box.setValue(value);
        addRenderableWidget(box);
        return box;
    }

    private Component dimensionText() {
        return Component.literal(dimensions.get(dimensionIndex).toString());
    }

    private Component directionText() {
        return Component.translatable(horizontal
                ? "gui.rick_technology.terminal_horizontal"
                : "gui.rick_technology.terminal_vertical");
    }

    private Component colorText() {
        return Component.translatable("gui.rick_technology.waypoint_color_value", color + 1);
    }

    private void save() {
        try {
            String name = nameInput.getValue().trim();
            if (name.isEmpty()) throw new IllegalArgumentException();
            PacketDistributor.sendToServer(new WaypointMutationPayload(
                    creating ? WaypointMutationPayload.Action.CREATE : WaypointMutationPayload.Action.UPDATE,
                    hand, original.id(), name, Integer.parseInt(xInput.getValue()),
                    Integer.parseInt(yInput.getValue()), Integer.parseInt(zInput.getValue()),
                    dimensions.get(dimensionIndex), horizontal, color));
            minecraft.setScreen(parent);
        } catch (IllegalArgumentException ignored) {
            if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(
                    Component.translatable("message.rick_technology.invalid_waypoint"), true);
        }
    }

    private boolean changed() {
        try {
            return !nameInput.getValue().trim().equals(original.name())
                    || Integer.parseInt(xInput.getValue()) != original.x()
                    || Integer.parseInt(yInput.getValue()) != original.y()
                    || Integer.parseInt(zInput.getValue()) != original.z()
                    || !dimensions.get(dimensionIndex).equals(original.dimension())
                    || horizontal != original.horizontal() || color != original.color();
        } catch (NumberFormatException ignored) {
            return true;
        }
    }

    private void cancel() {
        if (!changed()) minecraft.setScreen(parent);
        else minecraft.setScreen(new ClearConfirmScreen(confirmed -> minecraft.setScreen(confirmed ? parent : this),
                Component.translatable("gui.rick_technology.waypoint_discard_title"),
                Component.translatable("gui.rick_technology.waypoint_discard_prompt")));
    }

    @Override
    public void onClose() { cancel(); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x88000000);
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xF0131B22);
        graphics.fill(left + 3, top + 3, left + WIDTH - 3, top + HEIGHT - 3, 0xFF24343D);
        graphics.drawString(font, title, left + 10, top + 10, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.waypoint_name"), left + 12, top + 35, 0xFFB9CED7, false);
        graphics.drawString(font, "X", left + 18, top + 72, 0xFFFFFFFF, false);
        graphics.drawString(font, "Y", left + 93, top + 72, 0xFFFFFFFF, false);
        graphics.drawString(font, "Z", left + 168, top + 72, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.dimension"), left + 12, top + 103, 0xFFB9CED7, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.waypoint_direction"), left + 12, top + 129, 0xFFB9CED7, false);
        graphics.fill(left + 14, top + 154, left + 27, top + 167, WaypointColors.argb(color));
        graphics.drawString(font, Component.translatable("gui.rick_technology.waypoint_color"), left + 32, top + 156, 0xFFB9CED7, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.waypoint_created",
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(original.createdAt()))),
                left + 12, top + 179, 0xFFB9CED7, false);
        super.render(graphics, mouseX, mouseY, partialTick);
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
}
