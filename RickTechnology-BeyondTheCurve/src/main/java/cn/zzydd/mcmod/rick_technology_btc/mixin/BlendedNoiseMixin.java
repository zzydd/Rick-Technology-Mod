package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * {@code old_blended_noise} is the retained Beta terrain noise whose int lattice
 * overflow produced the classic Far Lands. In modern Far Lands columns it samples
 * the mapped 64-bit coordinate with vanilla's coordinate wrap removed.
 */
@Mixin(BlendedNoise.class)
abstract class BlendedNoiseMixin {
    @Shadow @Final private double xzMultiplier;

    @WrapMethod(method = "compute")
    private double rickTechnologyBtc$unwrappedBlendedNoise(DensityFunction.FunctionContext context, Operation<Double> original) {
        if (!FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())) return original.call(context);
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            return original.call(context);
        }
    }

    @ModifyVariable(method = "compute", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private double rickTechnologyBtc$mappedX(double value, @Local(argsOnly = true) DensityFunction.FunctionContext context) {
        return FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())
                ? FarLandsNoiseCoordinates.mapToDouble(context.blockX()) * this.xzMultiplier : value;
    }

    @ModifyVariable(method = "compute", at = @At(value = "STORE", ordinal = 0), ordinal = 2)
    private double rickTechnologyBtc$mappedZ(double value, @Local(argsOnly = true) DensityFunction.FunctionContext context) {
        return FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())
                ? FarLandsNoiseCoordinates.mapToDouble(context.blockZ()) * this.xzMultiplier : value;
    }
}
