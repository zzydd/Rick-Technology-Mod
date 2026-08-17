package cn.zzydd.mcmod.rick_technology.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record WaypointMutationPayload(Action action, InteractionHand hand, UUID id, String name,
                                      int x, int y, int z, ResourceLocation dimension,
                                      boolean horizontal, int color) {
    public enum Action { CREATE, UPDATE, DELETE }
    public static final UUID NEW_ID = new UUID(0L, 0L);

    public static WaypointMutationPayload decode(FriendlyByteBuf buffer) {
        return new WaypointMutationPayload(Action.values()[Math.max(0, Math.min(buffer.readVarInt(), 2))],
                InteractionHand.values()[Math.max(0, Math.min(buffer.readVarInt(), 1))], buffer.readUUID(),
                buffer.readUtf(32), buffer.readInt(), buffer.readInt(), buffer.readInt(),
                buffer.readResourceLocation(), buffer.readBoolean(), buffer.readVarInt());
    }

    public static void encode(WaypointMutationPayload payload, FriendlyByteBuf buffer) {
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

    public static void handle(WaypointMutationPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ModNetworking.handleWaypointMutation(payload, context.getSender()));
        context.setPacketHandled(true);
    }
}
