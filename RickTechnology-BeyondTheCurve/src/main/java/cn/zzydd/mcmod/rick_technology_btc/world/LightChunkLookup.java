package cn.zzydd.mcmod.rick_technology_btc.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/** 光照队列会压缩方块坐标。只在本世界的光照引擎内记录仍启用的远端列。 */
public final class LightChunkLookup implements LightChunkGetter {
    public interface Access {
        LightChunkLookup rickTechnologyBtc$getLightChunks();
    }

    private final LightChunkGetter source;
    private final Long2ObjectOpenHashMap<Set<ChunkPos>> columns = new Long2ObjectOpenHashMap<>();

    public LightChunkLookup(LightChunkGetter source) {
        this.source = source;
    }

    public void setEnabled(ChunkPos pos, boolean enabled) {
        long key = SectionPos.getZeroNode(pos.x, pos.z);
        if (SectionPos.x(key) == pos.x && SectionPos.z(key) == pos.z) return;
        if (enabled) {
            columns.computeIfAbsent(key, ignored -> new HashSet<>()).add(pos);
        } else {
            Set<ChunkPos> matches = columns.get(key);
            if (matches != null && matches.remove(pos) && matches.isEmpty()) columns.remove(key);
        }
    }

    public boolean hasFarColumns() {
        return !columns.isEmpty();
    }

    @Override
    @Nullable
    public LightChunk getChunkForLighting(int x, int z) {
        LightChunk chunk = source.getChunkForLighting(x, z);
        if (chunk != null || columns.isEmpty()) return chunk;
        long key = SectionPos.getZeroNode(x, z);
        if (SectionPos.x(key) != x || SectionPos.z(key) != z) return null;
        Set<ChunkPos> matches = columns.get(key);
        if (matches == null || matches.size() != 1) return null;
        ChunkPos actual = matches.iterator().next();
        return source.getChunkForLighting(actual.x, actual.z);
    }

    @Override
    public void onLightUpdate(LightLayer layer, SectionPos pos) {
        // 没有唯一归属时，不向猜测的远端区块发送更新。
        Set<ChunkPos> matches = columns.get(SectionPos.getZeroNode(pos.x(), pos.z()));
        if (matches != null && source.getChunkForLighting(pos.x(), pos.z()) == null) {
            if (matches.size() != 1) return;
            pos = SectionPos.of(matches.iterator().next(), pos.y());
        }
        source.onLightUpdate(layer, pos);
    }

    @Override
    public BlockGetter getLevel() {
        return source.getLevel();
    }
}
