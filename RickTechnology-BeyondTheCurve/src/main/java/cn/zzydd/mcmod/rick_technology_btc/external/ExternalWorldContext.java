package cn.zzydd.mcmod.rick_technology_btc.external;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.WorldData;

public final class ExternalWorldContext {
    private static final ThreadLocal<WorldData> CONSTRUCTING = new ThreadLocal<>();

    public static WorldData worldData(MinecraftServer server, WorldData vanilla) {
        WorldData data = CONSTRUCTING.get();
        return data == null ? vanilla : data;
    }

    public static Long seed() {
        WorldData data = CONSTRUCTING.get();
        return data == null ? null : data.worldGenOptions().seed();
    }

    public static void run(WorldData data, Runnable action) {
        WorldData previous = CONSTRUCTING.get();
        CONSTRUCTING.set(data);
        try { action.run(); }
        finally {
            if (previous == null) CONSTRUCTING.remove(); else CONSTRUCTING.set(previous);
        }
    }

    private ExternalWorldContext() { }
}
