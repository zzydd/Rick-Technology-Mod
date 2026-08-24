package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenExternalInventoryPayload() implements CustomPacketPayload {
    public static final Type<OpenExternalInventoryPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            RickTechnologyBeyondTheCurve.MOD_ID, "open_external_inventory"));
    public static void encode(FriendlyByteBuf buffer, OpenExternalInventoryPayload payload) { }
    public static OpenExternalInventoryPayload decode(FriendlyByteBuf buffer) { return new OpenExternalInventoryPayload(); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
