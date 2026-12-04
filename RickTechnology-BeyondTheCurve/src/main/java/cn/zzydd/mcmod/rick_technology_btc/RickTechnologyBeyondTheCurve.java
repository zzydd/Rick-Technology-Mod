package cn.zzydd.mcmod.rick_technology_btc;

import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalDimensionId;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import cn.zzydd.mcmod.rick_technology_btc.network.BtcNetworking;
import cn.zzydd.mcmod.rick_technology_btc.registry.BtcMenus;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeServerLoadGuard;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsProbeCommand;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Rick Technology: Beyond the Curve — optional client-and-server expansion for
 * Rick Technology. The mixin config is registered by {@link MixinConnector}
 * during the modlauncher inject phase (manifest attribute), which runs before
 * the game registry freeze; registering it in this constructor would be too
 * late for classes the registry loads (ChunkStatus).
 */
@Mod(RickTechnologyBeyondTheCurve.MOD_ID)
public final class RickTechnologyBeyondTheCurve {
    public static final String MOD_ID = "rick_technology_btc";
    public static final Logger LOGGER = LogUtils.getLogger();

    @SuppressWarnings("removal")
    public RickTechnologyBeyondTheCurve() {
        RickTechnologyApi.enableExtremeCoordinates();
        RickTechnologyApi.registerExtremePortalFootprintValidator(
                ExtremeWorldgenPolicy::isPortalFootprintSafe);
        RickTechnologyApi.registerExternalDimensionResolver(ExternalWorldManager::ensureDimensionAvailable);
        RickTechnologyApi.registerExternalDimensionAsyncPreparer(ExternalWorldManager::prepareDimensionAsync);
        RickTechnologyApi.registerExternalDimensionClassifier(
                dimension -> ExternalDimensionId.parse(dimension).isPresent());

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BtcMenus.MENUS.register(modBus);
        // The SimpleChannel must be created eagerly here, not lazily on first
        // use: Forge 1.20.1 locks channel registration after the mod loading
        // phase ("Registration of impl channels is locked").
        BtcNetworking.channel();

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.START) ExtremeServerLoadGuard.beforeServerTick(event.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) return;
            MinecraftServer server = event.getServer();
            ExtremeServerLoadGuard.afterServerTick(server);
            if (server.getTickCount() % 20 == 0) ExternalWorldManager.tickMounts(server);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            ExtremeServerLoadGuard.shutdown(event.getServer());
            ExternalWorldManager.shutdown(event.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                FarLandsProbeCommand.register(event.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Save event) -> {
            if (event.getLevel() instanceof ServerLevel level) ExternalWorldManager.onLevelSave(level);
        });
        LOGGER.info("Initializing Rick Technology: Beyond the Curve");
    }
}
