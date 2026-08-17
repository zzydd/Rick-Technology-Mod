package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.world.SubAetherInterference;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

@EventBusSubscriber(modid = RickPortalTechnology.MOD_ID)
public final class PortalServerLifecycleEvents {
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PortalPairService.beginServerShutdown(event.getServer());
        ModChunkTickets.clearServer(event.getServer());
        SubAetherInterference.clearServer(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PortalPairService.finishServerShutdown(event.getServer());
    }

    private PortalServerLifecycleEvents() {
    }
}
