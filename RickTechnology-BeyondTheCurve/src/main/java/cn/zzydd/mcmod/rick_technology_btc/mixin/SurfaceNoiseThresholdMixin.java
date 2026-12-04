package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Surface-rule noise thresholds sample the mapped 64-bit column. */
@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$NoiseThresholdConditionSource$1NoiseThresholdCondition")
abstract class SurfaceNoiseThresholdMixin {
    @Redirect(
            method = "compute",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/synth/NormalNoise;getValue(DDD)D"))
    private double rickTechnologyBtc$mappedThresholdNoise(
            NormalNoise noise, double x, double y, double z) {
        return FarLandsNoiseCoordinates.sampleExactColumn(x, y, z, noise::getValue);
    }
}
