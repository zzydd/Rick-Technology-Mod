package cn.zzydd.mcmod.rick_technology_btc.world;

/**
 * Maps real signed-int block coordinates beyond the modern Far Lands seam to
 * 64-bit noise-sampling coordinates.
 *
 * <p>The first wall already appears when wrap is disabled at 2^25. Keep those
 * coordinates unchanged, then skip forward between overflow layers. Within
 * each band one block advances the sample by one, including the final band
 * through both signed-int endpoints. No noise output is altered.
 */
public final class FarLandsNoiseCoordinates {
    // Start each offset before the landmark so its natural transition remains
    // visible on both sides, including the gradual growth of the offset noise.
    private static final long LEAD_IN = 1_000_000L;
    private static final Band[] BANDS = {
            band(400_000_000L, 1_004_065_918L), // selector
            band(800_000_000L, 4_218_498_602L), // cave_cheese
            band(1_400_000_000L, 5_399_678_354L), // pillar
            band(2_000_000_000L, 16_874_452_464L), // offset / fading terrain
    };

    private FarLandsNoiseCoordinates() {
    }

    private record Band(long start, long offset) {}

    private static Band band(long landmark, long noiseLandmark) {
        // Preserve both the 4-block density grid and 16-block chunk grid.
        return new Band(landmark - LEAD_IN, Math.floorDiv(noiseLandmark - landmark, 16L) * 16L);
    }

    /** Whether noise sampled at this column uses the unwrapped, mapped coordinate space. */
    public static boolean isMapped(int blockX, int blockZ) {
        return ExtremeWorldgenPolicy.isModernFarLandsBlock(blockX, blockZ);
    }

    /** The 64-bit noise coordinate sampled for one horizontal axis. */
    public static long map(int block) {
        long magnitude = Math.abs((long)block);
        long offset = 0;
        for (Band band : BANDS) {
            if (magnitude < band.start()) break;
            offset = band.offset();
        }
        return block < 0 ? block - offset : block + offset;
    }

    /** {@link #map(int)} as the exact double vanilla would obtain from a 64-bit block coordinate. */
    public static double mapToDouble(int block) {
        return (double)map(block);
    }

    /**
     * Samples a scale-1 horizontal noise whose vanilla arguments are exactly
     * {@code (double)blockX, y, (double)blockZ}, substituting the mapped coordinate
     * and removing the noise wrap inside modern Far Lands columns.
     */
    public static double sampleExactColumn(double x, double y, double z, Sampler sampler) {
        int blockX = (int)x;
        int blockZ = (int)z;
        if (blockX != x || blockZ != z || !isMapped(blockX, blockZ)) return sampler.sample(x, y, z);
        try (var scope = ExtremeWorldgenContext.unwrapped()) {
            return sampler.sample(mapToDouble(blockX), y, mapToDouble(blockZ));
        }
    }

    @FunctionalInterface
    public interface Sampler {
        double sample(double x, double y, double z);
    }
}
