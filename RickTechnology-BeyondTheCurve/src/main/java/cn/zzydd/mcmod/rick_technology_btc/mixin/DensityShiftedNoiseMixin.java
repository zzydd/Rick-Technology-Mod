package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Samples {@code minecraft:shifted_noise} at the mapped 64-bit coordinate in modern Far Lands columns. */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise")
abstract class DensityShiftedNoiseMixin {
    @Accessor("shiftX")
    abstract DensityFunction rickTechnologyBtc$shiftX();

    @Accessor("shiftY")
    abstract DensityFunction rickTechnologyBtc$shiftY();

    @Accessor("shiftZ")
    abstract DensityFunction rickTechnologyBtc$shiftZ();

    @Accessor("xzScale")
    abstract double rickTechnologyBtc$xzScale();

    @Accessor("yScale")
    abstract double rickTechnologyBtc$yScale();

    @Accessor("noise")
    abstract DensityFunction.NoiseHolder rickTechnologyBtc$noise();


    @Inject(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$mappedShiftedNoise(DensityFunction.FunctionContext context, CallbackInfoReturnable<Double> cir) {
        if (!FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())) return;
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            double x = FarLandsNoiseCoordinates.mapToDouble(context.blockX()) * rickTechnologyBtc$xzScale() + rickTechnologyBtc$shiftX().compute(context);
            double y = (double)context.blockY() * rickTechnologyBtc$yScale() + rickTechnologyBtc$shiftY().compute(context);
            double z = FarLandsNoiseCoordinates.mapToDouble(context.blockZ()) * rickTechnologyBtc$xzScale() + rickTechnologyBtc$shiftZ().compute(context);
            cir.setReturnValue(rickTechnologyBtc$noise().getValue(x, y, z));
        }
    }
}
