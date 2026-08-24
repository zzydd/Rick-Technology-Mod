package cn.zzydd.mcmod.rick_technology_btc.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record OpenExternalInventoryPayload() {
    public static void encode(OpenExternalInventoryPayload payload, FriendlyByteBuf buffer) {
    }

    public static OpenExternalInventoryPayload decode(FriendlyByteBuf buffer) {
        return new OpenExternalInventoryPayload();
    }

    public static void handle(OpenExternalInventoryPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> BtcNetworking.handleOpenExternalInventory(payload, context.getSender()));
        context.setPacketHandled(true);
    }
}
