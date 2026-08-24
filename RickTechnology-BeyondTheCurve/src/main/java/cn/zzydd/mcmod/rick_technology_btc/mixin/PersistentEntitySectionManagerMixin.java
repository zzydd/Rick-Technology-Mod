package cn.zzydd.mcmod.rick_technology_btc.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntityLookup;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1 only tracks (and sends to clients) entities of chunks that reach
 * FULL. An extreme chunk (section key past the 2^21 seam) effectively never
 * reaches FULL here, so portals placed there are never sent to the client and
 * stay invisible. Treat extreme chunks as TRACKED as soon as their chunk
 * status is updated so their entities (portals) reach the client like in the
 * 1.21.1 original.
 *
 * The companion fix that actually sends the entities lives in
 * EntitySectionStorageMixin#rickTechnologyBtc$fixExtremeSectionVisibility
 * (section initial-visibility lookup uses a wrapped chunk key at extreme
 * coords; getOrCreateSection re-syncs the section to the real chunk's
 * visibility). This injector additionally keeps the chunk visibility itself
 * TRACKED so both that fix and the vanilla rescue path have an accessible
 * value to work with.
 *
 * Extreme-coordinate visibility, phase 2 (full int range): the section-creation
 * fix only covers the two neighbouring 2^22-chunk classes (|block| < 2^26 =
 * 67_108_864). Beyond that the real chunk key is never a candidate, so the
 * section stays HIDDEN. Every addFreshEntity path funnels through the public
 * addNewEntity / addNewEntityWithoutEvent (the private addEntityWithoutEvent is
 * not in the MCP mappings and cannot be injected on 1.20.1); re-sync the
 * section status there from the entity's REAL block position, which is valid
 * for the full int coordinate range. The section-creation fix remains for
 * section moves and persisted loads.
 *
 * 2026-08-22 phase 3 (untracked portal fix): vanilla 1.20.1 calls startTracking
 * only at the instant an entity joins a section whose status is already
 * accessible. When a portal is added while its section is still inaccessible
 * (e.g. opening a door immediately after teleporting to a not-yet-generated
 * extreme chunk, whose section key is also wrapped past the 2^21 seam), the
 * later transition to accessible (chunk FULL or the fixes above) never re-runs
 * startTracking, so the portal never enters ChunkMap.entityMap and the client
 * never receives it: the door works server-side (travel/close/replace all go
 * through the mod's own index) but is invisible. The two injectors below
 * re-run startTracking for untracked portals whenever their section becomes
 * accessible.
 */
@Mixin(PersistentEntitySectionManager.class)
abstract class PersistentEntitySectionManagerMixin<T extends EntityAccess> {
    private static final int EXTREME_SECTION = 2_097_152; // 33_554_432 / 16

    // The Mixin 0.8.5 annotation processor does not emit @Shadow member
    // mappings into the refmap for the fields/methods below, so production
    // (srg-named) runs cannot resolve them. @Accessor/@Invoker go through a
    // different mapping path that does generate the entries (verified in the
    // generated refmap).
    @Accessor("sectionStorage")
    abstract EntitySectionStorage<T> rickTechnologyBtc$sectionStorage();

    @Accessor("chunkVisibility")
    abstract Long2ObjectMap<Visibility> rickTechnologyBtc$chunkVisibility();

    @Accessor("visibleEntityStorage")
    abstract EntityLookup<T> rickTechnologyBtc$visibleEntityStorage();

    @Invoker("startTracking")
    abstract void rickTechnologyBtc$invokeStartTracking(T entity);

    @Invoker("updateChunkStatus")
    abstract void rickTechnologyBtc$invokeUpdateChunkStatus(ChunkPos pos, Visibility visibility);

    @Inject(method = "updateChunkStatus(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/server/level/FullChunkStatus;)V",
            at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$trackExtremeChunkEntities(
            ChunkPos pos, FullChunkStatus status, CallbackInfo ci) {
        if (status != FullChunkStatus.FULL
                && (Math.abs(pos.x) >= EXTREME_SECTION || Math.abs(pos.z) >= EXTREME_SECTION)) {
            this.rickTechnologyBtc$invokeUpdateChunkStatus(pos, Visibility.TRACKED);
            ci.cancel();
        }
    }

    @Inject(method = "addNewEntity(Lnet/minecraft/world/level/entity/EntityAccess;)Z",
            at = @At("RETURN"))
    private void rickTechnologyBtc$fixExtremeSectionVisibilityOnAdd(
            T entity, CallbackInfoReturnable<Boolean> cir) {
        rickTechnologyBtc$fixExtremeSectionVisibility(entity, cir);
    }

    private void rickTechnologyBtc$fixExtremeSectionVisibility(
            T entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        long sectionKey = net.minecraft.core.SectionPos.asLong(entity.blockPosition());
        EntitySection<T> section = this.rickTechnologyBtc$sectionStorage().getSection(sectionKey);
        if (section == null || section.getStatus().isAccessible()) return;
        Visibility visibility = this.rickTechnologyBtc$chunkVisibility().get(ChunkPos.asLong(entity.blockPosition()));
        if (visibility != null && visibility.isAccessible()) {
            section.updateChunkStatus(visibility);
        }
        rickTechnologyBtc$trackPortalIfUntracked(entity, section);
    }

    /** Re-runs startTracking for an untracked portal whose section is now accessible. */
    private void rickTechnologyBtc$trackPortalIfUntracked(T entity, EntitySection<T> section) {
        if (entity instanceof cn.zzydd.mcmod.rick_technology.portal.PortalEntity
                && section != null && section.getStatus().isAccessible()
                && this.rickTechnologyBtc$visibleEntityStorage().getEntity(entity.getId()) == null) {
            this.rickTechnologyBtc$invokeStartTracking(entity);
        }
    }

    /**
     * Fallback for every "chunk section becomes accessible" transition: track any
     * untracked portal in that section. Covers paths where the portal joined
     * before the section became accessible through a route the addNewEntity fix
     * does not see (e.g. the section reaches FULL after the door was added).
     */
    @Inject(method = "updateChunkStatus(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/entity/Visibility;)V",
            at = @At("RETURN"))
    private void rickTechnologyBtc$trackPortalsOnSectionAccessible(
            ChunkPos pos, Visibility visibility, CallbackInfo ci) {
        if (!visibility.isAccessible()) return;
        long sectionKey = net.minecraft.core.SectionPos.asLong(
                pos.getMinBlockX() >> 4, 0, pos.getMinBlockZ() >> 4);
        EntitySection<T> section = this.rickTechnologyBtc$sectionStorage().getSection(sectionKey);
        if (section == null) return;
        for (T entity : section.getEntities().toList()) {
            rickTechnologyBtc$trackPortalIfUntracked(entity, section);
        }
    }
}
