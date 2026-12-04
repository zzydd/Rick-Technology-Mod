package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Samples {@code minecraft:shift} at the mapped 64-bit coordinate in modern Far Lands columns. */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$Shift")
abstract class DensityShiftMixin {
    @Accessor("offsetNoise")
    abstract DensityFunction.NoiseHolder rickTechnologyBtc$offsetNoise();


    @Inject(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$mappedShift(DensityFunction.FunctionContext context, CallbackInfoReturnable<Double> cir) {
        if (!FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())) return;
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            cir.setReturnValue(rickTechnologyBtc$shift(FarLandsNoiseCoordinates.mapToDouble(context.blockX()), (double)context.blockY(), FarLandsNoiseCoordinates.mapToDouble(context.blockZ())));
        }
    }

    /** Mirrors vanilla {@code ShiftNoise.compute(double, double, double)}. */
    private double rickTechnologyBtc$shift(double x, double y, double z) {
        return rickTechnologyBtc$offsetNoise().getValue(x * 0.25, y * 0.25, z * 0.25) * 4.0;
    }
}
