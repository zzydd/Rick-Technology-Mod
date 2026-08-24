package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenContext;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Restores unwrapped coordinates only inside guarded extreme chunks. */
@Mixin(PerlinNoise.class)
abstract class PerlinNoiseMixin {
    @Inject(method = "wrap", at = @At("HEAD"), cancellable = true)
    private static void rickTechnologyBtc$useUnwrappedExtremeCoordinate(
            double value, CallbackInfoReturnable<Double> cir) {
        if (ExtremeWorldgenContext.bypassNoiseWrapping()) cir.setReturnValue(value);
    }
}
