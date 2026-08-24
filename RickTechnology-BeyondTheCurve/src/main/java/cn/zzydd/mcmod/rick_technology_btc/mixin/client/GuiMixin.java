package cn.zzydd.mcmod.rick_technology_btc.mixin.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(net.minecraft.client.gui.Gui.class)
abstract class GuiMixin {
    @Redirect(
            method = "renderVignette",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;getDistanceToBorder(Lnet/minecraft/world/entity/Entity;)D")
    )
    private double rickTechnologyBtc$conditionalBorderWarning(WorldBorder border, Entity entity) {
        // Keep the vanilla red border warning for normal players near the border.
        // Only entities already outside the border (authorized yellow-portal
        // arrivals) suppress it; the BTC HUD takes over out there.
        return border.isWithinBounds(entity.getBoundingBox()) ? border.getDistanceToBorder(entity) : Double.MAX_VALUE;
    }
}

