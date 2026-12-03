package cn.zzydd.mcmod.rick_technology_btc.world;

/**
 * Thread-local scope active only while a density function or surface noise samples
 * a modern Far Lands column. Inside it vanilla's 33,554,432 noise wrap is removed so
 * the unchanged noise mathematics reaches its own overflow behaviour.
 */
public final class ExtremeWorldgenContext {
    private static final ThreadLocal<Integer> UNWRAPPED_DEPTH = ThreadLocal.withInitial(() -> 0);

    private ExtremeWorldgenContext() {
    }

    public static Scope unwrapped() {
        UNWRAPPED_DEPTH.set(UNWRAPPED_DEPTH.get() + 1);
        return Scope.ACTIVE;
    }

    public static boolean bypassNoiseWrapping() {
        return UNWRAPPED_DEPTH.get() > 0;
    }

    public static final class Scope implements AutoCloseable {
        private static final Scope ACTIVE = new Scope();

        private Scope() {
        }

        @Override
        public void close() {
            int depth = UNWRAPPED_DEPTH.get() - 1;
            if (depth <= 0) UNWRAPPED_DEPTH.remove(); else UNWRAPPED_DEPTH.set(depth);
        }
    }
}
