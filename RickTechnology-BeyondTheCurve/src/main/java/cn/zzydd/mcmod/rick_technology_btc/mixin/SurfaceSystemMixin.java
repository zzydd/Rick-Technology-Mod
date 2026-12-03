package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Scale-1 surface noises (depth, secondary, clay bands) sample the mapped 64-bit column. */
@Mixin(SurfaceSystem.class)
abstract class SurfaceSystemMixin {
    @WrapOperation(
            method = {"getSurfaceDepth", "getSurfaceSecondary", "getBand"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/synth/NormalNoise;getValue(DDD)D"))
    private double rickTechnologyBtc$mappedSurfaceNoise(
            NormalNoise noise, double x, double y, double z, Operation<Double> original) {
        return FarLandsNoiseCoordinates.sampleExactColumn(x, y, z,
                (sx, sy, sz) -> original.call(noise, sx, sy, sz));
    }
}
