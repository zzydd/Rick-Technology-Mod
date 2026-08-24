package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import java.util.UUID;

public record PortalHistoryMutationPayload(Action action, InteractionHand hand, UUID id)
        implements CustomPacketPayload {
    public enum Action { DELETE, CLEAR }
    public static final UUID NO_ID = new UUID(0L, 0L);
    public static final Type<PortalHistoryMutationPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "portal_history_mutation"));

    public static PortalHistoryMutationPayload decode(RegistryFriendlyByteBuf buffer) {
        return new PortalHistoryMutationPayload(Action.values()[Math.clamp(buffer.readVarInt(), 0, 1)],
                InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)], buffer.readUUID());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, PortalHistoryMutationPayload payload) {
        buffer.writeVarInt(payload.action.ordinal());
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeUUID(payload.id);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
