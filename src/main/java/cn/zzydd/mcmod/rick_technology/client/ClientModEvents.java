package cn.zzydd.mcmod.rick_technology.client;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.client.screen.PortalGunScreen;
import cn.zzydd.mcmod.rick_technology.client.screen.SubAetherEmitterScreen;
import cn.zzydd.mcmod.rick_technology.client.screen.AetherCrystalGeneratorScreen;
import cn.zzydd.mcmod.rick_technology.registry.ModMenus;
import cn.zzydd.mcmod.rick_technology.registry.ModEntities;
import cn.zzydd.mcmod.rick_technology.client.render.PortalRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;

@EventBusSubscriber(modid = RickPortalTechnology.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.PORTAL_GUN.get(), PortalGunScreen::new);
        event.register(ModMenus.SUB_AETHER_EMITTER.get(), SubAetherEmitterScreen::new);
        event.register(ModMenus.AETHER_CRYSTAL_GENERATOR.get(), AetherCrystalGeneratorScreen::new);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PORTAL.get(), PortalRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ClientGameEvents.CLOSE_PORTALS);
        event.register(ClientGameEvents.RANDOM_PORTAL_TARGET);
        event.register(ClientGameEvents.CONFIRM_PORTAL_TARGET);
    }

    private ClientModEvents() {
    }
}
