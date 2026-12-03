package cn.zzydd.mcmod.rick_technology_btc.world;

/**
 * Maps real signed-int block coordinates beyond the modern Far Lands seam to
 * 64-bit noise-sampling coordinates.
 *
 * <p>Vanilla terrain is a pure function of the block coordinate after it has been
 * converted to {@code double}. Feeding the exact {@code double} value of a 64-bit
 * coordinate into the unchanged vanilla density functions therefore produces the
 * terrain that vanilla mathematics yields at that coordinate. Only the sampling
 * coordinate is substituted; no noise output is altered.
 *
 * <p>Inside {@link ExtremeWorldgenPolicy#FAR_LANDS_START} the mapping is the
 * identity, so ordinary terrain is bit-for-bit vanilla. Beyond it the absolute
 * coordinate is split into fixed bands. Each band samples at a 1:1 scale from a
 * chosen 64-bit anchor so that the known overflow layers can be visited inside
 * the representable signed-int world. Band offsets are multiples of 16 so the
 * 4-block noise cell grid and the 16-block chunk grid stay aligned with the
 * coordinate a genuine 64-bit world would sample.
 */
public final class FarLandsNoiseCoordinates {
    /** Real absolute band start, noise coordinate sampled at that start. */
    private static final long[][] BANDS = {
            // Native modern Far Lands: already past the 12,550,821 overflow wall.
            {ExtremeWorldgenPolicy.FAR_LANDS_START, ExtremeWorldgenPolicy.FAR_LANDS_START},
            // Classic Far Lands wall face around 12,550,821.
            {100_000_000L, anchor(12_550_822L)},
            // Selector-noise overflow around 1,004,065,918.
            {200_000_000L, anchor(1_004_065_918L)},
            // First violent change: stretched caves around 4,218,498,602.
            {300_000_000L, anchor(4_218_498_602L)},
            // Reported second change (solid pillars) around 5,399,678,345.
            {400_000_000L, anchor(5_399_678_345L)},
            // Fading layer: density turns NaN and only fluids remain, around 16,874,452,464.
            {500_000_000L, anchor(16_874_452_464L)},
            // Deep inside the fading layer around 53,996,783,454.
            {600_000_000L, anchor(53_996_783_454L)},
            // Native coordinates again up to the signed-int limit.
            {700_000_000L, 700_000_000L},
    };

    private FarLandsNoiseCoordinates() {
    }

    /** Places the reported layer about 1,024 blocks inside its band, aligned to 16. */
    private static long anchor(long layerCoordinate) {
        return Math.floorDiv(layerCoordinate - 1_024L, 16L) * 16L;
    }

    /** Whether noise sampled at this column uses the unwrapped, mapped coordinate space. */
    public static boolean isMapped(int blockX, int blockZ) {
        return ExtremeWorldgenPolicy.isModernFarLandsBlock(blockX, blockZ);
    }

    /** The 64-bit noise coordinate sampled for one horizontal axis. */
    public static long map(int block) {
        long magnitude = Math.abs((long)block);
        if (magnitude < ExtremeWorldgenPolicy.FAR_LANDS_START) return block;
        long[] band = BANDS[0];
        for (long[] candidate : BANDS) {
            if (magnitude >= candidate[0]) band = candidate; else break;
        }
        long mapped = band[1] + (magnitude - band[0]);
        return block < 0 ? -mapped : mapped;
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
