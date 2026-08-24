package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record EmergencyReturnPayload() implements CustomPacketPayload {
    public static final Type<EmergencyReturnPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            RickTechnologyBeyondTheCurve.MOD_ID, "emergency_return"));

    public static EmergencyReturnPayload decode(RegistryFriendlyByteBuf buffer) {
        return new EmergencyReturnPayload();
    }

    public static void encode(RegistryFriendlyByteBuf buffer, EmergencyReturnPayload payload) {
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
