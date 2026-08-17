package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.registry.ModRegistries;
import cn.zzydd.mcmod.rick_technology.registry.ModCapabilities;
import cn.zzydd.mcmod.rick_technology.network.ModNetworking;
import cn.zzydd.mcmod.rick_technology.portal.ModChunkTickets;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(RickPortalTechnology.MOD_ID)
public final class RickPortalTechnology {
    public static final String MOD_ID = "rick_technology";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RickPortalTechnology(IEventBus modBus, ModContainer modContainer) {
        ModRegistries.register(modBus);
        modBus.addListener(ModCapabilities::register);
        modBus.addListener(ModNetworking::register);
        modBus.addListener(ModChunkTickets::register);
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        LOGGER.info("Initializing Rick Technology");
    }
}
