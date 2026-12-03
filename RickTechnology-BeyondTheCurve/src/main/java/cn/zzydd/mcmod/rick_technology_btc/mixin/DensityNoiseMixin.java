package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Samples {@code minecraft:noise} at the mapped 64-bit coordinate in modern Far Lands columns. */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$Noise")
abstract class DensityNoiseMixin {
    @Shadow @Final private DensityFunction.NoiseHolder noise;
    @Shadow @Final private double xzScale;
    @Shadow @Final private double yScale;

    @Inject(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$mappedNoise(DensityFunction.FunctionContext context, CallbackInfoReturnable<Double> cir) {
        if (!FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())) return;
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            cir.setReturnValue(this.noise.getValue(
                    FarLandsNoiseCoordinates.mapToDouble(context.blockX()) * this.xzScale,
                    (double)context.blockY() * this.yScale,
                    FarLandsNoiseCoordinates.mapToDouble(context.blockZ()) * this.xzScale));
        }
    }
}
