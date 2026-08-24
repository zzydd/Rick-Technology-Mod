package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs only the terrain-producing stages in modern Far Lands chunks. Individual
 * stage failures degrade to the partially generated (possibly empty) chunk so a
 * bad extreme coordinate cannot poison the complete server generation pipeline.
 */
@Mixin(ChunkStep.class)
abstract class ChunkStepMixin {
    private static final Set<String> REPORTED_FAILURES = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger REPORTED_FAILURE_COUNT = new AtomicInteger();
    private static final int MAX_DETAILED_FAILURES = 64;

    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$guardExtremeWorldgen(
            WorldGenContext context, StaticCache2D<GenerationChunkHolder> cache,
            ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        ChunkPos pos = chunk.getPos();
        // The final ordinary chunk is part of the guard too: vanilla structures and
        // aquifers sample beyond their owning chunk and can reach the packed-position
        // seam before the requested Far Lands chunk itself starts.
        if (!ExtremeWorldgenPolicy.requiresGenerationGuard(pos)) return;

        ChunkStep step = (ChunkStep)(Object)this;
        ChunkStatus target = step.targetStatus();
        // FULL owns the ProtoChunk -> LevelChunk conversion. Existing extreme-coordinate
        // storage mixins protect its known packed-coordinate hazards.
        if (target == ChunkStatus.FULL) return;

        // Structures and decoration are intentionally disabled forever in the modern
        // Far Lands. Only biomes, base noise, surface, carvers and light remain.
        if (target == ChunkStatus.STRUCTURE_STARTS || target == ChunkStatus.STRUCTURE_REFERENCES
                || target == ChunkStatus.FEATURES || target == ChunkStatus.SPAWN) {
            completeStage(context, chunk, target);
            cir.setReturnValue(CompletableFuture.completedFuture(chunk));
            return;
        }

        CompletableFuture<ChunkAccess> attempted;
        try (var ignored = ExtremeWorldgenContext.enter(pos)) {
            attempted = step.task().doWork(context, step, cache, chunk);
        } catch (Exception exception) {
            reportFailure(context, pos, target, exception);
            if (isCriticalLightStage(target)) {
                cir.setReturnValue(CompletableFuture.failedFuture(exception));
                return;
            }
            completeStage(context, chunk, target);
            cir.setReturnValue(CompletableFuture.completedFuture(chunk));
            return;
        }

        cir.setReturnValue(attempted.handle((result, failure) -> {
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                if (cause instanceof VirtualMachineError error) throw error;
                reportFailure(context, pos, target, cause);
                if (isCriticalLightStage(target)) {
                    throw cause instanceof RuntimeException runtimeException
                            ? runtimeException : new CompletionException(cause);
                }
                result = chunk;
            }
            completeStage(context, result, target);
            return result;
        }));
    }

    private static boolean isCriticalLightStage(ChunkStatus target) {
        return target == ChunkStatus.INITIALIZE_LIGHT || target == ChunkStatus.LIGHT;
    }

    private static void completeStage(WorldGenContext context, ChunkAccess chunk, ChunkStatus target) {
        if (!(chunk instanceof ProtoChunk protoChunk)) return;
        if (target == ChunkStatus.INITIALIZE_LIGHT) {
            protoChunk.initializeLightSources();
            protoChunk.setLightEngine(context.lightEngine());
        }
        if (protoChunk.getPersistedStatus().isBefore(target)) protoChunk.setPersistedStatus(target);
    }

    private static void reportFailure(WorldGenContext context, ChunkPos pos, ChunkStatus target, Throwable failure) {
        String key = context.level().dimension().location() + ":" + pos.x + ":" + pos.z + ":" + target.getName();
        if (REPORTED_FAILURES.add(key)) {
            int count = REPORTED_FAILURE_COUNT.incrementAndGet();
            if (count <= MAX_DETAILED_FAILURES) {
                RickTechnologyBeyondTheCurve.LOGGER.warn(
                        "[BTC_FARLANDS] Skipped failed stage {} in {} chunk [{}, {}]; generation will continue with the safe fallback",
                        target.getName(), context.level().dimension().location(), pos.x, pos.z, failure);
            } else if (count == MAX_DETAILED_FAILURES + 1) {
                RickTechnologyBeyondTheCurve.LOGGER.warn(
                        "[BTC_FARLANDS] Further per-chunk worldgen failures are suppressed for this client/server session");
            }
        }
    }
}
