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

    // 1.21.1 读档直接夹取 Pos 后调用 setPosRaw，不经过 absMoveTo。
    // 只有 X/Z 使用 ±30,000,512，Y 保留原版的独立范围。
    @Redirect(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D"))
    private double rickTechnologyBtc$restoreSavedCoordinate(double value, double minimum, double maximum) {
        if (maximum == 30_000_512.0D) {
            return BoundaryAccess.clampHorizontal((Entity)(Object)this, value, minimum, maximum);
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
