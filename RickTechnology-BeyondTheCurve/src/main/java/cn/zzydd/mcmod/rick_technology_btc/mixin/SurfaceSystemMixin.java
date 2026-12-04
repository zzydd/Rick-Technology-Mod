package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Scale-1 surface noises (depth, secondary, clay bands) sample the mapped 64-bit column. */
@Mixin(SurfaceSystem.class)
abstract class SurfaceSystemMixin {
    @Redirect(
            method = {"getSurfaceDepth", "getSurfaceSecondary", "getBand"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/synth/NormalNoise;getValue(DDD)D"))
    private double rickTechnologyBtc$mappedSurfaceNoise(
            NormalNoise noise, double x, double y, double z) {
        return FarLandsNoiseCoordinates.sampleExactColumn(x, y, z, noise::getValue);
    }
}
