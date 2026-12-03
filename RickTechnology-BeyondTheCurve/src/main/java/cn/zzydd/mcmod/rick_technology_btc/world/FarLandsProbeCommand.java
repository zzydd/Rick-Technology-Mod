package cn.zzydd.mcmod.rick_technology_btc.world;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Operator diagnostic for experimental Far Lands generation: generates the chunk at
 * a real signed-int column and summarises its terrain without requiring a player
 * to travel there.
 */
public final class FarLandsProbeCommand {
    private FarLandsProbeCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rtbtc")
                .requires(source -> source.hasPermission(4))
                .then(Commands.literal("probe")
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                        .executes(context -> probe(context,
                                                IntegerArgumentType.getInteger(context, "x"),
                                                IntegerArgumentType.getInteger(context, "z")))))));
    }

    private static int probe(CommandContext<CommandSourceStack> context, int x, int z) {
        // Console sources may be created before the levels exist; fall back to the overworld.
        ServerLevel level = context.getSource().getLevel() != null
                ? context.getSource().getLevel() : context.getSource().getServer().overworld();
        long started = System.nanoTime();
        ChunkAccess chunk;
        try {
            chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        } catch (RuntimeException exception) {
            RickTechnologyBeyondTheCurve.LOGGER.warn("[BTC_PROBE] x={} z={} generation threw", x, z, exception);
            context.getSource().sendFailure(Component.literal("generation threw: " + exception));
            return 0;
        }
        long millis = (System.nanoTime() - started) / 1_000_000L;

        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight();
        int solid = 0;
        int fluid = 0;
        int air = 0;
        Map<Block, Integer> blocks = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                for (int y = minY; y < maxY; y++) {
                    BlockState state = chunk.getBlockState(pos.set((x & ~15) + dx, y, (z & ~15) + dz));
                    if (state.isAir()) air++;
                    else if (!state.getFluidState().isEmpty()) fluid++;
                    else solid++;
                    if (!state.isAir()) blocks.merge(state.getBlock(), 1, Integer::sum);
                }
            }
        }
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        String top = blocks.entrySet().stream()
                .sorted(Map.Entry.<Block, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(6)
                .map(entry -> BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath() + "=" + entry.getValue())
                .collect(Collectors.joining(","));
        String summary = String.format(Locale.ROOT,
                "x=%d z=%d noiseX=%d noiseZ=%d status=%s ms=%d surfaceY=%d solid=%d fluid=%d air=%d top=[%s] biome=%s",
                x, z, FarLandsNoiseCoordinates.map(x), FarLandsNoiseCoordinates.map(z),
                chunk.getPersistedStatus().getName(), millis, surface, solid, fluid, air, top,
                level.getBiome(new BlockPos(x, Math.max(surface, minY), z)).unwrapKey()
                        .map(key -> key.location().getPath()).orElse("?"));
        RickTechnologyBeyondTheCurve.LOGGER.info("[BTC_PROBE] {}", summary);
        context.getSource().sendSuccess(() -> Component.literal(summary), false);
        return 1;
    }
}
