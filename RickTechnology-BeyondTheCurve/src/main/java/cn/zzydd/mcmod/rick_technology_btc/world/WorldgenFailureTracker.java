package cn.zzydd.mcmod.rick_technology_btc.world;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Per-session deduplication for extreme-worldgen stage-failure reports. Lives
 * outside the mixin class: Mixin 0.8.5 rejects non-private static methods on a
 * mixin class (it would try to merge them into the target).
 */
public final class WorldgenFailureTracker {
    private static final int MAX_DETAILED_FAILURES = 64;
    private static final Set<String> REPORTED_FAILURES = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger REPORTED_FAILURE_COUNT = new AtomicInteger();

    /** Returns true when a detailed log line should be printed for this failure key. */
    public static boolean shouldLog(String key) {
        if (!REPORTED_FAILURES.add(key)) return false;
        int count = REPORTED_FAILURE_COUNT.incrementAndGet();
        return count <= MAX_DETAILED_FAILURES;
    }

    /** Returns true exactly once, when the "further failures suppressed" notice should be printed. */
    public static boolean shouldLogSuppression() {
        return REPORTED_FAILURE_COUNT.get() == MAX_DETAILED_FAILURES + 1;
    }

    /** Clears the per-session failure report caches (called on server stop). */
    public static void clearSession() {
        REPORTED_FAILURES.clear();
        REPORTED_FAILURE_COUNT.set(0);
    }

    private WorldgenFailureTracker() {
    }
}
