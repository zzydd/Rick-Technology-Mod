package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypoint;
import cn.zzydd.mcmod.rick_technology.waypoint.WaypointSortMode;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.List;

public record WaypointListPayload(InteractionHand hand, int maximum, WaypointSortMode sortMode,
                                  boolean descending, List<PortalWaypoint> waypoints) implements CustomPacketPayload {
    public static final Type<WaypointListPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "waypoint_list"));

    public static WaypointListPayload decode(RegistryFriendlyByteBuf buffer) {
        InteractionHand hand = InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)];
        int maximum = Math.clamp(buffer.readVarInt(), 1, 1000);
        WaypointSortMode sortMode = WaypointSortMode.byId(buffer.readVarInt());
        boolean descending = buffer.readBoolean();
        int count = Math.clamp(buffer.readVarInt(), 0, 1000);
        List<PortalWaypoint> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new PortalWaypoint(buffer.readUUID(), buffer.readUtf(32), buffer.readInt(), buffer.readInt(),
                    buffer.readInt(), buffer.readResourceLocation(), buffer.readBoolean(),
                    buffer.readVarInt(), buffer.readLong()));
        }
        return new WaypointListPayload(hand, maximum, sortMode, descending, List.copyOf(entries));
    }

    public static void encode(RegistryFriendlyByteBuf buffer, WaypointListPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeVarInt(payload.maximum);
        buffer.writeVarInt(payload.sortMode.ordinal());
        buffer.writeBoolean(payload.descending);
        buffer.writeVarInt(payload.waypoints.size());
        for (PortalWaypoint entry : payload.waypoints) {
            buffer.writeUUID(entry.id());
            buffer.writeUtf(entry.name(), 32);
            buffer.writeInt(entry.x()); buffer.writeInt(entry.y()); buffer.writeInt(entry.z());
            buffer.writeResourceLocation(entry.dimension());
            buffer.writeBoolean(entry.horizontal());
            buffer.writeVarInt(entry.color());
            buffer.writeLong(entry.createdAt());
        }
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
