package cn.zzydd.mcmod.rick_technology.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ClosePortalPayload() {
    public static ClosePortalPayload decode(FriendlyByteBuf buffer) {
        return new ClosePortalPayload();
    }

    public static void encode(ClosePortalPayload payload, FriendlyByteBuf buffer) {
    }

    public static void handle(ClosePortalPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                cn.zzydd.mcmod.rick_technology.portal.PortalPairService.closeOwned(context.getSender(), context.getSender());
            }
        });
        context.setPacketHandled(true);
    }
}
