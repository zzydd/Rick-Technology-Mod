package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalSaveSummary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record ExternalSaveListPayload(List<ExternalSaveSummary> saves, String mountedFolder) implements CustomPacketPayload {
    public static final Type<ExternalSaveListPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickTechnologyBeyondTheCurve.MOD_ID, "external_save_list"));

    public static void encode(RegistryFriendlyByteBuf buffer, ExternalSaveListPayload payload) {
        buffer.writeVarInt(payload.saves.size());
        for (ExternalSaveSummary save : payload.saves) {
            buffer.writeUtf(save.folder(), 255); buffer.writeUtf(save.name(), 255);
            buffer.writeLong(save.lastPlayed()); buffer.writeBoolean(save.compatible());
            buffer.writeUtf(save.reason(), 64); buffer.writeVarInt(save.dimensions().size());
            save.dimensions().forEach(buffer::writeResourceLocation);
        }
        buffer.writeUtf(payload.mountedFolder, 255);
    }

    public static ExternalSaveListPayload decode(RegistryFriendlyByteBuf buffer) {
        int count = Math.clamp(buffer.readVarInt(), 0, 1024);
        List<ExternalSaveSummary> saves = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String folder = buffer.readUtf(255), name = buffer.readUtf(255);
            long time = buffer.readLong(); boolean compatible = buffer.readBoolean();
            String reason = buffer.readUtf(64); int dimensions = Math.clamp(buffer.readVarInt(), 0, 1024);
            List<ResourceLocation> ids = new ArrayList<>(dimensions);
            for (int j = 0; j < dimensions; j++) ids.add(buffer.readResourceLocation());
            saves.add(new ExternalSaveSummary(folder, name, time, compatible, reason, ids));
        }
        return new ExternalSaveListPayload(List.copyOf(saves), buffer.readUtf(255));
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
