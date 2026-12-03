package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The vanilla aquifer caches nearby aquifer centres as packed {@link BlockPos}
 * longs, whose X/Z fields are 26-bit. Beyond 33,554,432 the unpacked coordinate
 * wraps and the cache index turns negative. Near and inside the modern Far Lands
 * the packed value stores X/Z relative to this aquifer's own grid origin instead,
 * so every centre stays representable and unpacks to its exact absolute position.
 * Elsewhere the origin is zero and behaviour is byte-for-byte vanilla.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer")
abstract class NoiseBasedAquiferMixin {
    @Shadow @Final protected int minGridX;
    @Shadow @Final protected int minGridZ;

    private int rickTechnologyBtc$originX() {
        return rickTechnologyBtc$guarded() ? this.minGridX * 16 : 0;
    }

    private int rickTechnologyBtc$originZ() {
        return rickTechnologyBtc$guarded() ? this.minGridZ * 16 : 0;
    }

    private boolean rickTechnologyBtc$guarded() {
        // minGrid is one 16-block cell before the owning chunk.
        return ExtremeWorldgenPolicy.requiresGenerationGuard(this.minGridX + 1, this.minGridZ + 1);
    }

    @WrapOperation(method = "computeSubstance",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;asLong(III)J"))
    private long rickTechnologyBtc$packRelative(int x, int y, int z, Operation<Long> original) {
        return original.call(x - rickTechnologyBtc$originX(), y, z - rickTechnologyBtc$originZ());
    }

    @WrapOperation(method = {"computeSubstance", "getAquiferStatus"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getX(J)I"))
    private int rickTechnologyBtc$unpackX(long packed, Operation<Integer> original) {
        return original.call(packed) + rickTechnologyBtc$originX();
    }

    @WrapOperation(method = {"computeSubstance", "getAquiferStatus"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getZ(J)I"))
    private int rickTechnologyBtc$unpackZ(long packed, Operation<Integer> original) {
        return original.call(packed) + rickTechnologyBtc$originZ();
    }
}
