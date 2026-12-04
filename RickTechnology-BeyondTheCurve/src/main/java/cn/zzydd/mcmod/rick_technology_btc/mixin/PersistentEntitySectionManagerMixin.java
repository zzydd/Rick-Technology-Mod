package cn.zzydd.mcmod.rick_technology_btc.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Function;
import java.util.stream.Stream;

/**
 * 保存与首次追踪均使用实体真实区块，不能用截断后的区段键推回 X/Z。
 */
@Mixin(PersistentEntitySectionManager.class)
abstract class PersistentEntitySectionManagerMixin<T extends EntityAccess> {
    @Accessor("chunkVisibility")
    abstract Long2ObjectMap<Visibility> rickTechnologyBtc$chunkVisibility();


    // 原版在 addEntityWithoutEvent 返回前已决定是否开始追踪，需要在加入区段时确定可见性。
    @ModifyVariable(method = "addEntityWithoutEvent", at = @At("STORE"), ordinal = 0, remap = false)
    private EntitySection<T> rickTechnologyBtc$initialVisibility(EntitySection<T> section, T entity) {
        if (section.isEmpty()) {
            section.updateChunkStatus(rickTechnologyBtc$chunkVisibility().get(ChunkPos.asLong(entity.blockPosition())));
        }
        return section;
    }

    // 存盘和卸载共用这个流。只保存当前区块的实体，避免同键区块相互写入或移除。
    @Redirect(method = "storeChunkSections", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;flatMap(Ljava/util/function/Function;)Ljava/util/stream/Stream;",
            remap = false))
    private Stream<T> rickTechnologyBtc$entitiesInChunk(Stream<EntitySection<T>> sections,
            Function<EntitySection<T>, Stream<T>> mapper, long chunkPos) {
        return sections.flatMap(mapper).filter(entity -> ChunkPos.asLong(entity.blockPosition()) == chunkPos);
    }
}
