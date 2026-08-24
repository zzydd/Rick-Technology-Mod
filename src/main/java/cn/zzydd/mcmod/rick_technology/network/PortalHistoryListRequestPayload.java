package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

public record PortalHistoryListRequestPayload(InteractionHand hand, int offset) implements CustomPacketPayload {
    public static final Type<PortalHistoryListRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "portal_history_request"));

    public static PortalHistoryListRequestPayload decode(RegistryFriendlyByteBuf buffer) {
        return new PortalHistoryListRequestPayload(
                InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)],
                Math.max(0, buffer.readVarInt()));
    }

    public static void encode(RegistryFriendlyByteBuf buffer, PortalHistoryListRequestPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeVarInt(Math.max(0, payload.offset));
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
