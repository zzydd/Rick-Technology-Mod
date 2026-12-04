package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.BoundaryAccess;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
abstract class EntityMixin {
    @Redirect(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D"))
    private double rickTechnologyBtc$restoreSavedCoordinate(double value, double minimum, double maximum) {
        if (maximum == 30_000_512.0D) {
            return BoundaryAccess.clampSavedHorizontal((Entity)(Object)this, value, minimum, maximum);
        }
        return Mth.clamp(value, minimum, maximum);
    }

    @Redirect(
            method = {"absMoveTo(DDD)V", "absMoveTo(DDDFF)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D")
    )
    private double rickTechnologyBtc$expandAbsoluteMoveLimit(
            double value, double minimum, double maximum) {
        return BoundaryAccess.clampHorizontal((Entity)(Object)this, value, minimum, maximum);
    }

    /**
     * 1.20.1 inserts the world-border rigid collision body in the static
     * Entity.collideBoundingBox instead of the 1.21.1 collectColliders.
     */
    @Redirect(
            method = "collideBoundingBox",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/border/WorldBorder;isInsideCloseToBorder(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"
            )
    )
    private static boolean rickTechnologyBtc$omitAuthorizedWorldBorderCollision(
            WorldBorder border, Entity entity, AABB collisionArea) {
        return entity != null && !BoundaryAccess.omitsBorderCollision(entity)
                && border.isInsideCloseToBorder(entity, collisionArea);
    }
}
