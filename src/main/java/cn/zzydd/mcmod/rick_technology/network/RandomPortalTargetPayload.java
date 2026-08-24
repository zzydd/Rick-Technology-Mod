package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

public record RandomPortalTargetPayload(InteractionHand hand, ResourceLocation dimension, int x, int y, int z)
        implements CustomPacketPayload {
    public static final Type<RandomPortalTargetPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "random_portal_target"));

    public static RandomPortalTargetPayload decode(RegistryFriendlyByteBuf buffer) {
        return new RandomPortalTargetPayload(InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)],
                buffer.readResourceLocation(), buffer.readInt(), buffer.readInt(), buffer.readInt());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, RandomPortalTargetPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
        buffer.writeResourceLocation(payload.dimension);
        buffer.writeInt(payload.x); buffer.writeInt(payload.y); buffer.writeInt(payload.z);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
