package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import java.util.UUID;

public record WaypointMutationPayload(Action action, InteractionHand hand, UUID id, String name,
                                      int x, int y, int z, ResourceLocation dimension,
                                      boolean horizontal, int color) implements CustomPacketPayload {
    public enum Action { CREATE, UPDATE, DELETE }
    public static final UUID NEW_ID = new UUID(0L, 0L);
    public static final Type<WaypointMutationPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "waypoint_mutation"));

    public static WaypointMutationPayload decode(RegistryFriendlyByteBuf buffer) {
        return new WaypointMutationPayload(Action.values()[Math.clamp(buffer.readVarInt(), 0, 2)],
                InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)], buffer.readUUID(),
                buffer.readUtf(32), buffer.readInt(), buffer.readInt(), buffer.readInt(),
                buffer.readResourceLocation(), buffer.readBoolean(), buffer.readVarInt());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, WaypointMutationPayload payload) {
        buffer.writeVarInt(payload.action.ordinal());
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeUUID(payload.id);
        buffer.writeUtf(payload.name, 32);
        buffer.writeInt(payload.x);
        buffer.writeInt(payload.y);
        buffer.writeInt(payload.z);
        buffer.writeResourceLocation(payload.dimension);
        buffer.writeBoolean(payload.horizontal);
        buffer.writeVarInt(payload.color);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
