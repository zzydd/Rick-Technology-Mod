package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology.client.api.RickTechnologyClientApi;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import cn.zzydd.mcmod.rick_technology_btc.registry.BtcMenus;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalDimensionId;

@EventBusSubscriber(modid = RickTechnologyBeyondTheCurve.MOD_ID, value = Dist.CLIENT)
public final class BtcClientBootstrap {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            RickTechnologyClientApi.registerDimensionDisplayResolver(dimension ->
                    ExternalDimensionId.parse(dimension).map(ExternalDimensionId.Parsed::original).orElse(dimension));
            RickTechnologyClientApi.registerExternalSaveDisplayResolver(ExternalSaveClientState::displayInfo);
            RickTechnologyClientApi.registerPortalGunScreenExtension(screen -> {
            if (screen.portalGunTier() != PortalGunTier.EVIL_MORTY) return;
            int left = screen.screenLeft(), top = screen.screenTop();
            screen.setDimensionButtonBounds(left + 115, top + 122, 107, 20);
            Button saveButton = screen.addExtensionWidget(Button.builder(
                            Component.translatable("gui.rick_technology_btc.current_save"),
                            button -> ExternalSaveClientState.cycle(screen, button))
                    .bounds(left + 28, top + 122, 79, 20).build());
            ExternalSaveClientState.bind(screen, saveButton);
            });
        });
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(BtcMenus.EXTERNAL_PLAYER_INVENTORY.get(), ExternalPlayerInventoryScreen::new);
    }

    private BtcClientBootstrap() { }
}
