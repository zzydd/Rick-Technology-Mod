package cn.zzydd.mcmod.rick_technology_btc;

import com.mojang.logging.LogUtils;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology_btc.network.BtcNetworking;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalDimensionId;
import cn.zzydd.mcmod.rick_technology_btc.registry.BtcMenus;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeServerLoadGuard;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsProbeCommand;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(RickTechnologyBeyondTheCurve.MOD_ID)
public final class RickTechnologyBeyondTheCurve {
    public static final String MOD_ID = "rick_technology_btc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RickTechnologyBeyondTheCurve(IEventBus modBus) {
        RickTechnologyApi.enableExtremeCoordinates();
        RickTechnologyApi.registerExtremePortalFootprintValidator(
                ExtremeWorldgenPolicy::isPortalFootprintSafe);
        RickTechnologyApi.registerExternalDimensionResolver(ExternalWorldManager::ensureDimensionAvailable);
        RickTechnologyApi.registerExternalDimensionAsyncPreparer(ExternalWorldManager::prepareDimensionAsync);
        RickTechnologyApi.registerExternalDimensionClassifier(
                dimension -> ExternalDimensionId.parse(dimension).isPresent());
        modBus.addListener(BtcNetworking::register);
        BtcMenus.MENUS.register(modBus);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) ->
                ExtremeServerLoadGuard.beforeServerTick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
                ExtremeServerLoadGuard.afterServerTick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            MinecraftServer server = event.getServer();
            if (server.getTickCount() % 20 == 0) ExternalWorldManager.tickMounts(server);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            ExtremeServerLoadGuard.shutdown(event.getServer());
            ExternalWorldManager.shutdown(event.getServer());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                FarLandsProbeCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((LevelEvent.Save event) -> {
            if (event.getLevel() instanceof ServerLevel level) ExternalWorldManager.onLevelSave(level);
        });
        LOGGER.info("Initializing Rick Technology: Beyond the Curve");
    }
}
