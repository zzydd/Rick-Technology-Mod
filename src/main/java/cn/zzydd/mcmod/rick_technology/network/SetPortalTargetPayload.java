package cn.zzydd.mcmod.rick_technology.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetPortalTargetPayload(InteractionHand hand, int x, int y, int z, ResourceLocation dimension,
                                     boolean horizontal, int sourcePortalDistance) {
    public static SetPortalTargetPayload decode(FriendlyByteBuf buffer) {
        return new SetPortalTargetPayload(InteractionHand.values()[Math.max(0, Math.min(buffer.readVarInt(), 1))],
                buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readResourceLocation(),
                buffer.readBoolean(), buffer.readVarInt());
    }

    public static void encode(SetPortalTargetPayload payload, FriendlyByteBuf buffer) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeInt(payload.x);
        buffer.writeInt(payload.y);
        buffer.writeInt(payload.z);
        buffer.writeResourceLocation(payload.dimension);
        buffer.writeBoolean(payload.horizontal);
        buffer.writeVarInt(payload.sourcePortalDistance);
    }

    public static void handle(SetPortalTargetPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ModNetworking.handleSetTarget(payload, context.getSender()));
        context.setPacketHandled(true);
    }
}
