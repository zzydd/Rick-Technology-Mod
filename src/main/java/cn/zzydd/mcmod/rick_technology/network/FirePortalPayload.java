package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

public record FirePortalPayload(InteractionHand hand) implements CustomPacketPayload {
    public static final Type<FirePortalPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "fire_portal"));

    public static FirePortalPayload decode(RegistryFriendlyByteBuf buffer) {
        return new FirePortalPayload(InteractionHand.values()[Math.clamp(buffer.readVarInt(), 0, 1)]);
    }
    public static void encode(RegistryFriendlyByteBuf buffer, FirePortalPayload payload) {
        buffer.writeVarInt(payload.hand.ordinal());
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
