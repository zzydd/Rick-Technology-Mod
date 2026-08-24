package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Recreates the old 32-bit lattice-localisation failure at the final improved-noise sampler.
 * The 32x projection balances the experimental broken-lattice character and fragmentation.
 * The 1.21.1 build used MixinExtras @ModifyReturnValue; plain Mixin's cancellable
 * @Inject at RETURN replaces it here.
 */
@Mixin(ImprovedNoise.class)
abstract class ImprovedNoiseMixin {
    @ModifyVariable(method = "noise(DDDDD)D", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double rickTechnologyBtc$projectLegacyLatticeX(double value) {
        return ExtremeWorldgenContext.projectLegacyLatticeX(value);
    }

    @ModifyVariable(method = "noise(DDDDD)D", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private double rickTechnologyBtc$projectLegacyLatticeZ(double value) {
        return ExtremeWorldgenContext.projectLegacyLatticeZ(value);
    }

    @Inject(method = "noise(DDDDD)D", at = @At("RETURN"), cancellable = true)
    private void rickTechnologyBtc$sanitizeLegacyNoise(
            double x, double y, double z, double yScale, double yMax,
            CallbackInfoReturnable<Double> cir) {
        cir.setReturnValue(ExtremeWorldgenContext.sanitizeLegacyNoiseOutput(cir.getReturnValue()));
    }
}
