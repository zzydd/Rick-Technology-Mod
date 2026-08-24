package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology.client.screen.PortalGunScreen;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalDimensionId;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalSaveSummary;
import cn.zzydd.mcmod.rick_technology_btc.network.BtcNetworking;
import cn.zzydd.mcmod.rick_technology_btc.network.ExternalSaveListRequestPayload;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ExternalSaveClientState {
    private static List<ExternalSaveSummary> saves = List.of();
    private static PortalGunScreen boundScreen;
    private static Button boundButton;
    private static int selectedIndex = -1;

    public static void receive(List<ExternalSaveSummary> incoming, String mountedFolder) {
        ResourceLocation requestedDimension = boundScreen == null ? null : boundScreen.selectedDimension();
        saves = List.copyOf(incoming);
        List<ExternalSaveSummary> compatible = compatibleSaves();
        int mountedIndex = -1;
        for (int i = 0; i < compatible.size(); i++) {
            if (compatible.get(i).folder().equals(mountedFolder)) {
                mountedIndex = i;
                break;
            }
        }
        // A native (non-external) gun target must keep the native dimension view.
        // The save selector must not force a mounted external save onto the GUI
        // just because the player is standing inside one.
        if (requestedDimension != null && ExternalDimensionId.parse(requestedDimension).isEmpty()) {
            selectedIndex = -1;
            if (boundScreen != null) boundScreen.restoreNativeDimensions();
            updateButton();
            return;
        }
        selectedIndex = findSaveIndex(compatible, requestedDimension).orElse(mountedIndex);
        applySelectedDimensions(requestedDimension);
        updateButton();
    }

    public static List<ExternalSaveSummary> saves() { return saves; }

    public static Optional<cn.zzydd.mcmod.rick_technology.client.api.RickTechnologyClientApi.ExternalSaveDisplayInfo>
    displayInfo(ResourceLocation dimension) {
        ExternalDimensionId.Parsed parsed = ExternalDimensionId.parse(dimension).orElse(null);
        if (parsed == null) return Optional.empty();
        return saves.stream()
                .filter(save -> ExternalDimensionId.saveId(save.folder()).equals(parsed.saveId()))
                .findFirst()
                .map(save -> new cn.zzydd.mcmod.rick_technology.client.api.RickTechnologyClientApi
                        .ExternalSaveDisplayInfo(save.name(), save.folder()));
    }

    public static void clear() {
        saves = List.of();
        boundScreen = null;
        boundButton = null;
        selectedIndex = -1;
    }

    public static void bind(PortalGunScreen screen, Button button) {
        boundScreen = screen;
        boundButton = button;
        ResourceLocation requestedDimension = screen.selectedDimension();
        selectedIndex = findSaveIndex(compatibleSaves(), requestedDimension).orElse(
                ExternalDimensionId.parse(requestedDimension).isPresent() ? selectedIndex : -1);
        applySelectedDimensions(requestedDimension);
        updateButton();
        BtcNetworking.channel().sendToServer(new ExternalSaveListRequestPayload());
    }

    public static void cycle(PortalGunScreen screen, Button button) {
        if (screen != boundScreen || button != boundButton || !button.active) return;
        List<ExternalSaveSummary> compatible = compatibleSaves();
        selectedIndex++;
        if (selectedIndex >= compatible.size()) selectedIndex = -1;
        updateButton();
        if (selectedIndex < 0) {
            screen.restoreNativeDimensions();
        } else {
            ExternalSaveSummary save = compatible.get(selectedIndex);
            Map<ResourceLocation, ResourceLocation> mountedDimensions = dimensionMappings(save);
            screen.setExtensionDimensions(mountedDimensions, mountedDimensions.keySet().iterator().next());
        }
    }

    private static List<ExternalSaveSummary> compatibleSaves() {
        return saves.stream().filter(ExternalSaveSummary::compatible).toList();
    }

    private static ResourceLocation syntheticDimension(String folder, ResourceLocation original) {
        return ExternalDimensionId.create(folder, original);
    }

    private static void applySelectedDimensions(ResourceLocation preferredDimension) {
        if (boundScreen == null) return;
        List<ExternalSaveSummary> compatible = compatibleSaves();
        if (selectedIndex < 0 || selectedIndex >= compatible.size()) {
            boundScreen.restoreNativeDimensions();
            return;
        }
        ExternalSaveSummary save = compatible.get(selectedIndex);
        Map<ResourceLocation, ResourceLocation> mountedDimensions = dimensionMappings(save);
        if (!mountedDimensions.isEmpty()) {
            ResourceLocation selected = preferredDimension != null && mountedDimensions.containsKey(preferredDimension)
                    ? preferredDimension
                    : mountedDimensions.keySet().iterator().next();
            boundScreen.setExtensionDimensions(mountedDimensions, selected);
        }
    }

    private static java.util.OptionalInt findSaveIndex(List<ExternalSaveSummary> compatible,
                                                       ResourceLocation dimension) {
        if (dimension == null) return java.util.OptionalInt.empty();
        return ExternalDimensionId.parse(dimension).flatMap(parsed -> {
            for (int i = 0; i < compatible.size(); i++) {
                if (ExternalDimensionId.saveId(compatible.get(i).folder()).equals(parsed.saveId())) {
                    return java.util.Optional.of(i);
                }
            }
            return java.util.Optional.empty();
        }).map(java.util.OptionalInt::of).orElseGet(java.util.OptionalInt::empty);
    }

    private static Map<ResourceLocation, ResourceLocation> dimensionMappings(ExternalSaveSummary save) {
        Map<ResourceLocation, ResourceLocation> mappings = new LinkedHashMap<>();
        save.dimensions().forEach(original -> mappings.put(syntheticDimension(save.folder(), original), original));
        return mappings;
    }

    private static void updateButton() {
        if (boundButton == null) return;
        List<ExternalSaveSummary> compatible = compatibleSaves();
        if (selectedIndex < 0 || selectedIndex >= compatible.size()) {
            boundButton.setMessage(Component.translatable("gui.rick_technology_btc.current_save"));
        } else {
            boundButton.setMessage(Component.literal(compatible.get(selectedIndex).name()));
        }
        boundButton.active = true;
    }
    private ExternalSaveClientState() { }
}
