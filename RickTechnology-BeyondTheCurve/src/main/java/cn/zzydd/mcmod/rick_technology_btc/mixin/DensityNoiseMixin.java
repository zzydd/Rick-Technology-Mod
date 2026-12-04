package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Samples {@code minecraft:noise} at the mapped 64-bit coordinate in modern Far Lands columns. */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$Noise")
abstract class DensityNoiseMixin {
    @Accessor("noise")
    abstract DensityFunction.NoiseHolder rickTechnologyBtc$noise();

    @Accessor("xzScale")
    abstract double rickTechnologyBtc$xzScale();

    @Accessor("yScale")
    abstract double rickTechnologyBtc$yScale();


    @Inject(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$mappedNoise(DensityFunction.FunctionContext context, CallbackInfoReturnable<Double> cir) {
        if (!FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())) return;
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            cir.setReturnValue(rickTechnologyBtc$noise().getValue(
                    FarLandsNoiseCoordinates.mapToDouble(context.blockX()) * rickTechnologyBtc$xzScale(),
                    (double)context.blockY() * rickTechnologyBtc$yScale(),
                    FarLandsNoiseCoordinates.mapToDouble(context.blockZ()) * rickTechnologyBtc$xzScale()));
        }
    }
}
