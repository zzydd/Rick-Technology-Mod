package cn.zzydd.mcmod.rick_technology_btc.world;

import net.minecraft.world.level.ChunkPos;

/** Thread-local scope used only while an extreme chunk is actively sampling worldgen noise. */
public final class ExtremeWorldgenContext {
    private static final ThreadLocal<Integer> GUARD_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Integer> UNWRAPPED_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<NoiseDistortion> NOISE_DISTORTION = new ThreadLocal<>();

    public static Scope enter(ChunkPos pos) {
        if (!ExtremeWorldgenPolicy.requiresGenerationGuard(pos)) return Scope.INACTIVE;
        boolean unwrapped = ExtremeWorldgenPolicy.isModernFarLands(pos);
        GUARD_DEPTH.set(GUARD_DEPTH.get() + 1);
        NoiseDistortion previousDistortion = NOISE_DISTORTION.get();
        if (unwrapped) {
            UNWRAPPED_DEPTH.set(UNWRAPPED_DEPTH.get() + 1);
            double xProgress = ExtremeWorldgenPolicy.precisionProgressForChunkAxis(pos.x);
            double zProgress = ExtremeWorldgenPolicy.precisionProgressForChunkAxis(pos.z);
            NOISE_DISTORTION.set(new NoiseDistortion(xProgress >= 0.0D, zProgress >= 0.0D));
        }
        return new Scope(true, unwrapped, previousDistortion);
    }

    public static boolean bypassNoiseWrapping() {
        return UNWRAPPED_DEPTH.get() > 0;
    }

    public static boolean useSafeAquifer() {
        return GUARD_DEPTH.get() > 0;
    }

    public static double projectLegacyLatticeX(double value) {
        NoiseDistortion distortion = NOISE_DISTORTION.get();
        return distortion == null || !distortion.distortX() ? value : legacyLatticeCoordinate(value);
    }

    public static double projectLegacyLatticeZ(double value) {
        NoiseDistortion distortion = NOISE_DISTORTION.get();
        return distortion == null || !distortion.distortZ() ? value : legacyLatticeCoordinate(value);
    }

    public static double sanitizeLegacyNoiseOutput(double value) {
        NoiseDistortion distortion = NOISE_DISTORTION.get();
        if (distortion == null) return value;
        if (!Double.isFinite(value)) return 0.0D;
        return Math.clamp(value,
                -ExtremeWorldgenPolicy.MAX_LEGACY_NOISE_MAGNITUDE,
                ExtremeWorldgenPolicy.MAX_LEGACY_NOISE_MAGNITUDE);
    }

    private static double legacyLatticeCoordinate(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        double projected = value * ExtremeWorldgenPolicy.LEGACY_LATTICE_SCALE;
        return Double.isFinite(projected) ? projected : Math.copySign(Double.MAX_VALUE, value);
    }

    public static final class Scope implements AutoCloseable {
        private static final Scope INACTIVE = new Scope(false, false, null);
        private final boolean active;
        private final boolean unwrapped;
        private final NoiseDistortion previousDistortion;
        private boolean closed;

        private Scope(boolean active, boolean unwrapped, NoiseDistortion previousDistortion) {
            this.active = active;
            this.unwrapped = unwrapped;
            this.previousDistortion = previousDistortion;
        }

        @Override
        public void close() {
            if (!active || closed) return;
            closed = true;
            decrement(GUARD_DEPTH);
            if (unwrapped) {
                decrement(UNWRAPPED_DEPTH);
                if (previousDistortion == null) NOISE_DISTORTION.remove();
                else NOISE_DISTORTION.set(previousDistortion);
            }
        }

        private static void decrement(ThreadLocal<Integer> depthHolder) {
            int depth = depthHolder.get() - 1;
            if (depth <= 0) depthHolder.remove(); else depthHolder.set(depth);
        }
    }


    private record NoiseDistortion(boolean distortX, boolean distortZ) {
    }

    private ExtremeWorldgenContext() {
    }
}
