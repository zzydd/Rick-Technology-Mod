package cn.zzydd.mcmod.rick_technology_btc.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record EmergencyReturnPayload() {
    public static EmergencyReturnPayload decode(FriendlyByteBuf buffer) {
        return new EmergencyReturnPayload();
    }

    public static void encode(EmergencyReturnPayload payload, FriendlyByteBuf buffer) {
    }

    public static void handle(EmergencyReturnPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> BtcNetworking.handleEmergencyReturn(payload, context.getSender()));
        context.setPacketHandled(true);
    }
}
