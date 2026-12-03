package cn.zzydd.mcmod.rick_technology_btc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla computes the mineshaft validity-check centre as {@code (min + max) / 2} in
 * {@code int}. Beyond |x| or |z| of 2^30 the sum overflows, the biome lookup lands
 * outside the generation region and the FEATURES stage throws. Use the same
 * truncating midpoint in 64-bit arithmetic; it is identical for every coordinate
 * where vanilla does not overflow.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftPiece")
abstract class MineshaftPieceMixin {
    @WrapOperation(
            method = "isInInvalidLocation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> rickTechnologyBtc$overflowSafeCentre(
            LevelAccessor level, BlockPos vanillaCentre, Operation<Holder<Biome>> original,
            @Local(ordinal = 0) int minX, @Local(ordinal = 1) int minY, @Local(ordinal = 2) int minZ,
            @Local(ordinal = 3) int maxX, @Local(ordinal = 4) int maxY, @Local(ordinal = 5) int maxZ) {
        return original.call(level, new BlockPos(midpoint(minX, maxX), midpoint(minY, maxY), midpoint(minZ, maxZ)));
    }

    private static int midpoint(int min, int max) {
        return (int)(((long)min + max) / 2L);
    }
}
