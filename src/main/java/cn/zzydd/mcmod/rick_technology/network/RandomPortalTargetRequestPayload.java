package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

public record RandomPortalTargetRequestPayload(InteractionHand hand, ResourceLocation dimension)
        implements CustomPacketPayload {
    public static final Type<RandomPortalTargetRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "random_portal_target_request"));

    public static RandomPortalTargetRequestPayload decode(RegistryFriendlyByteBuf buffer) {
        return new RandomPortalTargetRequestPayload(
                InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)], buffer.readResourceLocation());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, RandomPortalTargetRequestPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeResourceLocation(payload.dimension);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
