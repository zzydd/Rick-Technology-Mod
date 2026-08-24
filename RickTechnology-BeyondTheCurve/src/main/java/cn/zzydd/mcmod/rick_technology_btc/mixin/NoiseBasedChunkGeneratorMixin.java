package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/**
 * Carries the extreme-chunk marker onto the asynchronous biome/noise worker
 * threads. The 1.21.1 build used MixinExtras @WrapMethod (try/finally); Forge
 * 1.20.1 ships only plain Mixin 0.8.5, so the scope is opened at HEAD and closed
 * at RETURN with a thread-local holder.
 */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseBasedChunkGeneratorMixin {
    private static final ThreadLocal<ExtremeWorldgenContext.Scope> ACTIVE = new ThreadLocal<>();

    @Inject(method = "doFill", at = @At("HEAD"))
    private void rickTechnologyBtc$beginUnwrappedNoise(
            Blender blender, StructureManager structureManager, RandomState randomState,
            ChunkAccess chunk, int minCellY, int cellCountY,
            CallbackInfoReturnable<ChunkAccess> cir) {
        ACTIVE.set(ExtremeWorldgenContext.enter(chunk.getPos()));
    }

    @Inject(method = "doFill", at = @At("RETURN"))
    private void rickTechnologyBtc$endUnwrappedNoise(CallbackInfoReturnable<ChunkAccess> cir) {
        closeScope();
    }

    @Inject(method = "doCreateBiomes", at = @At("HEAD"))
    private void rickTechnologyBtc$beginUnwrappedBiomeNoise(
            Blender blender, RandomState randomState, StructureManager structureManager,
            ChunkAccess chunk, CallbackInfo ci) {
        ACTIVE.set(ExtremeWorldgenContext.enter(chunk.getPos()));
    }

    @Inject(method = "doCreateBiomes", at = @At("RETURN"))
    private void rickTechnologyBtc$endUnwrappedBiomeNoise(CallbackInfo ci) {
        closeScope();
    }

    @Inject(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V", at = @At("HEAD"))
    private void rickTechnologyBtc$beginSurfaceNoise(
            WorldGenRegion region, StructureManager structureManager, RandomState randomState,
            ChunkAccess chunk, CallbackInfo ci) {
        ACTIVE.set(ExtremeWorldgenContext.enter(chunk.getPos()));
    }

    @Inject(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V", at = @At("RETURN"))
    private void rickTechnologyBtc$endSurfaceNoise(CallbackInfo ci) {
        closeScope();
    }

    private static void closeScope() {
        ExtremeWorldgenContext.Scope scope = ACTIVE.get();
        if (scope != null) {
            ACTIVE.remove();
            scope.close();
        }
    }
}
