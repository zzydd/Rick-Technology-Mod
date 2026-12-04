package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    private static final Set<String> REPORTED_FAILURES = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger REPORTED_FAILURE_COUNT = new AtomicInteger();
    private static final int MAX_DETAILED_FAILURES = 64;

    // Prevent packed SectionPos aliases from suppressing tracking after an extreme teleport.
    @ModifyVariable(method = "move", at = @At("STORE"), ordinal = 2)
    private boolean rickTechnologyBtc$compareFullPlayerSection(
            boolean packedPositionChanged, ServerPlayer player) {
        return !player.getLastSectionPos().equals(SectionPos.of(player));
    }

    // Forge calls ChunkStatus.generate here before converting exceptions to a server crash.
    // The lambda has the same name in the development and production Forge bytecode.
    @Redirect(method = "lambda$scheduleChunkGeneration$27", remap = false,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/chunk/ChunkStatus;generate(Ljava/util/concurrent/Executor;"
                            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;"
                            + "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;"
                            + "Lnet/minecraft/server/level/ThreadedLevelLightEngine;Ljava/util/function/Function;"
                            + "Ljava/util/List;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> rickTechnologyBtc$guardExtremeWorldgen(
            ChunkStatus target, Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager structures, ThreadedLevelLightEngine lightEngine,
            Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> loader,
            List<ChunkAccess> dependencies) {
        ChunkAccess chunk = dependencies.get(dependencies.size() / 2);
        ChunkPos pos = chunk.getPos();
        if (!ExtremeWorldgenPolicy.requiresGenerationGuard(pos) || target == ChunkStatus.FULL) {
            return target.generate(executor, level, generator, structures, lightEngine, loader, dependencies);
        }

        CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> attempted;
        try {
            attempted = target.generate(executor, level, generator, structures, lightEngine, loader, dependencies);
        } catch (Exception error) {
            attempted = CompletableFuture.failedFuture(error);
        }
        return attempted.exceptionally(failure -> {
            Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                    ? failure.getCause() : failure;
            if (cause instanceof VirtualMachineError error) throw error;
            reportFailure(level, pos, target, cause);
            if (target == ChunkStatus.INITIALIZE_LIGHT || target == ChunkStatus.LIGHT) {
                throw cause instanceof RuntimeException error ? error : new CompletionException(cause);
            }
            if (chunk instanceof ProtoChunk proto && !proto.getStatus().isOrAfter(target)) {
                proto.setStatus(target);
            }
            return Either.left(chunk);
        });
    }

    private static void reportFailure(ServerLevel level, ChunkPos pos, ChunkStatus target, Throwable failure) {
        String key = level.dimension().location() + ":" + pos.x + ":" + pos.z + ":" + target;
        if (REPORTED_FAILURES.add(key)) {
            int count = REPORTED_FAILURE_COUNT.incrementAndGet();
            if (count <= MAX_DETAILED_FAILURES) {
                RickTechnologyBeyondTheCurve.LOGGER.warn(
                        "[BTC_FARLANDS] Failed stage {} in {} chunk [{}, {}]",
                        target, level.dimension().location(), pos.x, pos.z, failure);
            } else if (count == MAX_DETAILED_FAILURES + 1) {
                RickTechnologyBeyondTheCurve.LOGGER.warn(
                        "[BTC_FARLANDS] Further per-chunk worldgen failures are suppressed for this client/server session");
            }
        }
    }
}
