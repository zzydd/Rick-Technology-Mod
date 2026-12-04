package cn.zzydd.mcmod.rick_technology_btc.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vanilla computes the mineshaft validity-check centre as {@code (min + max) / 2} in
 * {@code int}. Beyond |x| or |z| of 2^30 the sum overflows, the biome lookup lands
 * outside the generation region and the FEATURES stage throws. Use the same
 * truncating midpoint in 64-bit arithmetic; it is identical for every coordinate
 * where vanilla does not overflow.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftPiece")
abstract class MineshaftPieceMixin {
    @Redirect(
            method = "isInInvalidLocation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> rickTechnologyBtc$overflowSafeCentre(
            LevelAccessor level, BlockPos vanillaCentre, LevelAccessor ignored, BoundingBox chunkBounds) {
        BoundingBox piece = ((StructurePiece)(Object)this).getBoundingBox();
        int minX = Math.max(piece.minX() - 1, chunkBounds.minX());
        int minY = Math.max(piece.minY() - 1, chunkBounds.minY());
        int minZ = Math.max(piece.minZ() - 1, chunkBounds.minZ());
        int maxX = Math.min(piece.maxX() + 1, chunkBounds.maxX());
        int maxY = Math.min(piece.maxY() + 1, chunkBounds.maxY());
        int maxZ = Math.min(piece.maxZ() + 1, chunkBounds.maxZ());
        return level.getBiome(new BlockPos(midpoint(minX, maxX), midpoint(minY, maxY), midpoint(minZ, maxZ)));
    }

    private static int midpoint(int min, int max) {
        return (int)(((long)min + max) / 2L);
    }
}
