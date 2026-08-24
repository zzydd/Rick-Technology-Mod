package cn.zzydd.mcmod.rick_technology_btc.external;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record ExternalSaveSummary(String folder, String name, long lastPlayed,
                                  boolean compatible, String reason, List<ResourceLocation> dimensions) {
    public ExternalSaveSummary {
        dimensions = List.copyOf(dimensions);
    }
}
