package cn.zzydd.mcmod.rick_technology_btc.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extreme-coordinate entity visibility, phase 2.
 *
 * {@link EntitySectionStorageMixin#rickTechnologyBtc$fixExtremeSectionVisibility}
 * repairs the section status at section-creation time by re-deriving the chunk
 * key from the packed 22-bit X/Z fields, which only covers the two neighbouring
 * 2^22-chunk classes (|block| &lt; 2^26 = 67_108_864). Beyond that distance
 * (e.g. x = 2_147_483_000, chunk class q ≈ 32) the real chunk key is never a
 * candidate, so the section stays HIDDEN and the entity is never sent to the
 * client (invisible but fully functional server-side).
 *
 * Every entity-add funnels through addEntityWithoutEvent, which has the entity's
 * REAL block position. Re-sync the section status there from the real chunk
 * visibility, which is valid for the full int coordinate range. The
 * section-creation fix remains for section moves and persisted loads.
 */
@Mixin(PersistentEntitySectionManager.class)
abstract class PersistentEntitySectionManagerMixin<T extends EntityAccess> {
    @Shadow @Final private EntitySectionStorage<T> sectionStorage;

    @Shadow @Final private Long2ObjectMap<Visibility> chunkVisibility;

    @Inject(method = "addEntityWithoutEvent(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z",
            at = @At("RETURN"))
    private void rickTechnologyBtc$fixExtremeSectionVisibility(
            T entity, boolean loadOnly, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        long sectionKey = net.minecraft.core.SectionPos.asLong(entity.blockPosition());
        EntitySection<T> section = this.sectionStorage.getSection(sectionKey);
        if (section == null || section.getStatus().isAccessible()) return;
        Visibility visibility = this.chunkVisibility.get(ChunkPos.asLong(entity.blockPosition()));
        if (visibility != null && visibility.isAccessible()) {
            section.updateChunkStatus(visibility);
        }
    }
}
