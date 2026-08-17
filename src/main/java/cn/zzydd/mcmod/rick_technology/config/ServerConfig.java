package cn.zzydd.mcmod.rick_technology.config;

import cn.zzydd.mcmod.rick_technology.block.entity.EmitterTier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue MAX_PORTAL_OPEN_SECONDS;
    private static final ModConfigSpec.IntValue MAX_WAYPOINTS_PER_PLAYER;
    private static final ModConfigSpec.EnumValue<PortalClosingDamageMode> PORTAL_CLOSING_DAMAGE_MODE;
    private static final ModConfigSpec.BooleanValue EVIL_MORTY_BYPASSES_WORLD_BORDER;
    private static final ModConfigSpec.BooleanValue PROTOTYPE_OVERLOAD_BREAKS_BLOCKS;
    private static final ModConfigSpec.BooleanValue ALLOW_CROSS_DIMENSION_PORTALS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> PORTAL_DIMENSION_BLACKLIST;
    private static final ModConfigSpec.IntValue MAX_SUB_AETHER_EMITTER_RADIUS;
    private static final ModConfigSpec.IntValue MAX_SUPER_AETHER_EMITTER_RADIUS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        MAX_PORTAL_OPEN_SECONDS = builder
                .comment("Maximum time in seconds that a portal pair may remain open.")
                .defineInRange("maxPortalOpenSeconds", 30, 1, 3600);
        MAX_WAYPOINTS_PER_PLAYER = builder
                .comment("Maximum number of private portal waypoints each player may save.")
                .defineInRange("maxWaypointsPerPlayer", 100, 1, 1000);
        PORTAL_CLOSING_DAMAGE_MODE = builder
                .comment("Closing portal damage: OFF disables severance, NORMAL kills mobs and survival players, MAX also kills creative players.")
                .defineEnum("portalClosingDamageMode", PortalClosingDamageMode.MAX);
        EVIL_MORTY_BYPASSES_WORLD_BORDER = builder
                .comment("Whether the Evil Morty portal gun may create and use portals outside the configured world border.")
                .define("evilMortyBypassesWorldBorder", true);
        PROTOTYPE_OVERLOAD_BREAKS_BLOCKS = builder
                .comment("Whether a Prototype portal gun overload explosion may destroy blocks.")
                .define("prototypeOverloadBreaksBlocks", true);
        ALLOW_CROSS_DIMENSION_PORTALS = builder
                .comment("Whether Rick and Evil Morty portal guns may connect different dimensions.")
                .define("allowCrossDimensionPortals", true);
        PORTAL_DIMENSION_BLACKLIST = builder
                .comment("Dimension IDs in which portal endpoints are forbidden, for example minecraft:the_end.")
                .defineListAllowEmpty("portalDimensionBlacklist", () -> List.<String>of(),
                        () -> "minecraft:overworld",
                        value -> value instanceof String id && ResourceLocation.tryParse(id) != null);
        MAX_SUB_AETHER_EMITTER_RADIUS = builder
                .comment("Maximum configurable radius of a Sub-Aether Emitter.")
                .defineInRange("maxSubAetherEmitterRadius", 1000, 8, 1000);
        MAX_SUPER_AETHER_EMITTER_RADIUS = builder
                .comment("Maximum configurable radius of a Super-Aether Emitter.")
                .defineInRange("maxSuperAetherEmitterRadius", 5000, 8, 5000);
        SPEC = builder.build();
    }

    public static int maxPortalOpenTicks() {
        return MAX_PORTAL_OPEN_SECONDS.get() * 20;
    }

    public static int maxWaypointsPerPlayer() {
        return MAX_WAYPOINTS_PER_PLAYER.get();
    }

    public static PortalClosingDamageMode portalClosingDamageMode() {
        return PORTAL_CLOSING_DAMAGE_MODE.get();
    }

    public static boolean evilMortyBypassesWorldBorder() {
        return EVIL_MORTY_BYPASSES_WORLD_BORDER.get();
    }

    public static boolean prototypeOverloadBreaksBlocks() {
        return PROTOTYPE_OVERLOAD_BREAKS_BLOCKS.get();
    }

    public static boolean allowsPortalDimensions(ResourceKey<Level> source, ResourceKey<Level> target) {
        List<? extends String> blacklist = PORTAL_DIMENSION_BLACKLIST.get();
        if (blacklist.contains(source.location().toString()) || blacklist.contains(target.location().toString())) {
            return false;
        }
        return ALLOW_CROSS_DIMENSION_PORTALS.get() || source.equals(target);
    }

    public static int maxEmitterRadius(EmitterTier tier) {
        return tier == EmitterTier.SUPER_AETHER
                ? MAX_SUPER_AETHER_EMITTER_RADIUS.get()
                : MAX_SUB_AETHER_EMITTER_RADIUS.get();
    }

    private ServerConfig() {
    }
}
