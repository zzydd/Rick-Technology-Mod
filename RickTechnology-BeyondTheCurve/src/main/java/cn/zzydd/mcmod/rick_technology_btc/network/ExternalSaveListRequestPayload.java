package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ExternalSaveListRequestPayload() implements CustomPacketPayload {
    public static final Type<ExternalSaveListRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickTechnologyBeyondTheCurve.MOD_ID, "external_save_list_request"));
    public static void encode(FriendlyByteBuf buffer, ExternalSaveListRequestPayload payload) { }
    public static ExternalSaveListRequestPayload decode(FriendlyByteBuf buffer) { return new ExternalSaveListRequestPayload(); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
