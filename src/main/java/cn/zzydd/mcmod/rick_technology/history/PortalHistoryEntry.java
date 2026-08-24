package cn.zzydd.mcmod.rick_technology.history;

import cn.zzydd.mcmod.rick_technology.portal.PortalStyle;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record PortalHistoryEntry(UUID id, Endpoint source, Endpoint destination,
                                 PortalStyle style, long createdAt) {
    public record Endpoint(int x, int y, int z, ResourceLocation dimension, boolean horizontal) {
    }
}
