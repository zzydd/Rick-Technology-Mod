package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.FarLandsNoiseCoordinates;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@code old_blended_noise} is the retained Beta terrain noise whose int lattice
 * overflow produced the classic Far Lands. In modern Far Lands columns it samples
 * the mapped 64-bit coordinate with vanilla's coordinate wrap removed.
 */
@Mixin(BlendedNoise.class)
abstract class BlendedNoiseMixin {
    @Accessor("xzMultiplier")
    abstract double rickTechnologyBtc$xzMultiplier();


    @Redirect(method = "compute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/synth/PerlinNoise;wrap(D)D"))
    private double rickTechnologyBtc$unwrappedBlendedNoise(double value, DensityFunction.FunctionContext context) {
        return FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())
                ? value : PerlinNoise.wrap(value);
    }

    @ModifyVariable(method = "compute", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private double rickTechnologyBtc$mappedX(double value, DensityFunction.FunctionContext context) {
        return FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())
                ? FarLandsNoiseCoordinates.mapToDouble(context.blockX()) * rickTechnologyBtc$xzMultiplier() : value;
    }

    @ModifyVariable(method = "compute", at = @At(value = "STORE", ordinal = 0), ordinal = 2)
    private double rickTechnologyBtc$mappedZ(double value, DensityFunction.FunctionContext context) {
        return FarLandsNoiseCoordinates.isMapped(context.blockX(), context.blockZ())
                ? FarLandsNoiseCoordinates.mapToDouble(context.blockZ()) * rickTechnologyBtc$xzMultiplier() : value;
    }
}
