package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.BoundaryAccess;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Removes Player.tick's separate +/-29,999,999 clamp for authorized yellow-border travel. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D")
    )
    private double rickTechnologyBtc$expandPerTickPlayerLimit(
            double value, double minimum, double maximum) {
        return BoundaryAccess.clampHorizontal((Player)(Object)this, value, minimum, maximum);
    }
}
