package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClosePortalPayload() implements CustomPacketPayload {
    public static final Type<ClosePortalPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "close_portal"));

    public static ClosePortalPayload decode(RegistryFriendlyByteBuf buffer) {
        return new ClosePortalPayload();
    }

    public static void encode(RegistryFriendlyByteBuf buffer, ClosePortalPayload payload) {
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
