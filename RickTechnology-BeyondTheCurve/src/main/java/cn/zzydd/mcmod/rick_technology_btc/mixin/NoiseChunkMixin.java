package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The normal aquifer caches locations through packed block coordinates and its
 * cache index overflows at the 26-bit seam. Keep density terrain, but degrade
 * only underground fluid selection to vanilla's cache-free global picker.
 *
 * Mixin 0.8.5 cannot inject into the Aquifer interface itself (its annotation
 * processor rejects injectors in interface mixins), so the call site inside the
 * ordinary NoiseChunk constructor is redirected instead. NoiseChunk loads only
 * when the first chunk generates, long after the registry freeze.
 */
@Mixin(NoiseChunk.class)
abstract class NoiseChunkMixin {
    @Redirect(
            method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/Aquifer;create(Lnet/minecraft/world/level/levelgen/NoiseChunk;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/levelgen/NoiseRouter;Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;IILnet/minecraft/world/level/levelgen/Aquifer$FluidPicker;)Lnet/minecraft/world/level/levelgen/Aquifer;")
    )
    private Aquifer rickTechnologyBtc$disablePackedAquifer(
            NoiseChunk noiseChunk, ChunkPos chunkPos, NoiseRouter noiseRouter,
            PositionalRandomFactory positionalRandomFactory, int minY, int height,
            Aquifer.FluidPicker fluidPicker) {
        return ExtremeWorldgenContext.useSafeAquifer()
                ? Aquifer.createDisabled(fluidPicker)
                : Aquifer.create(noiseChunk, chunkPos, noiseRouter, positionalRandomFactory, minY, height, fluidPicker);
    }
}
