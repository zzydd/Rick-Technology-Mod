package cn.zzydd.mcmod.rick_technology_btc.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSortedSet;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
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
    @Shadow @Final private Long2ObjectMap<EntitySection<T>> sections;

    @Shadow @Final private Long2ObjectFunction<Visibility> intialSectionVisibility;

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

    // 按区块加载、保存和卸载实体时，最后一列的闭区间上界是 Long.MAX_VALUE。
    // 原版加一后回绕到 Long.MIN_VALUE，此时取集合尾部才能包含最后一个区段。
    @Redirect(method = "getChunkSections", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/longs/LongSortedSet;subSet(JJ)Lit/unimi/dsi/fastutil/longs/LongSortedSet;",
            remap = false))
    private LongSortedSet rickTechnologyBtc$chunkSectionRange(LongSortedSet ids, long from, long toExclusive) {
        return toExclusive == Long.MIN_VALUE ? ids.tailSet(from) : ids.subSet(from, toExclusive);
    }

    // 还原 22 位区段键会丢掉远端区块号的高位。同一区段键也可能包含多个实际区块。
    @Inject(method = "getAllChunksWithExistingSections", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$collectRealChunks(CallbackInfoReturnable<LongSet> cir) {
        LongSet chunks = new LongOpenHashSet();
        for (EntitySection<T> section : sections.values()) {
            section.getEntities().forEach(entity -> chunks.add(ChunkPos.asLong(entity.blockPosition())));
        }
        cir.setReturnValue(chunks);
    }

    @Inject(method = "forEachAccessibleNonEmptySection", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$avoidWrappedExtremeSectionRange(
            AABB bounds,
            AbortableIterationConsumer<EntitySection<?>> consumer,
            CallbackInfo ci) {
        if (bounds.minX < MIN_SAFE_QUERY || bounds.maxX > MAX_SAFE_QUERY
                || bounds.minZ < MIN_SAFE_QUERY || bounds.maxZ > MAX_SAFE_QUERY) {
            for (EntitySection<T> section : sections.values()) {
                if (!section.isEmpty() && consumer.accept(section).shouldAbort()) break;
            }
            ci.cancel();
        }
    }

    /**
     * 根因：createSection 用 getChunkKeyFromSectionKey 推导 chunk key 时，
     * SectionPos.x/z 的算术右移让 |区块|>=2^21 的 key 回绕成负数（真实 2097155
     * -> 解出 -2097149），查到另一区块的可见性（默认 HIDDEN）-> 区块状态 HIDDEN
     * -> 实体永不 startTracking -> 客户端收不到（不可见）。每次实体加入/区块移动
     * 都经 getOrCreateSection，故在 RETURN 用 22 位字段的两个代表值（真实坐标与
     * 回绕孪生坐标，共 4 个候选 chunk key）重查可见性；命中可访问状态就把区块状态
     * 同步过去（等价于原版稍后到来的区块状态更新会做的"抢救"）。覆盖：实体加入、
     * 区块移动、持久化实体加载三条路径。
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
                Visibility visibility = this.intialSectionVisibility.get(ChunkPos.asLong(x, z));
                if (visibility != null && visibility.isAccessible()) {
                    section.updateChunkStatus(visibility);
                    cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve.LOGGER.info(
                            "[FIX] fixed extreme section visibility sectionKey={} x={} z={} -> {}", sectionKey, x, z, visibility);
                    return;
                }
            }
        }
    }
}
