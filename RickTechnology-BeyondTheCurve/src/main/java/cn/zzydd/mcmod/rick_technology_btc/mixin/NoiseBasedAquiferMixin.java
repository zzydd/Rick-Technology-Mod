package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The vanilla aquifer caches nearby aquifer centres as packed {@link BlockPos}
 * longs, whose X/Z fields are 26-bit. Beyond 33,554,432 the unpacked coordinate
 * wraps and the cache index turns negative. Near and inside the modern Far Lands
 * the packed value stores X/Z relative to this aquifer's own grid origin instead,
 * so every centre stays representable and unpacks to its exact absolute position.
 * Elsewhere the origin is zero and behaviour is byte-for-byte vanilla.
 */
@Mixin(Aquifer.NoiseBasedAquifer.class)
abstract class NoiseBasedAquiferMixin {
    @Accessor("minGridX")
    abstract int rickTechnologyBtc$minGridX();

    @Accessor("minGridZ")
    abstract int rickTechnologyBtc$minGridZ();


    private int rickTechnologyBtc$originX() {
        return rickTechnologyBtc$guarded() ? rickTechnologyBtc$minGridX() * 16 : 0;
    }

    private int rickTechnologyBtc$originZ() {
        return rickTechnologyBtc$guarded() ? rickTechnologyBtc$minGridZ() * 16 : 0;
    }

    private boolean rickTechnologyBtc$guarded() {
        // minGrid is one 16-block cell before the owning chunk.
        return ExtremeWorldgenPolicy.requiresGenerationGuard(rickTechnologyBtc$minGridX() + 1, rickTechnologyBtc$minGridZ() + 1);
    }

    @Redirect(method = "computeSubstance",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;asLong(III)J"))
    private long rickTechnologyBtc$packRelative(int x, int y, int z) {
        return BlockPos.asLong(x - rickTechnologyBtc$originX(), y, z - rickTechnologyBtc$originZ());
    }

    @Redirect(method = {"computeSubstance", "getAquiferStatus"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getX(J)I"))
    private int rickTechnologyBtc$unpackX(long packed) {
        return BlockPos.getX(packed) + rickTechnologyBtc$originX();
    }

    @Redirect(method = {"computeSubstance", "getAquiferStatus"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getZ(J)I"))
    private int rickTechnologyBtc$unpackZ(long packed) {
        return BlockPos.getZ(packed) + rickTechnologyBtc$originZ();
    }
}
