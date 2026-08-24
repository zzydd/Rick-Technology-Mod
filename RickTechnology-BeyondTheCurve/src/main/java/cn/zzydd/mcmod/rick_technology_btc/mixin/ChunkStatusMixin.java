package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import com.mojang.datafixers.util.Either;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Function;

/**
 * Forge 1.20.1 has no ChunkStep (a 1.21 worldgen refactor); the per-status work
 * runs through ChunkStatus.generate. Runs only the terrain-producing stages in
 * modern Far Lands chunks: structures, decoration features and mob spawning are
 * permanently skipped, and individual stage failures degrade to the partially
 * generated chunk so a bad extreme coordinate cannot poison the whole pipeline.
 */
@Mixin(ChunkStatus.class)
abstract class ChunkStatusMixin {
    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$guardExtremeWorldgenHead(
            Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager structureTemplateManager, ThreadedLevelLightEngine lightEngine,
            Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> loader,
            List<ChunkAccess> dependencies,
            CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> cir) {
        // 1.20.1 ChunkStatus.generate has no ChunkAccess parameter; the chunk is
        // the middle entry of the dependency list (same lookup vanilla performs).
        ChunkAccess chunk = dependencies.get(dependencies.size() / 2);
        ChunkPos pos = chunk.getPos();
        // The final ordinary chunk is part of the guard too: vanilla structures and
        // aquifers sample beyond their owning chunk and can reach the packed-position
        // seam before the requested Far Lands chunk itself starts.
        if (!ExtremeWorldgenPolicy.requiresGenerationGuard(pos)) return;

        ChunkStatus target = (ChunkStatus)(Object)this;
        // FULL owns the ProtoChunk -> LevelChunk conversion. Existing extreme-coordinate
        // storage mixins protect its known packed-coordinate hazards.
        if (target == ChunkStatus.FULL) return;

        // Structures and decoration are intentionally disabled forever in the modern
        // Far Lands. Only biomes, base noise, surface, carvers and light remain.
        if (target == ChunkStatus.STRUCTURE_STARTS || target == ChunkStatus.STRUCTURE_REFERENCES
                || target == ChunkStatus.FEATURES || target == ChunkStatus.SPAWN) {
            completeStage(chunk, target);
            cir.setReturnValue(CompletableFuture.completedFuture(Either.left(chunk)));
        }
    }

    @Inject(method = "generate", at = @At("RETURN"), cancellable = true)
    private void rickTechnologyBtc$guardExtremeWorldgenReturn(
            Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager structureTemplateManager, ThreadedLevelLightEngine lightEngine,
            Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> loader,
            List<ChunkAccess> dependencies,
            CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> cir) {
        ChunkAccess chunk = dependencies.get(dependencies.size() / 2);
        ChunkPos pos = chunk.getPos();
        if (!ExtremeWorldgenPolicy.requiresGenerationGuard(pos)) return;
        ChunkStatus target = (ChunkStatus)(Object)this;
        if (target == ChunkStatus.FULL || target == ChunkStatus.STRUCTURE_STARTS
                || target == ChunkStatus.STRUCTURE_REFERENCES || target == ChunkStatus.FEATURES
                || target == ChunkStatus.SPAWN) {
            return;
        }
        CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> original = cir.getReturnValue();
        if (original == null) return;
        cir.setReturnValue(original.handle((result, failure) -> {
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                if (cause instanceof VirtualMachineError error) throw error;
                reportFailure(level, pos, target, cause);
                if (isCriticalLightStage(target)) {
                    throw cause instanceof RuntimeException runtimeException
                            ? runtimeException : new CompletionException(cause);
                }
                result = Either.left(chunk);
            }
            completeStage(chunk, target);
            return result;
        }));
    }

    private static boolean isCriticalLightStage(ChunkStatus target) {
        return target == ChunkStatus.INITIALIZE_LIGHT || target == ChunkStatus.LIGHT;
    }

    private static void completeStage(ChunkAccess chunk, ChunkStatus target) {
        if (!(chunk instanceof ProtoChunk protoChunk)) return;
        if (!protoChunk.getStatus().isOrAfter(target)) protoChunk.setStatus(target);
    }

    private static void reportFailure(ServerLevel level, ChunkPos pos, ChunkStatus target, Throwable failure) {
        String key = level.dimension().location() + ":" + pos.x + ":" + pos.z + ":" + target.toString();
        if (cn.zzydd.mcmod.rick_technology_btc.world.WorldgenFailureTracker.shouldLog(key)) {
            RickTechnologyBeyondTheCurve.LOGGER.warn(
                    "[BTC_FARLANDS] Skipped failed stage {} in {} chunk [{}, {}]; generation will continue with the safe fallback",
                    target.toString(), level.dimension().location(), pos.x, pos.z, failure);
        } else if (cn.zzydd.mcmod.rick_technology_btc.world.WorldgenFailureTracker.shouldLogSuppression()) {
            RickTechnologyBeyondTheCurve.LOGGER.warn(
                    "[BTC_FARLANDS] Further per-chunk worldgen failures are suppressed for this client/server session");
        }
    }
}
