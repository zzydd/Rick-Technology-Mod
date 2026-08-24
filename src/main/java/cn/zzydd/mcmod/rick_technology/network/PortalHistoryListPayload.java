package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.portal.PortalStyle;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.List;

public record PortalHistoryListPayload(InteractionHand hand, int offset, int total,
                                       List<PortalHistoryEntry> entries)
        implements CustomPacketPayload {
    public static final int PAGE_SIZE = 100;
    public static final Type<PortalHistoryListPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "portal_history_list"));

    public static PortalHistoryListPayload decode(RegistryFriendlyByteBuf buffer) {
        InteractionHand hand = InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)];
        int offset = Math.max(0, buffer.readVarInt());
        int total = Math.max(0, buffer.readVarInt());
        int count = buffer.readVarInt();
        if (count < 0 || count > PAGE_SIZE) {
            throw new IllegalArgumentException("Portal history page exceeds " + PAGE_SIZE + " entries");
        }
        List<PortalHistoryEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new PortalHistoryEntry(buffer.readUUID(), endpoint(buffer), endpoint(buffer),
                    PortalStyle.byId(buffer.readVarInt()), buffer.readLong()));
        }
        return new PortalHistoryListPayload(hand, offset, total, List.copyOf(entries));
    }

    public static void encode(RegistryFriendlyByteBuf buffer, PortalHistoryListPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeVarInt(Math.max(0, payload.offset));
        buffer.writeVarInt(Math.max(0, payload.total));
        if (payload.entries.size() > PAGE_SIZE) {
            throw new IllegalArgumentException("Portal history page exceeds " + PAGE_SIZE + " entries");
        }
        buffer.writeVarInt(payload.entries.size());
        for (PortalHistoryEntry entry : payload.entries) {
            buffer.writeUUID(entry.id());
            endpoint(buffer, entry.source());
            endpoint(buffer, entry.destination());
            buffer.writeVarInt(entry.style().ordinal());
            buffer.writeLong(entry.createdAt());
        }
    }

    private static PortalHistoryEntry.Endpoint endpoint(RegistryFriendlyByteBuf buffer) {
        return new PortalHistoryEntry.Endpoint(buffer.readInt(), buffer.readInt(), buffer.readInt(),
                buffer.readResourceLocation(), buffer.readBoolean());
    }

    private static void endpoint(RegistryFriendlyByteBuf buffer, PortalHistoryEntry.Endpoint endpoint) {
        buffer.writeInt(endpoint.x()); buffer.writeInt(endpoint.y()); buffer.writeInt(endpoint.z());
        buffer.writeResourceLocation(endpoint.dimension());
        buffer.writeBoolean(endpoint.horizontal());
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
