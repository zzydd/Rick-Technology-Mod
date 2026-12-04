package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/** Samples {@code minecraft:weird_scaled_sampler} (spaghetti caves) at the mapped 64-bit coordinate. */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$WeirdScaledSampler")
abstract class DensityWeirdScaledSamplerMixin {
    @Accessor("noise")
    abstract DensityFunction.NoiseHolder rickTechnologyBtc$noise();

    @Inject(method = "transform(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;D)D",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/DensityFunction$NoiseHolder;getValue(DDD)D"),
            locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private void rickTechnologyBtc$mappedWeirdSample(DensityFunction.FunctionContext context, double input,
                                                    CallbackInfoReturnable<Double> cir, double rarity) {
        int blockX = context.blockX();
        int blockZ = context.blockZ();
        if (!FarLandsNoiseCoordinates.isMapped(blockX, blockZ)) return;
        try (var ignored = ExtremeWorldgenContext.unwrapped()) {
            double noise = rickTechnologyBtc$noise().getValue(
                    FarLandsNoiseCoordinates.mapToDouble(blockX) / rarity,
                    (double)context.blockY() / rarity,
                    FarLandsNoiseCoordinates.mapToDouble(blockZ) / rarity);
            cir.setReturnValue(rarity * Math.abs(noise));
        }
    }
}
