package cn.zzydd.mcmod.rick_technology_btc.mixin.client;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client-only visual fallback for light-section key aliasing in modern Far Lands. */
@Mixin(BlockAndTintGetter.class)
interface BlockAndTintGetterMixin {
    @Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$fullBrightness(
            LightLayer layer, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (ExtremeWorldgenPolicy.isModernFarLandsBlock(pos.getX(), pos.getZ())) {
            cir.setReturnValue(15);
        }
    }

    @Inject(method = "getRawBrightness", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$fullRawBrightness(
            BlockPos pos, int ambientDarkness, CallbackInfoReturnable<Integer> cir) {
        if (ExtremeWorldgenPolicy.isModernFarLandsBlock(pos.getX(), pos.getZ())) {
            cir.setReturnValue(15);
        }
    }
}
