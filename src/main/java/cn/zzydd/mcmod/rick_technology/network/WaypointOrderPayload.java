package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.waypoint.WaypointSortMode;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import java.util.UUID;

public record WaypointOrderPayload(Action action, InteractionHand hand, UUID id,
                                   WaypointSortMode sortMode, boolean descending) implements CustomPacketPayload {
    public enum Action { MOVE_UP, MOVE_DOWN, SET_SORT }
    public static final Type<WaypointOrderPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "waypoint_order"));

    public static WaypointOrderPayload decode(RegistryFriendlyByteBuf buffer) {
        return new WaypointOrderPayload(Action.values()[Math.clamp(buffer.readVarInt(), 0, 2)],
                InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)], buffer.readUUID(),
                WaypointSortMode.byId(buffer.readVarInt()), buffer.readBoolean());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, WaypointOrderPayload payload) {
        buffer.writeVarInt(payload.action.ordinal());
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeUUID(payload.id);
        buffer.writeVarInt(payload.sortMode.ordinal());
        buffer.writeBoolean(payload.descending);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
