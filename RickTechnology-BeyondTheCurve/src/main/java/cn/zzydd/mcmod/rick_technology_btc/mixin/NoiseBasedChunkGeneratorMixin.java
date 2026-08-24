package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;

/** Carries the extreme-chunk marker onto the asynchronous biome/noise worker threads. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseBasedChunkGeneratorMixin {
    @WrapMethod(method = "doFill")
    private ChunkAccess rickTechnologyBtc$unwrappedNoise(
            Blender blender, StructureManager structureManager, RandomState randomState,
            ChunkAccess chunk, int minCellY, int cellCountY, Operation<ChunkAccess> original) {
        try (var ignored = ExtremeWorldgenContext.enter(chunk.getPos())) {
            return original.call(blender, structureManager, randomState, chunk, minCellY, cellCountY);
        }
    }

    @WrapMethod(method = "doCreateBiomes")
    private void rickTechnologyBtc$unwrappedBiomeNoise(
            Blender blender, RandomState randomState, StructureManager structureManager,
            ChunkAccess chunk, Operation<Void> original) {
        try (var ignored = ExtremeWorldgenContext.enter(chunk.getPos())) {
            original.call(blender, randomState, structureManager, chunk);
        }
    }
}
