package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology_btc.external.ExternalSaveSummary;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record ExternalSaveListPayload(List<ExternalSaveSummary> saves, String mountedFolder) {
    public static void encode(ExternalSaveListPayload payload, FriendlyByteBuf buffer) {
        buffer.writeVarInt(payload.saves.size());
        for (ExternalSaveSummary save : payload.saves) {
            buffer.writeUtf(save.folder(), 255); buffer.writeUtf(save.name(), 255);
            buffer.writeLong(save.lastPlayed()); buffer.writeBoolean(save.compatible());
            buffer.writeUtf(save.reason(), 64); buffer.writeVarInt(save.dimensions().size());
            save.dimensions().forEach(buffer::writeResourceLocation);
        }
        buffer.writeUtf(payload.mountedFolder, 255);
    }

    public static ExternalSaveListPayload decode(FriendlyByteBuf buffer) {
        int count = Math.max(0, Math.min(buffer.readVarInt(), 1024));
        List<ExternalSaveSummary> saves = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String folder = buffer.readUtf(255), name = buffer.readUtf(255);
            long time = buffer.readLong(); boolean compatible = buffer.readBoolean();
            String reason = buffer.readUtf(64);
            int dimensions = Math.max(0, Math.min(buffer.readVarInt(), 1024));
            List<net.minecraft.resources.ResourceLocation> ids = new ArrayList<>(dimensions);
            for (int j = 0; j < dimensions; j++) ids.add(buffer.readResourceLocation());
            saves.add(new ExternalSaveSummary(folder, name, time, compatible, reason, ids));
        }
        return new ExternalSaveListPayload(List.copyOf(saves), buffer.readUtf(255));
    }

    public static void handle(ExternalSaveListPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology_btc.client.ExternalSaveClientState.receive(
                payload.saves(), payload.mountedFolder()));
        context.setPacketHandled(true);
    }
}
