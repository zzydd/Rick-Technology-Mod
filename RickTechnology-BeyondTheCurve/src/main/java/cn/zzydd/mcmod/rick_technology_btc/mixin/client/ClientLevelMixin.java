package cn.zzydd.mcmod.rick_technology_btc.mixin.client;

import cn.zzydd.mcmod.rick_technology_btc.world.LightChunkLookup;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    // 单方块和整段增量包都会压缩 X/Z。优先使用原坐标，只还原已加载且归属唯一的远端列。
    @ModifyVariable(method = "setServerVerifiedBlockState", at = @At("HEAD"), argsOnly = true)
    private BlockPos rickTechnologyBtc$restoreBlockUpdate(BlockPos pos) {
        ClientLevel level = (ClientLevel)(Object)this;
        LightChunkLookup lookup = ((LightChunkLookup.Access)level.getLightEngine()).rickTechnologyBtc$getLightChunks();
        if (!lookup.hasFarColumns()) return pos;

        int x = SectionPos.blockToSectionCoord(pos.getX());
        int z = SectionPos.blockToSectionCoord(pos.getZ());
        if (!(lookup.getChunkForLighting(x, z) instanceof LevelChunk chunk)) return pos;
        ChunkPos actual = chunk.getPos();
        if (actual.x == x && actual.z == z) return pos;
        return actual.getBlockAt(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
    }
}
