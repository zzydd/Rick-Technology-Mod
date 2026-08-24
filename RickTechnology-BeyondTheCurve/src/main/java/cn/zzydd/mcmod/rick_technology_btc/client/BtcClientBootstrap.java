package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology.client.api.RickTechnologyClientApi;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalDimensionId;
import cn.zzydd.mcmod.rick_technology_btc.registry.BtcMenus;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = RickTechnologyBeyondTheCurve.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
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
            MenuScreens.register(BtcMenus.EXTERNAL_PLAYER_INVENTORY.get(), ExternalPlayerInventoryScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(BtcClientEvents.EMERGENCY_RETURN);
        event.register(BtcClientEvents.EXTERNAL_INVENTORY);
    }

    private BtcClientBootstrap() { }
}
