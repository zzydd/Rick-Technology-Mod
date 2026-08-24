package cn.zzydd.mcmod.rick_technology_btc.mixin.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(net.minecraft.client.multiplayer.MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
    @Redirect(
            method = {"startDestroyBlock", "continueDestroyBlock", "useItemOn"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;isWithinBounds(Lnet/minecraft/core/BlockPos;)Z")
    )
    private boolean rickTechnologyBtc$sendBorderInteractionToServer(WorldBorder border, BlockPos pos) {
        // The server still verifies the persistent yellow-portal authorization.
        return true;
    }
}

