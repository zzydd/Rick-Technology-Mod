package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Recreates the old 32-bit lattice-localisation failure at the final improved-noise sampler.
 * The 32x projection balances the experimental broken-lattice character and fragmentation.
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

    @ModifyReturnValue(method = "noise(DDDDD)D", at = @At("RETURN"))
    private double rickTechnologyBtc$sanitizeLegacyNoise(double value) {
        return ExtremeWorldgenContext.sanitizeLegacyNoiseOutput(value);
    }
}
