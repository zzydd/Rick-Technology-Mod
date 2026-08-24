package cn.zzydd.mcmod.rick_technology_btc.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EntitySectionStorage uses a packed, sorted long key and expands queries by
 * two blocks. At the 22-bit X/Z section seam the calculated key range wraps,
 * which makes fastutil reject the subset and crashes the server tick.
 *
 * Distinct extreme sections can alias to the same key, but the entities retain
 * their full double positions. A linear scan followed by the normal AABB test
 * is therefore slower but correct and avoids both the sorted-key overflow and
 * the previous empty-query degradation.
 */
@Mixin(EntitySectionStorage.class)
abstract class EntitySectionStorageMixin<T extends EntityAccess> {
    // The Mixin 0.8.5 annotation processor does not emit @Shadow field mappings
    // into the refmap, so production (srg-named) runs cannot locate the shadowed
    // fields. @Accessor goes through a different mapping path that does generate
    // the field entries (verified in the refmap).
    @Accessor("sections")
    abstract Long2ObjectMap<EntitySection<T>> rickTechnologyBtc$sections();

    @Accessor("intialSectionVisibility")
    abstract Long2ObjectFunction<Visibility> rickTechnologyBtc$intialSectionVisibility();

    private static final double MIN_SAFE_QUERY = -33_554_429.0;
    /*
     * The final positive section (2,097,151) is itself unsafe: its inclusive
     * final key is Long.MAX_VALUE and vanilla adds one to form the exclusive
     * subset end, wrapping it to Long.MIN_VALUE. Keep queries in section
     * 2,097,150 or below after EntitySectionStorage's two-block expansion.
     */
    private static final double MAX_SAFE_QUERY = 33_554_413.0;

    private static final int SECTION_FIELD_MASK = 0x3FFFFF; // 22 bits
    private static final int SECTION_FIELD_SPAN = 0x400000; // 2^22

    @Inject(method = "forEachAccessibleNonEmptySection", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$avoidWrappedExtremeSectionRange(
            AABB bounds,
            AbortableIterationConsumer<EntitySection<?>> consumer,
            CallbackInfo ci) {
        if (bounds.minX < MIN_SAFE_QUERY || bounds.maxX > MAX_SAFE_QUERY
                || bounds.minZ < MIN_SAFE_QUERY || bounds.maxZ > MAX_SAFE_QUERY) {
            for (EntitySection<T> section : rickTechnologyBtc$sections().values()) {
                if (!section.isEmpty() && consumer.accept(section).shouldAbort()) break;
            }
            ci.cancel();
        }
    }

    /**
     * Root cause of the invisible Far-Lands portals (1.20.1 vs 1.21.1):
     * createSection derives the initial section visibility from the chunk
     * visibility via getChunkKeyFromSectionKey, which is
     * ChunkPos.asLong(SectionPos.x(key), SectionPos.z(key)). Those extractors
     * sign-extend the packed 22-bit X/Z fields, so for chunk coords &gt;= 2^21
     * (|block| &gt;= 33_554_432) the derived chunk key wraps to a DIFFERENT chunk
     * whose chunkVisibility entry is absent =&gt; the section is created HIDDEN and
     * the entity is never startTracking'ed (never sent to the client). 1.21.1
     * has byte-identical code; there the portal usually got rescued by a later
     * chunk-status update, but on 1.20.1 the chunk may already be fully loaded
     * (observed test: ENTITY_TICKING before the portal was added), so no rescue
     * ever fires and the door stays invisible, which also makes closing and
     * replacement look broken.
     *
     * Every entity-add and section-move goes through getOrCreateSection, so fix
     * the section status here: the two 22-bit representatives of the packed
     * X/Z fields cover both the real chunk and its wrapped twin; when one of
     * them is accessible, sync the section to it (this is exactly what a later
     * vanilla chunk-status update would have done).
     */
    @Inject(method = "getOrCreateSection(J)Lnet/minecraft/world/level/entity/EntitySection;",
            at = @At("RETURN"))
    private void rickTechnologyBtc$fixExtremeSectionVisibility(
            long sectionKey, CallbackInfoReturnable<EntitySection<T>> cir) {
        EntitySection<T> section = cir.getReturnValue();
        if (section == null || section.getStatus().isAccessible()) return;
        int fx = (int) (sectionKey >>> 42) & SECTION_FIELD_MASK;
        int fz = (int) (sectionKey >>> 20) & SECTION_FIELD_MASK;
        for (int x : new int[]{fx, fx - SECTION_FIELD_SPAN}) {
            for (int z : new int[]{fz, fz - SECTION_FIELD_SPAN}) {
                Visibility visibility = this.rickTechnologyBtc$intialSectionVisibility().get(ChunkPos.asLong(x, z));
                if (visibility != null && visibility.isAccessible()) {
                    section.updateChunkStatus(visibility);
                    return;
                }
            }
        }
    }
}
