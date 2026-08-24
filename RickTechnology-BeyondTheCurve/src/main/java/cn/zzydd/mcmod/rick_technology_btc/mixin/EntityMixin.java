package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.BoundaryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.20.1 ships Mixin 0.8.5 without MixinExtras, so the 1.21.1 build's
 * @WrapMethod on Entity.load is replaced by HEAD/RETURN injection plus a
 * thread-local scope holder.
 */
@Mixin(Entity.class)
abstract class EntityMixin {
    private static final ThreadLocal<BoundaryAccess.LoadScope> PERSISTED_LOAD_SCOPE = new ThreadLocal<>();

    @Inject(method = "load", at = @At("HEAD"))
    private void rickTechnologyBtc$beginPersistedExtremeLoad(CompoundTag tag, CallbackInfo ci) {
        PERSISTED_LOAD_SCOPE.set(BoundaryAccess.beginPersistedExtremeLoad((Entity)(Object)this, tag));
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void rickTechnologyBtc$endPersistedExtremeLoad(CallbackInfo ci) {
        BoundaryAccess.LoadScope scope = PERSISTED_LOAD_SCOPE.get();
        if (scope != null) {
            PERSISTED_LOAD_SCOPE.remove();
            scope.close();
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
