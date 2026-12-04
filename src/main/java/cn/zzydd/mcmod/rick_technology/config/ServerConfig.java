package cn.zzydd.mcmod.rick_technology.config;

import cn.zzydd.mcmod.rick_technology.block.entity.EmitterTier;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Server-authoritative configuration. All gameplay numbers live here so server
 * admins can tune them without touching code. Defaults match the values that
 * were previously hard-coded (see docs/CONFIG_SYSTEM_DESIGN.md).
 */
public final class ServerConfig {
    public static final ForgeConfigSpec SPEC;

    // [portal]
    private static final ForgeConfigSpec.IntValue MAX_PORTAL_OPEN_SECONDS;
    private static final ForgeConfigSpec.IntValue PORTAL_OPEN_TICKS;
    private static final ForgeConfigSpec.IntValue PORTAL_CLOSE_TICKS;

    // [portalGun]
    private static final ForgeConfigSpec.EnumValue<PortalClosingDamageMode> PORTAL_CLOSING_DAMAGE_MODE;
    private static final ForgeConfigSpec.IntValue PORTAL_OPEN_DISTANCE;
    private static final ForgeConfigSpec.IntValue MAX_PORTAL_OPEN_DISTANCE;
    private static final ForgeConfigSpec.IntValue MAX_WAYPOINTS_PER_PLAYER;
    private static final ForgeConfigSpec.IntValue MAX_PORTAL_HISTORY_PER_PLAYER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> PORTAL_DIMENSION_BLACKLIST;

    // [portalGun.blue]
    private static final ForgeConfigSpec.IntValue BLUE_INTERNAL_FE;
    private static final ForgeConfigSpec.IntValue BLUE_INTERNAL_PORTAL_FLUID;
    private static final ForgeConfigSpec.IntValue BLUE_PER_PORTAL_FE;
    private static final ForgeConfigSpec.IntValue BLUE_MAX_PORTAL_DISTANCE;
    private static final ForgeConfigSpec.IntValue BLUE_MAX_RANDOM_PORTAL_DISTANCE;
    private static final ForgeConfigSpec.BooleanValue BLUE_OVERLOAD_BREAKS_BLOCKS;

    // [portalGun.green]
    private static final ForgeConfigSpec.IntValue GREEN_INTERNAL_FE;
    private static final ForgeConfigSpec.IntValue GREEN_INTERNAL_PORTAL_FLUID;
    private static final ForgeConfigSpec.IntValue GREEN_PER_PORTAL_FE;
    private static final ForgeConfigSpec.IntValue GREEN_MAX_PORTAL_DISTANCE;
    private static final ForgeConfigSpec.IntValue GREEN_MAX_RANDOM_PORTAL_DISTANCE;
    private static final ForgeConfigSpec.BooleanValue GREEN_ALLOW_CROSS_DIMENSION;

    // [portalGun.gold]
    private static final ForgeConfigSpec.IntValue GOLD_INTERNAL_FE;
    private static final ForgeConfigSpec.IntValue GOLD_INTERNAL_PORTAL_FLUID;
    private static final ForgeConfigSpec.IntValue GOLD_PER_PORTAL_FE;
    private static final ForgeConfigSpec.IntValue GOLD_MAX_PORTAL_DISTANCE;
    private static final ForgeConfigSpec.IntValue GOLD_MAX_RANDOM_PORTAL_DISTANCE;
    private static final ForgeConfigSpec.BooleanValue GOLD_ALLOW_CROSS_DIMENSION;
    private static final ForgeConfigSpec.BooleanValue GOLD_ALLOW_BYPASSES_WORLD_BORDER;

    // [portalGun.gold.btc]（需安装 BTC 附属模组才生效）
    private static final ForgeConfigSpec.BooleanValue BTC_ALLOW_CROSS_SAVES;
    private static final ForgeConfigSpec.IntValue BTC_EMERGENCY_RETURN_DAMAGE;
    private static final ForgeConfigSpec.DoubleValue BTC_EMERGENCY_RETURN_EXTRA_FE;
    private static final ForgeConfigSpec.DoubleValue BTC_EMERGENCY_RETURN_EXTRA_PORTAL_FLUID;
    private static final ForgeConfigSpec.IntValue BTC_EMERGENCY_RETURN_COOLDOWN;

    // [emitter.Sub-Aether]
    private static final ForgeConfigSpec.IntValue SUB_AETHER_EMITTER_INTERNAL_FE;
    private static final ForgeConfigSpec.IntValue SUB_AETHER_EMITTER_MAX_RADIUS;
    private static final ForgeConfigSpec.IntValue SUB_AETHER_EMITTER_STANDARD_FE;
    private static final ForgeConfigSpec.EnumValue<EmitterCalculationMode> SUB_AETHER_EMITTER_MODE;

    // [emitter.Super-Aether]
    private static final ForgeConfigSpec.IntValue SUPER_AETHER_EMITTER_INTERNAL_FE;
    private static final ForgeConfigSpec.IntValue SUPER_AETHER_EMITTER_MAX_RADIUS;
    private static final ForgeConfigSpec.IntValue SUPER_AETHER_EMITTER_STANDARD_FE;
    private static final ForgeConfigSpec.EnumValue<EmitterCalculationMode> SUPER_AETHER_EMITTER_MODE;

    // [generator.aether_crystal]
    private static final ForgeConfigSpec.IntValue GENERATOR_INTERNAL_FE;
    private static final ForgeConfigSpec.IntValue GENERATOR_AETHER_CRYSTAL_MINUTES;
    private static final ForgeConfigSpec.IntValue GENERATOR_SUB_AETHER_CRYSTAL_MINUTES;
    private static final ForgeConfigSpec.IntValue GENERATOR_SUPER_AETHER_CRYSTAL_MINUTES;
    private static final ForgeConfigSpec.IntValue GENERATOR_GENERATE_RATE;
    private static final ForgeConfigSpec.IntValue GENERATOR_OUTPUT_RATE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("portal");
        MAX_PORTAL_OPEN_SECONDS = builder
                .comment("传送门保持开启的最长时间(秒)", "默认值：30", "允许值：1 ~ 3600")
                .defineInRange("maxPortalOpenSeconds", 30, 1, 3600);
        PORTAL_OPEN_TICKS = builder
                .comment("传送门开启时长(tick)", "默认值：14", "允许值：1 ~ 200")
                .defineInRange("portalOpenTicks", 14, 1, 200);
        PORTAL_CLOSE_TICKS = builder
                .comment("传送门关闭时长(tick)", "默认值：9", "允许值：1 ~ 200")
                .defineInRange("portalCloseTicks", 9, 1, 200);
        builder.pop();

        builder.push("portalGun");
        PORTAL_CLOSING_DAMAGE_MODE = builder
                .comment("传送门关闭时的伤害模式", "OFF 禁用伤害，NORMAL 杀死玩家以及生物，MAX 进一步杀死创造玩家",
                        "默认值：NORMAL", "允许值：OFF, NORMAL, MAX")
                .defineEnum("closingDamageMode", PortalClosingDamageMode.NORMAL);
        PORTAL_OPEN_DISTANCE = builder
                .comment("传送门默认开启距离", "默认值：5", "允许值：1 ~ 128")
                .defineInRange("portalOpenDistance", 5, 1, 128);
        MAX_PORTAL_OPEN_DISTANCE = builder
                .comment("传送门最大开启距离", "默认值：32", "允许值：1 ~ 128")
                .defineInRange("maxPortalOpenDistance", 32, 1, 128);
        MAX_WAYPOINTS_PER_PLAYER = builder
                .comment("每位玩家允许保存的坐标点数量", "默认值：100", "允许值：1 ~ 1000")
                .defineInRange("maxWaypointsPerPlayer", 100, 1, 1000);
        MAX_PORTAL_HISTORY_PER_PLAYER = builder
                .comment("每位玩家允许保存的传送历史数量", "默认值：100", "允许值：1 ~ 10000")
                .defineInRange("maxPortalHistoryPerPlayer", 100, 1, 10000);
        PORTAL_DIMENSION_BLACKLIST = builder
                .comment("传送维度黑名单", "禁止传送的维度ID列表，如 minecraft:the_end")
                .defineListAllowEmpty("portalDimensionBlacklist", () -> List.<String>of(),
                        value -> value instanceof String id && ResourceLocation.tryParse(id) != null);

        builder.push("blue");
        BLUE_INTERNAL_FE = builder
                .comment("FE容量", "默认值：10000", "允许值：>0")
                .defineInRange("internalFE", 10_000, 1, Integer.MAX_VALUE);
        BLUE_INTERNAL_PORTAL_FLUID = builder
                .comment("传送液容量(次)", "默认值：10", "允许值：1 ~ 100")
                .defineInRange("internalPortalFluid", 10, 1, 100);
        BLUE_PER_PORTAL_FE = builder
                .comment("每次传送FE消耗", "默认值：1000", "允许值：>0")
                .defineInRange("perPortalFE", 1_000, 1, Integer.MAX_VALUE);
        BLUE_MAX_PORTAL_DISTANCE = builder
                .comment("传送范围(过载范围)", "默认值：2000", "允许值：10 ~ 10000")
                .defineInRange("maxPortalDistance", 2_000, 10, 10_000);
        BLUE_MAX_RANDOM_PORTAL_DISTANCE = builder
                .comment("随机坐标范围", "设置为0则代表在允许范围内随机传送", "默认值：0", "允许值：≥0")
                .defineInRange("maxRandomPortalDistance", 0, 0, Integer.MAX_VALUE);
        BLUE_OVERLOAD_BREAKS_BLOCKS = builder
                .comment("过载爆炸破坏方块", "默认值：true", "允许值：true/false")
                .define("overloadBreaksBlocks", true);
        builder.pop();

        builder.push("green");
        GREEN_INTERNAL_FE = builder
                .comment("FE容量", "默认值：500000", "允许值：>0")
                .defineInRange("internalFE", 500_000, 1, Integer.MAX_VALUE);
        GREEN_INTERNAL_PORTAL_FLUID = builder
                .comment("传送液容量(次)", "默认值：100", "允许值：1 ~ 10000")
                .defineInRange("internalPortalFluid", 100, 1, 10_000);
        GREEN_PER_PORTAL_FE = builder
                .comment("每次传送FE消耗", "默认值：500", "允许值：>0")
                .defineInRange("perPortalFE", 500, 1, Integer.MAX_VALUE);
        GREEN_MAX_PORTAL_DISTANCE = builder
                .comment("传送范围", "设置为0则代表没有限制，即世界边界之内", "默认值：0", "允许值：≥0")
                .defineInRange("maxPortalDistance", 0, 0, Integer.MAX_VALUE);
        GREEN_MAX_RANDOM_PORTAL_DISTANCE = builder
                .comment("随机坐标范围", "设置为0则代表在允许范围内随机传送", "默认值：0", "允许值：≥0")
                .defineInRange("maxRandomPortalDistance", 0, 0, Integer.MAX_VALUE);
        GREEN_ALLOW_CROSS_DIMENSION = builder
                .comment("允许跨维度传送", "默认值：true", "允许值：true/false")
                .define("allowCrossDimension", true);
        builder.pop();

        builder.push("gold");
        GOLD_INTERNAL_FE = builder
                .comment("FE容量", "默认值：1000000", "允许值：>0")
                .defineInRange("internalFE", 1_000_000, 1, Integer.MAX_VALUE);
        GOLD_INTERNAL_PORTAL_FLUID = builder
                .comment("传送液容量(次)", "默认值：150", "允许值：1 ~ 10000")
                .defineInRange("internalPortalFluid", 150, 1, 10_000);
        GOLD_PER_PORTAL_FE = builder
                .comment("每次传送FE消耗", "默认值：1500", "允许值：>0")
                .defineInRange("perPortalFE", 1_500, 1, Integer.MAX_VALUE);
        GOLD_MAX_PORTAL_DISTANCE = builder
                .comment("传送范围", "设置为0则代表没有限制", "默认值：0", "允许值：≥0")
                .defineInRange("maxPortalDistance", 0, 0, Integer.MAX_VALUE);
        GOLD_MAX_RANDOM_PORTAL_DISTANCE = builder
                .comment("随机坐标范围", "设置为0则代表在允许范围内随机传送", "默认值：0", "允许值：≥0")
                .defineInRange("maxRandomPortalDistance", 0, 0, Integer.MAX_VALUE);
        GOLD_ALLOW_CROSS_DIMENSION = builder
                .comment("允许跨维度传送", "默认值：true", "允许值：true/false")
                .define("allowCrossDimension", true);
        GOLD_ALLOW_BYPASSES_WORLD_BORDER = builder
                .comment("允许突破世界边界", "默认值：true", "允许值：true/false")
                .define("allowBypassesWorldBorder", true);

        builder.push("btc");
        BTC_ALLOW_CROSS_SAVES = builder
                .comment("这些配置需安装BTC附属模组才能生效", "允许跨存档传送", "默认值：true", "允许值：true/false")
                .define("allowCrossSaves", true);
        BTC_EMERGENCY_RETURN_DAMAGE = builder
                .comment("紧急返回伤害", "默认值：10", "允许值：≥0")
                .defineInRange("emergencyReturnDamage", 10, 0, Integer.MAX_VALUE);
        BTC_EMERGENCY_RETURN_EXTRA_FE = builder
                .comment("紧急返回最低电量（单次开门 FE 的倍数），成功后清空电量", "默认值：50.0", "允许值：≥1.0")
                .defineInRange("emergencyReturnExtraFE", 50.0, 1.0, Double.MAX_VALUE);
        BTC_EMERGENCY_RETURN_EXTRA_PORTAL_FLUID = builder
                .comment("紧急返回最低传送液（单次开门用量的倍数），成功后清空传送液", "默认值：10.0", "允许值：≥1.0")
                .defineInRange("emergencyReturnExtraPortalFluid", 10.0, 1.0, Double.MAX_VALUE);
        BTC_EMERGENCY_RETURN_COOLDOWN = builder
                .comment("紧急返回冷却时间(秒)", "默认值：300", "允许值：1 ~ 3600")
                .defineInRange("emergencyReturnCooldown", 300, 1, 3600);
        builder.pop();
        builder.pop();
        builder.pop();

        builder.push("emitter");
        builder.push("Sub-Aether");
        SUB_AETHER_EMITTER_INTERNAL_FE = builder
                .comment("FE容量", "默认值：2000000", "允许值：>0")
                .defineInRange("internalFE", 2_000_000, 1, Integer.MAX_VALUE);
        SUB_AETHER_EMITTER_MAX_RADIUS = builder
                .comment("最大发射半径", "默认值：1000", "允许值：8 ~ 5000")
                .defineInRange("maxRadius", 1_000, 8, 5_000);
        SUB_AETHER_EMITTER_STANDARD_FE = builder
                .comment("FE消耗基准", "基准为16格半径下每tick消耗，具体消耗将根据基准和距离进行计算", "默认值：32", "允许值：>0")
                .defineInRange("standardPerTickFE", 32, 1, Integer.MAX_VALUE);
        SUB_AETHER_EMITTER_MODE = builder
                .comment("能耗计算方式", "倍数计算模式(Multiple)，若基准距离N能耗是X，则2N距离能耗为2X，以此类推",
                        "指数计算模式(Exponent)，若基准距离N能耗是X，则2N距离能耗为X²，以此类推", "默认值：Exponent", "允许值：Multiple, Exponent")
                .defineEnum("calculationMode", EmitterCalculationMode.EXPONENT);
        builder.pop();

        builder.push("Super-Aether");
        SUPER_AETHER_EMITTER_INTERNAL_FE = builder
                .comment("FE容量", "默认值：100000000", "允许值：>0")
                .defineInRange("internalFE", 100_000_000, 1, Integer.MAX_VALUE);
        SUPER_AETHER_EMITTER_MAX_RADIUS = builder
                .comment("最大发射半径", "默认值：5000", "允许值：8 ~ 10000")
                .defineInRange("maxRadius", 5_000, 8, 10_000);
        SUPER_AETHER_EMITTER_STANDARD_FE = builder
                .comment("FE消耗基准", "基准为16格半径下每tick消耗，具体消耗将根据基准和距离进行计算", "默认值：64", "允许值：>0")
                .defineInRange("standardPerTickFE", 64, 1, Integer.MAX_VALUE);
        SUPER_AETHER_EMITTER_MODE = builder
                .comment("能耗计算方式", "倍数计算模式(Multiple)，若基准距离N能耗是X，则2N距离能耗为2X，以此类推",
                        "指数计算模式(Exponent)，若基准距离N能耗是X，则2N距离能耗为X²，以此类推", "默认值：Exponent", "允许值：Multiple, Exponent")
                .defineEnum("calculationMode", EmitterCalculationMode.EXPONENT);
        builder.pop();
        builder.pop();

        builder.push("generator");
        builder.push("aether_crystal");
        GENERATOR_INTERNAL_FE = builder
                .comment("FE容量", "默认值：2000000", "允许值：>0")
                .defineInRange("internalFE", 2_000_000, 1, Integer.MAX_VALUE);
        GENERATOR_AETHER_CRYSTAL_MINUTES = builder
                .comment("以太晶体发电时长(分钟)", "默认值：10", "允许值：1 ~ 1200")
                .defineInRange("aetherCrystalEnergy", 10, 1, 1200);
        GENERATOR_SUB_AETHER_CRYSTAL_MINUTES = builder
                .comment("亚以太晶体发电时长(分钟)", "默认值：40", "允许值：1 ~ 1200")
                .defineInRange("subAetherCrystalEnergy", 40, 1, 1200);
        GENERATOR_SUPER_AETHER_CRYSTAL_MINUTES = builder
                .comment("超以太晶体发电时长(分钟)", "默认值：120", "允许值：1 ~ 1200")
                .defineInRange("superAetherCrystalEnergy", 120, 1, 1200);
        GENERATOR_GENERATE_RATE = builder
                .comment("发电速率(FE/tick)", "默认值：500", "允许值：>0")
                .defineInRange("generateRate", 500, 1, Integer.MAX_VALUE);
        GENERATOR_OUTPUT_RATE = builder
                .comment("输出速率(FE/tick)", "默认值：500", "允许值：>0")
                .defineInRange("outputRate", 500, 1, Integer.MAX_VALUE);
        builder.pop();
        builder.pop();

        SPEC = builder.build();
    }

    // [portal]
    public static int maxPortalOpenTicks() {
        return MAX_PORTAL_OPEN_SECONDS.get() * 20;
    }

    public static int portalOpenTicks() {
        return PORTAL_OPEN_TICKS.get();
    }

    public static int portalCloseTicks() {
        return PORTAL_CLOSE_TICKS.get();
    }

    // [portalGun]
    public static PortalClosingDamageMode portalClosingDamageMode() {
        return PORTAL_CLOSING_DAMAGE_MODE.get();
    }

    public static int portalOpenDistance() {
        return PORTAL_OPEN_DISTANCE.get();
    }

    public static int maxPortalOpenDistance() {
        return MAX_PORTAL_OPEN_DISTANCE.get();
    }

    public static int maxWaypointsPerPlayer() {
        return MAX_WAYPOINTS_PER_PLAYER.get();
    }

    public static int maxPortalHistoryPerPlayer() {
        return MAX_PORTAL_HISTORY_PER_PLAYER.get();
    }

    public static boolean allowsPortalDimensions(PortalGunTier tier, ResourceKey<Level> source, ResourceKey<Level> target) {
        List<? extends String> blacklist = PORTAL_DIMENSION_BLACKLIST.get();
        if (blacklist.contains(source.location().toString()) || blacklist.contains(target.location().toString())) {
            return false;
        }
        return gunAllowCrossDimension(tier) || source.equals(target);
    }

    // [portalGun.blue]
    public static boolean prototypeOverloadBreaksBlocks() {
        return BLUE_OVERLOAD_BREAKS_BLOCKS.get();
    }

    // [portalGun.gold]
    public static boolean evilMortyBypassesWorldBorder() {
        return GOLD_ALLOW_BYPASSES_WORLD_BORDER.get();
    }

    // [portalGun.blue/green/gold]
    public static int gunInternalFE(PortalGunTier tier) {
        return switch (tier) {
            case PROTOTYPE -> BLUE_INTERNAL_FE.get();
            case RICK -> GREEN_INTERNAL_FE.get();
            case EVIL_MORTY -> GOLD_INTERNAL_FE.get();
        };
    }

    public static int gunInternalPortalFluid(PortalGunTier tier) {
        return switch (tier) {
            case PROTOTYPE -> BLUE_INTERNAL_PORTAL_FLUID.get();
            case RICK -> GREEN_INTERNAL_PORTAL_FLUID.get();
            case EVIL_MORTY -> GOLD_INTERNAL_PORTAL_FLUID.get();
        };
    }

    public static int gunPerPortalFE(PortalGunTier tier) {
        return switch (tier) {
            case PROTOTYPE -> BLUE_PER_PORTAL_FE.get();
            case RICK -> GREEN_PER_PORTAL_FE.get();
            case EVIL_MORTY -> GOLD_PER_PORTAL_FE.get();
        };
    }

    public static int gunMaxPortalDistance(PortalGunTier tier) {
        return switch (tier) {
            case PROTOTYPE -> BLUE_MAX_PORTAL_DISTANCE.get();
            case RICK -> GREEN_MAX_PORTAL_DISTANCE.get();
            case EVIL_MORTY -> GOLD_MAX_PORTAL_DISTANCE.get();
        };
    }

    public static int gunMaxRandomPortalDistance(PortalGunTier tier) {
        return switch (tier) {
            case PROTOTYPE -> BLUE_MAX_RANDOM_PORTAL_DISTANCE.get();
            case RICK -> GREEN_MAX_RANDOM_PORTAL_DISTANCE.get();
            case EVIL_MORTY -> GOLD_MAX_RANDOM_PORTAL_DISTANCE.get();
        };
    }

    public static boolean gunAllowCrossDimension(PortalGunTier tier) {
        return switch (tier) {
            case PROTOTYPE -> false;
            case RICK -> GREEN_ALLOW_CROSS_DIMENSION.get();
            case EVIL_MORTY -> GOLD_ALLOW_CROSS_DIMENSION.get();
        };
    }

    // [portalGun.gold.btc]
    public static boolean btcAllowCrossSaves() {
        return BTC_ALLOW_CROSS_SAVES.get();
    }

    public static int btcEmergencyReturnDamage() {
        return BTC_EMERGENCY_RETURN_DAMAGE.get();
    }

    public static double btcEmergencyReturnExtraFE() {
        return BTC_EMERGENCY_RETURN_EXTRA_FE.get();
    }

    public static double btcEmergencyReturnExtraPortalFluid() {
        return BTC_EMERGENCY_RETURN_EXTRA_PORTAL_FLUID.get();
    }

    public static int btcEmergencyReturnCooldownTicks() {
        return BTC_EMERGENCY_RETURN_COOLDOWN.get() * 20;
    }

    // [emitter.Sub-Aether / Super-Aether]
    public static int emitterCapacity(EmitterTier tier) {
        return tier == EmitterTier.SUPER_AETHER
                ? SUPER_AETHER_EMITTER_INTERNAL_FE.get()
                : SUB_AETHER_EMITTER_INTERNAL_FE.get();
    }

    public static int maxEmitterRadius(EmitterTier tier) {
        return tier == EmitterTier.SUPER_AETHER
                ? SUPER_AETHER_EMITTER_MAX_RADIUS.get()
                : SUB_AETHER_EMITTER_MAX_RADIUS.get();
    }

    public static int emitterStandardPerTickFE(EmitterTier tier) {
        return tier == EmitterTier.SUPER_AETHER
                ? SUPER_AETHER_EMITTER_STANDARD_FE.get()
                : SUB_AETHER_EMITTER_STANDARD_FE.get();
    }

    public static EmitterCalculationMode emitterCalculationMode(EmitterTier tier) {
        return tier == EmitterTier.SUPER_AETHER
                ? SUPER_AETHER_EMITTER_MODE.get()
                : SUB_AETHER_EMITTER_MODE.get();
    }

    // [generator.aether_crystal]
    public static int generatorCapacity() {
        return GENERATOR_INTERNAL_FE.get();
    }

    public static int generatorAetherCrystalMinutes() {
        return GENERATOR_AETHER_CRYSTAL_MINUTES.get();
    }

    public static int generatorSubAetherCrystalMinutes() {
        return GENERATOR_SUB_AETHER_CRYSTAL_MINUTES.get();
    }

    public static int generatorSuperAetherCrystalMinutes() {
        return GENERATOR_SUPER_AETHER_CRYSTAL_MINUTES.get();
    }

    public static int generatorGenerateRate() {
        return GENERATOR_GENERATE_RATE.get();
    }

    public static int generatorOutputRate() {
        return GENERATOR_OUTPUT_RATE.get();
    }

    private ServerConfig() {
    }
}
