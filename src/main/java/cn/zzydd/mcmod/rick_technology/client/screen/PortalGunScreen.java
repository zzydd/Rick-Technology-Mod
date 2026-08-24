package cn.zzydd.mcmod.rick_technology.client.screen;

import cn.zzydd.mcmod.rick_technology.client.ClientGameEvents;
import cn.zzydd.mcmod.rick_technology.client.api.RickTechnologyClientApi;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.menu.PortalGunMenu;
import cn.zzydd.mcmod.rick_technology.network.SetPortalTargetPayload;
import cn.zzydd.mcmod.rick_technology.network.RandomPortalTargetRequestPayload;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.util.EnergyFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class PortalGunScreen extends AbstractContainerScreen<PortalGunMenu> {
    private EditBox xInput;
    private EditBox yInput;
    private EditBox zInput;
    private Button dimensionButton;
    private Button terminalDirectionButton;
    private EditBox sourcePortalDistanceInput;
    private Button confirmButton;
    private int confirmFeedbackTicks;
    private List<ResourceLocation> dimensions = List.of();
    private List<ResourceLocation> nativeDimensions = List.of();
    private Map<ResourceLocation, ResourceLocation> dimensionDisplayIds = Map.of();
    private int dimensionIndex;
    private boolean terminalHorizontal;
    private PortalGunData.Target draftTarget;
    private Integer draftSourcePortalDistance;

    public InteractionHand hand() { return menu.hand(); }

    public PortalGunScreen(PortalGunMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 250;
        imageHeight = 218;
    }

    @Override
    protected void init() {
        super.init();
        PortalGunData.Target target = draftTarget != null ? draftTarget : menu.initialTarget();
        int rowY = topPos + 91;
        xInput = coordinateBox(leftPos + 28, rowY, target.x());
        yInput = coordinateBox(leftPos + 99, rowY, target.y());
        zInput = coordinateBox(leftPos + 170, rowY, target.z());

        if (minecraft != null && minecraft.getConnection() != null) {
            dimensions = new ArrayList<>(minecraft.getConnection().levels().stream()
                    .map(key -> key.location()).sorted(Comparator.comparing(ResourceLocation::toString)).toList());
        }
        if (dimensions.isEmpty()) dimensions = new ArrayList<>(List.of(target.dimension()));
        else if (!dimensions.contains(target.dimension())) {
            ArrayList<ResourceLocation> expanded = new ArrayList<>(dimensions);
            expanded.add(target.dimension());
            dimensions = expanded;
        }
        // The client-side dimension list may contain synthetic extension dimensions
        // (external-save keys) the player has visited. The "current save" view must
        // only offer native dimensions; a synthetic key would otherwise be selected
        // and displayed under its original dimension name, silently targeting the
        // wrong save. displayDimension maps only synthetic keys away from identity.
        nativeDimensions = List.copyOf(dimensions.stream()
                .filter(id -> RickTechnologyClientApi.displayDimension(id).equals(id))
                .toList());
        dimensionIndex = Math.max(0, dimensions.indexOf(target.dimension()));
        dimensionButton = addRenderableWidget(Button.builder(dimensionName(), button -> cycleDimension())
                .bounds(leftPos + 28, topPos + 122, 194, 20).build());
        dimensionButton.active = menu.tier().crossDimensional();

        RickTechnologyClientApi.portalGunScreenExtension().initialize(this);

        terminalHorizontal = target.horizontal();
        sourcePortalDistanceInput = new EditBox(font, leftPos + 49, topPos + 154, 38, 18,
                Component.translatable("gui.rick_technology.source_portal_distance"));
        sourcePortalDistanceInput.setMaxLength(3);
        sourcePortalDistanceInput.setFilter(text -> text.isEmpty() || text.matches("\\d+"));
        sourcePortalDistanceInput.setValue(Integer.toString(draftSourcePortalDistance != null
                ? draftSourcePortalDistance : menu.initialSourcePortalDistance()));
        addRenderableWidget(sourcePortalDistanceInput);
        terminalDirectionButton = addRenderableWidget(Button.builder(terminalDirectionName(), button -> {
                    terminalHorizontal = !terminalHorizontal;
                    button.setMessage(terminalDirectionName());
                })
                .bounds(leftPos + 115, topPos + 153, 107, 20).build());

        confirmButton = addRenderableWidget(Button.builder(
                Component.translatable("gui.rick_technology.confirm"), button -> confirm())
                .bounds(leftPos + 45, topPos + 184, 76, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.rick_technology.waypoints"), button -> openWaypoints())
                .bounds(leftPos + 129, topPos + 184, 76, 20).build());
    }

    private EditBox coordinateBox(int x, int y, int value) {
        EditBox box = new EditBox(font, x, y, 51, 18, Component.empty());
        box.setMaxLength(11);
        box.setFilter(text -> text.isEmpty() || text.equals("-") || text.matches("-?\\d+"));
        box.setValue(Integer.toString(value));
        addRenderableWidget(box);
        return box;
    }

    private Component dimensionName() {
        ResourceLocation id = dimensions.get(Math.clamp(dimensionIndex, 0, dimensions.size() - 1));
        ResourceLocation displayId = RickTechnologyClientApi.displayDimension(
                dimensionDisplayIds.getOrDefault(id, id));
        String translationKey = "dimension.rick_technology." + displayId.getNamespace() + "."
                + displayId.getPath().replace('/', '.');
        return Component.translatable("gui.rick_technology.dimension_value",
                Component.translatable("format.rick_technology.white",
                        Component.translatableWithFallback(translationKey, displayId.toString())));
    }

    private void cycleDimension() {
        dimensionIndex = (dimensionIndex + 1) % dimensions.size();
        dimensionButton.setMessage(dimensionName());
    }

    private Component terminalDirectionName() {
        return Component.translatable(terminalHorizontal
                ? "gui.rick_technology.terminal_horizontal"
                : "gui.rick_technology.terminal_vertical");
    }

    private void confirm() {
        try {
            int x = Integer.parseInt(xInput.getValue());
            int y = Integer.parseInt(yInput.getValue());
            int z = Integer.parseInt(zInput.getValue());
            int sourcePortalDistance = parseSourcePortalDistance();
            draftSourcePortalDistance = sourcePortalDistance;
            sourcePortalDistanceInput.setValue(Integer.toString(sourcePortalDistance));
            ResourceLocation dimension = dimensions.get(dimensionIndex);
            PacketDistributor.sendToServer(new SetPortalTargetPayload(
                    menu.hand(), x, y, z, dimension, terminalHorizontal, sourcePortalDistance));
            setFocused(null);
            confirmButton.setMessage(Component.translatable("gui.rick_technology.submitted"));
            confirmFeedbackTicks = 20;
        } catch (NumberFormatException ignored) {
            if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(
                    Component.translatable("message.rick_technology.invalid_coordinate"), true);
        }
    }

    private void openWaypoints() {
        if (!captureDraft()) return;
        minecraft.setScreen(new PortalWaypointListScreen(this, menu.hand(), menu.tier(), terminalHorizontal));
    }

    private boolean captureDraft() {
        try {
            draftSourcePortalDistance = parseSourcePortalDistance();
            draftTarget = new PortalGunData.Target(Integer.parseInt(xInput.getValue()), Integer.parseInt(yInput.getValue()),
                    Integer.parseInt(zInput.getValue()), dimensions.get(dimensionIndex), terminalHorizontal);
            return true;
        } catch (NumberFormatException ignored) {
            if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(
                    Component.translatable("message.rick_technology.invalid_coordinate"), true);
            return false;
        }
    }

    private int parseSourcePortalDistance() {
        int distance = Integer.parseInt(sourcePortalDistanceInput.getValue());
        // Mirror the server's authoritative clamp (PortalGunData#setSourcePortalDistance /
        // PortalPlacementService#source): out-of-range values snap back to the nearest
        // allowed value instead of being rejected, like the emitter radius input.
        return Math.clamp(distance, PortalGunData.minSourcePortalDistance(),
                PortalGunData.maxSourcePortalDistance());
    }

    public void applyWaypoint(cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypoint waypoint) {
        draftTarget = new PortalGunData.Target(waypoint.x(), waypoint.y(), waypoint.z(),
                waypoint.dimension(), waypoint.horizontal());
    }

    public void applyHistoryEndpoint(PortalHistoryEntry.Endpoint endpoint) {
        draftTarget = new PortalGunData.Target(endpoint.x(), endpoint.y(), endpoint.z(),
                endpoint.dimension(), endpoint.horizontal());
    }

    public void acceptRandomTarget(ResourceLocation dimension, int x, int y, int z) {
        int index = dimensions.indexOf(dimension);
        if (index < 0) return;
        dimensionIndex = index;
        xInput.setValue(Integer.toString(x));
        yInput.setValue(Integer.toString(y));
        zInput.setValue(Integer.toString(z));
        dimensionButton.setMessage(dimensionName());
    }

    public PortalGunTier portalGunTier() {
        return menu.tier();
    }

    public int screenLeft() {
        return leftPos;
    }

    public int screenTop() {
        return topPos;
    }

    public <T extends net.minecraft.client.gui.components.AbstractWidget> T addExtensionWidget(T widget) {
        return addRenderableWidget(widget);
    }

    public void setDimensionButtonBounds(int x, int y, int width, int height) {
        dimensionButton.setX(x);
        dimensionButton.setY(y);
        dimensionButton.setWidth(width);
        dimensionButton.setHeight(height);
    }

    public ResourceLocation selectedDimension() {
        return dimensions.get(dimensionIndex);
    }

    public void selectExtensionDimension(ResourceLocation dimension) {
        int index = dimensions.indexOf(dimension);
        if (index < 0) {
            ArrayList<ResourceLocation> expanded = new ArrayList<>(dimensions);
            expanded.add(dimension);
            dimensions = expanded;
            index = expanded.size() - 1;
        }
        dimensionIndex = index;
        dimensionButton.setMessage(dimensionName());
    }

    public void setExtensionDimensions(Map<ResourceLocation, ResourceLocation> extensionDimensions,
                                       ResourceLocation selectedDimension) {
        if (extensionDimensions.isEmpty()) return;
        dimensions = List.copyOf(extensionDimensions.keySet());
        dimensionDisplayIds = Map.copyOf(extensionDimensions);
        dimensionIndex = Math.max(0, dimensions.indexOf(selectedDimension));
        dimensionButton.setMessage(dimensionName());
    }

    public void restoreNativeDimensions() {
        if (nativeDimensions.isEmpty()) return;
        ResourceLocation previous = selectedDimension();
        dimensions = nativeDimensions;
        dimensionDisplayIds = Map.of();
        dimensionIndex = Math.max(0, dimensions.indexOf(previous));
        dimensionButton.setMessage(dimensionName());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientGameEvents.CONFIRM_PORTAL_TARGET.matches(keyCode, scanCode)
                && confirmFeedbackTicks == 0) {
            confirm();
            return true;
        }
        if (ClientGameEvents.RANDOM_PORTAL_TARGET.matches(keyCode, scanCode)) {
            PacketDistributor.sendToServer(new RandomPortalTargetRequestPayload(
                    menu.hand(), dimensions.get(dimensionIndex)));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (confirmFeedbackTicks > 0 && --confirmFeedbackTicks == 0) {
            confirmButton.setMessage(Component.translatable("gui.rick_technology.confirm"));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xF0131B22);
        graphics.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, 0xFF24343D);
        graphics.fill(x + 10, y + 28, x + 240, y + 75, 0xFF10191E);
        drawBar(graphics, x + 43, y + 35, 191, 14, menu.energy(), menu.tier().defaultEnergyCapacity(), 0xFF50E88A);
        drawBar(graphics, x + 43, y + 55, 191, 14, menu.fluid(), menu.tier().defaultFuelCapacity(), fluidColor());
        graphics.fill(x + 14, y + 82, x + 236, y + 84, 0xFF4F7786);
    }

    private int fluidColor() {
        return switch (menu.tier()) {
            case PROTOTYPE -> 0xFF2FAEFF;
            case RICK -> 0xFF62F04B;
            case EVIL_MORTY -> 0xFFFFD339;
        };
    }

    private static void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int value, int max, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF071015);
        int fill = max <= 0 ? 0 : (int) ((long) width * Math.clamp(value, 0, max) / max);
        graphics.fill(x + 1, y + 1, x + Math.max(1, fill - 1), y + height - 1, color);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 12, 10, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.random_hint",
                        ClientGameEvents.RANDOM_PORTAL_TARGET.getTranslatedKeyMessage()),
                174, 10, 0xFFB9CED7, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.energy"),
                16, 38, 0xFFFFFFFF, true);
        graphics.drawString(font, Component.translatable("gui.rick_technology.energy_value",
                Component.translatable("format.rick_technology.white", EnergyFormat.compact(menu.energy())),
                Component.translatable("format.rick_technology.white",
                        EnergyFormat.compact(menu.tier().defaultEnergyCapacity()))), 47, 38, 0xFFFFFFFF, true);
        graphics.drawString(font, Component.translatable("gui.rick_technology.uses"),
                16, 58, 0xFFFFFFFF, true);
        graphics.drawString(font, Component.translatable("gui.rick_technology.uses_value",
                        Component.translatable("format.rick_technology.white", menu.fluid())),
                47, 58, 0xFFFFFFFF, true);
        graphics.drawString(font, Component.translatable("gui.rick_technology.coordinate_x"), 17, 96, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.coordinate_y"), 88, 96, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.coordinate_z"), 159, 96, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.dimension"), 28, 111, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.source_portal_distance"),
                28, 159, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.rick_technology.blocks"),
                90, 159, 0xFFFFFFFF, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
