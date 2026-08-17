package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.network.ModNetworking;
import cn.zzydd.mcmod.rick_technology.portal.ModChunkTickets;
import cn.zzydd.mcmod.rick_technology.registry.ModCapabilities;
import cn.zzydd.mcmod.rick_technology.registry.ModRegistries;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(RickPortalTechnology.MOD_ID)
public final class RickPortalTechnology {
    public static final String MOD_ID = "rick_technology";
    public static final Logger LOGGER = LogUtils.getLogger();

    @SuppressWarnings("removal")
    public RickPortalTechnology() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistries.register(modBus);
        ModCapabilities.register();
        ModChunkTickets.register();
        // Forge 1.20.1 locks NetworkRegistry channel registration after the mod
        // loading phase. The SimpleChannel must be created eagerly here, not lazily
        // on first use (which would happen at runtime and crash with
        // "Registration of impl channels is locked").
        ModNetworking.channel();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        LOGGER.info("Initializing Rick Technology");
    }

    /** Non-deprecated 1.20.1 helper for building mod-namespace resource locations. */
    public static ResourceLocation id(String path) {
        ResourceLocation id = ResourceLocation.tryBuild(MOD_ID, path);
        if (id == null) throw new IllegalArgumentException("Invalid mod resource path: " + path);
        return id;
    }
}
