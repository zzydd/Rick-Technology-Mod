package cn.zzydd.mcmod.rick_technology_btc.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ExternalSaveListRequestPayload() {
    public static void encode(ExternalSaveListRequestPayload payload, FriendlyByteBuf buffer) {
    }

    public static ExternalSaveListRequestPayload decode(FriendlyByteBuf buffer) {
        return new ExternalSaveListRequestPayload();
    }

    public static void handle(ExternalSaveListRequestPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> BtcNetworking.handleExternalSaveListRequest(payload, context.getSender()));
        context.setPacketHandled(true);
    }
}
