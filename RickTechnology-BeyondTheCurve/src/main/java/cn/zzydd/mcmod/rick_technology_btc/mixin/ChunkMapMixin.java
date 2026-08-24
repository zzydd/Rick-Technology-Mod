package cn.zzydd.mcmod.rick_technology_btc.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Prevents packed SectionPos aliases from suppressing chunk tracking after an extreme teleport. */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    @ModifyVariable(method = "move", at = @At("STORE"), ordinal = 2)
    private boolean rickTechnologyBtc$compareFullPlayerSection(
            boolean packedPositionChanged, ServerPlayer player) {
        return !player.getLastSectionPos().equals(SectionPos.of(player));
    }
}
