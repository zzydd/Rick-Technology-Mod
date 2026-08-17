package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

public record SetPortalTargetPayload(InteractionHand hand, int x, int y, int z, ResourceLocation dimension,
                                     boolean horizontal, int sourcePortalDistance)
        implements CustomPacketPayload {
    public static final Type<SetPortalTargetPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "set_portal_target"));

    public static SetPortalTargetPayload decode(RegistryFriendlyByteBuf buffer) {
        return new SetPortalTargetPayload(InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)],
                buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readResourceLocation(),
                buffer.readBoolean(), buffer.readVarInt());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, SetPortalTargetPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeInt(payload.x);
        buffer.writeInt(payload.y);
        buffer.writeInt(payload.z);
        buffer.writeResourceLocation(payload.dimension);
        buffer.writeBoolean(payload.horizontal);
        buffer.writeVarInt(payload.sourcePortalDistance);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
