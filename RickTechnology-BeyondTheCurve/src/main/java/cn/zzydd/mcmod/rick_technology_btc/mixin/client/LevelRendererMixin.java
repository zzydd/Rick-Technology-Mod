package cn.zzydd.mcmod.rick_technology_btc.mixin.client;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Covers render paths that request an already packed light-map value directly. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Inject(
            method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private static void rickTechnologyBtc$fullPackedLight(
            BlockAndTintGetter level, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        if (ExtremeWorldgenPolicy.isModernFarLandsBlock(pos.getX(), pos.getZ())) {
            cir.setReturnValue(LightTexture.FULL_BRIGHT);
        }
    }

    @Inject(
            method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private static void rickTechnologyBtc$fullPackedLightPos(
            BlockAndTintGetter level, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        if (ExtremeWorldgenPolicy.isModernFarLandsBlock(pos.getX(), pos.getZ())) {
            cir.setReturnValue(LightTexture.FULL_BRIGHT);
        }
    }
}
