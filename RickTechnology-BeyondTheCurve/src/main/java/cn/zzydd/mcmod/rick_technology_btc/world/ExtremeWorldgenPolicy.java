package cn.zzydd.mcmod.rick_technology_btc.world;

import net.minecraft.world.level.ChunkPos;

/** Shared policy for experimental modern Far Lands generation. */
public final class ExtremeWorldgenPolicy {
    public static final long FAR_LANDS_START = 33_554_432L;
    /** Vanilla aquifers and structures sample outside their owning chunk. */
    public static final long PACKED_COORDINATE_GUARD_START = FAR_LANDS_START - 16L;
    /** BTC deliberately exposes the complete signed-int coordinate range. */
    public static final double MIN_SAFE_ENTITY_COORDINATE = Integer.MIN_VALUE;
    public static final double MAX_SAFE_ENTITY_COORDINATE = Integer.MAX_VALUE;

    private ExtremeWorldgenPolicy() {
    }

    public static boolean usesVanillaWorldgen(ChunkPos pos) {
        return usesVanillaWorldgen(pos.x, pos.z);
    }

    public static boolean usesVanillaWorldgen(int chunkX, int chunkZ) {
        return !isModernFarLands(chunkX, chunkZ);
    }

    public static boolean isModernFarLands(ChunkPos pos) {
        return isModernFarLands(pos.x, pos.z);
    }

    public static boolean isModernFarLands(int chunkX, int chunkZ) {
        return reachesCoordinate(chunkX, chunkZ, FAR_LANDS_START);
    }

    public static boolean isModernFarLandsBlock(int blockX, int blockZ) {
        return Math.abs((long)blockX) >= FAR_LANDS_START
                || Math.abs((long)blockZ) >= FAR_LANDS_START;
    }

    public static boolean requiresGenerationGuard(ChunkPos pos) {
        return requiresGenerationGuard(pos.x, pos.z);
    }

    public static boolean requiresGenerationGuard(int chunkX, int chunkZ) {
        return reachesCoordinate(chunkX, chunkZ, PACKED_COORDINATE_GUARD_START);
    }

    public static boolean isPortalFootprintSafe(double centerX, double centerZ, double radius) {
        if (!Double.isFinite(centerX) || !Double.isFinite(centerZ) || !Double.isFinite(radius)) return false;
        return centerX - radius >= MIN_SAFE_ENTITY_COORDINATE
                && centerX + radius <= MAX_SAFE_ENTITY_COORDINATE
                && centerZ - radius >= MIN_SAFE_ENTITY_COORDINATE
                && centerZ + radius <= MAX_SAFE_ENTITY_COORDINATE;
    }

    private static boolean reachesCoordinate(int chunkX, int chunkZ, long threshold) {
        long minBlockX = (long)chunkX << 4;
        long minBlockZ = (long)chunkZ << 4;
        long maxBlockX = minBlockX + 15L;
        long maxBlockZ = minBlockZ + 15L;
        return minBlockX <= -threshold || maxBlockX >= threshold
                || minBlockZ <= -threshold || maxBlockZ >= threshold;
    }

}
