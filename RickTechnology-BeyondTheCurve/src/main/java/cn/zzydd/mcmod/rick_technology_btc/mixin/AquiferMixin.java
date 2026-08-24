package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The normal aquifer caches locations through packed block coordinates and its
 * cache index overflows at the 26-bit seam. Keep density terrain, but degrade
 * only underground fluid selection to vanilla's cache-free global picker.
 */
@Mixin(Aquifer.class)
interface AquiferMixin {
    @Inject(method = "create", at = @At("HEAD"), cancellable = true)
    private static void rickTechnologyBtc$disablePackedAquifer(
            NoiseChunk noiseChunk, ChunkPos chunkPos, NoiseRouter noiseRouter,
            PositionalRandomFactory positionalRandomFactory, int minY, int height,
            Aquifer.FluidPicker fluidPicker, CallbackInfoReturnable<Aquifer> cir) {
        if (ExtremeWorldgenContext.useSafeAquifer()) {
            cir.setReturnValue(Aquifer.createDisabled(fluidPicker));
        }
    }
}
