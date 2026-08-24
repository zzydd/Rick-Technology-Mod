package cn.zzydd.mcmod.rick_technology_btc.world;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.server.MinecraftServer;

import java.util.Map;
import java.util.WeakHashMap;

/** Reports authoritative-server stalls without altering the configured chunk distances. */
public final class ExtremeServerLoadGuard {
    private static final long STALL_WARNING_NANOS = 10_000_000_000L;
    private static final Map<MinecraftServer, State> STATES = new WeakHashMap<>();

    static {
        Thread watchdog = new Thread(ExtremeServerLoadGuard::watchdogLoop, "Rick Technology BTC stall watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    public static void beforeServerTick(MinecraftServer server) {
        State state = state(server);
        state.server = server;
        state.serverThread = Thread.currentThread();
        state.lastHeartbeatNanos = System.nanoTime();
        state.stallReported = false;

    }

    public static void afterServerTick(MinecraftServer server) {
        State state = state(server);
        state.lastHeartbeatNanos = System.nanoTime();
    }

    public static void shutdown(MinecraftServer server) {
        synchronized (STATES) {
            STATES.remove(server);
        }
    }

    private static State state(MinecraftServer server) {
        synchronized (STATES) {
            return STATES.computeIfAbsent(server, ignored -> new State());
        }
    }

    private static void watchdogLoop() {
        while (true) {
            try {
                Thread.sleep(1_000L);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }

            long now = System.nanoTime();
            synchronized (STATES) {
                for (State state : STATES.values()) {
                    Thread serverThread = state.serverThread;
                    if (serverThread == null || state.stallReported
                            || now - state.lastHeartbeatNanos < STALL_WARNING_NANOS) {
                        continue;
                    }
                    // Singleplayer pauses the integrated server (Esc menu / window
                    // losing focus): the tick loop parks in waitUntilNextTick and no
                    // heartbeat fires. 1.20.1 has no public isPaused(), so detect the
                    // paused/idle state from the server thread stack instead. That is
                    // not a stall.
                    boolean waitingForTick = false;
                    for (StackTraceElement frame : serverThread.getStackTrace()) {
                        String method = frame.getMethodName();
                        if ("waitUntilNextTick".equals(method) || "waitForTasks".equals(method)
                                || "managedBlock".equals(method)) {
                            waitingForTick = true;
                            break;
                        }
                    }
                    if (waitingForTick) {
                        state.lastHeartbeatNanos = now;
                        continue;
                    }
                    state.stallReported = true;
                    RickTechnologyBeyondTheCurve.LOGGER.error(
                            "[BTC_STALL] Server thread has not completed a tick for over 10 seconds. Current stack:\n{}",
                            formatStack(serverThread.getStackTrace()));
                }
            }
        }
    }

    private static String formatStack(StackTraceElement[] stack) {
        StringBuilder result = new StringBuilder();
        for (StackTraceElement frame : stack) result.append("\tat ").append(frame).append('\n');
        return result.toString();
    }

    private static final class State {
        private volatile MinecraftServer server;
        private volatile Thread serverThread;
        private volatile long lastHeartbeatNanos = System.nanoTime();
        private volatile boolean stallReported;
    }

    private ExtremeServerLoadGuard() {
    }
}
