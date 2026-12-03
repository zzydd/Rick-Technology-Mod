package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Samples {@code minecraft:weird_scaled_sampler} (spaghetti caves) at the mapped 64-bit coordinate. */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$WeirdScaledSampler")
abstract class DensityWeirdScaledSamplerMixin {
    @WrapOperation(
            method = "transform(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;D)D",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/DensityFunction$NoiseHolder;getValue(DDD)D"))
    private double rickTechnologyBtc$mappedWeirdSample(
            DensityFunction.NoiseHolder noise, double x, double y, double z, Operation<Double> original,
            @Local(argsOnly = true) DensityFunction.FunctionContext context,
            // Locals of type double: the transformed input (parameter) and the rarity divisor.
            @Local(ordinal = 1) double rarity) {
        int blockX = context.blockX();
        int blockZ = context.blockZ();
        if (!FarLandsNoiseCoordinates.isMapped(blockX, blockZ)) return original.call(noise, x, y, z);
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            return original.call(noise,
                    FarLandsNoiseCoordinates.mapToDouble(blockX) / rarity,
                    y,
                    FarLandsNoiseCoordinates.mapToDouble(blockZ) / rarity);
        }
    }
}
