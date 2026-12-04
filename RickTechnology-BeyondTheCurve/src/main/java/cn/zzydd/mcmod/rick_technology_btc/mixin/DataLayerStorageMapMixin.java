package cn.zzydd.mcmod.rick_technology_btc.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(DataLayerStorageMap.class)
abstract class DataLayerStorageMapMixin {
    // Long.MAX_VALUE 对应合法区段 (2097151, -1, -1)，空缓存会误命中并返回 null。
    // 空槽改用最高合法区段再往上两层的键，避开光照引擎额外保留的一层。
    @ModifyConstant(method = "clearCache", constant = @Constant(longValue = Long.MAX_VALUE))
    private long rickTechnologyBtc$unusedLightSectionKey(long original) {
        return SectionPos.asLong(0, SectionPos.blockToSectionCoord(DimensionType.MAX_Y) + 2, 0);
    }
}
