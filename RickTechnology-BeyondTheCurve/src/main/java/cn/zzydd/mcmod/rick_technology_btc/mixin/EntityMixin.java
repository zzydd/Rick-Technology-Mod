package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.BoundaryAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
abstract class EntityMixin {
    @WrapMethod(method = "load")
    private void rickTechnologyBtc$preservePersistedExtremePosition(
            CompoundTag tag, Operation<Void> original) {
        try (var ignored = BoundaryAccess.beginPersistedExtremeLoad((Entity)(Object)this, tag)) {
            original.call(tag);
        }
    }

    @Redirect(
            method = {"absMoveTo(DDD)V", "absMoveTo(DDDFF)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D")
    )
    private double rickTechnologyBtc$expandAbsoluteMoveLimit(
            double value, double minimum, double maximum) {
        return BoundaryAccess.clampHorizontal((Entity)(Object)this, value, minimum, maximum);
    }

    @Redirect(
            method = "collectColliders",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/border/WorldBorder;isInsideCloseToBorder(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"
            )
    )
    private static boolean rickTechnologyBtc$omitAuthorizedWorldBorderCollision(
            WorldBorder border, Entity entity, AABB collisionArea) {
        return !BoundaryAccess.omitsBorderCollision(entity)
                && border.isInsideCloseToBorder(entity, collisionArea);
    }
}
