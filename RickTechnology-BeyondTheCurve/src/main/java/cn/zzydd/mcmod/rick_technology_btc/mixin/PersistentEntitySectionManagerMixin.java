package cn.zzydd.mcmod.rick_technology_btc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

/**
 * 保存与首次追踪均使用实体真实区块，不能用截断后的区段键推回 X/Z。
 */
@Mixin(PersistentEntitySectionManager.class)
abstract class PersistentEntitySectionManagerMixin<T extends EntityAccess> {
    @Shadow @Final private Long2ObjectMap<Visibility> chunkVisibility;

    // 原版在 addEntityWithoutEvent 返回前已决定是否开始追踪，需要在加入区段时确定可见性。
    @ModifyExpressionValue(method = "addEntityWithoutEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/entity/EntitySectionStorage;getOrCreateSection(J)Lnet/minecraft/world/level/entity/EntitySection;"))
    private EntitySection<T> rickTechnologyBtc$initialVisibility(EntitySection<T> section, T entity) {
        if (section.isEmpty()) {
            section.updateChunkStatus(chunkVisibility.get(ChunkPos.asLong(entity.blockPosition())));
        }
        return section;
    }

    // 存盘和卸载共用这个流。只保存当前区块的实体，避免同键区块相互写入或移除。
    @ModifyExpressionValue(method = "storeChunkSections", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;flatMap(Ljava/util/function/Function;)Ljava/util/stream/Stream;",
            remap = false))
    private Stream<T> rickTechnologyBtc$entitiesInChunk(Stream<T> entities, long chunkPos) {
        return entities.filter(entity -> ChunkPos.asLong(entity.blockPosition()) == chunkPos);
    }
}
