package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record EmitterSettingsAppliedPayload(BlockPos pos, int radius, int redstoneMode)
        implements CustomPacketPayload {
    public static final Type<EmitterSettingsAppliedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "emitter_settings_applied"));

    public static EmitterSettingsAppliedPayload decode(RegistryFriendlyByteBuf buffer) {
        return new EmitterSettingsAppliedPayload(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void encode(RegistryFriendlyByteBuf buffer, EmitterSettingsAppliedPayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeVarInt(payload.radius());
        buffer.writeVarInt(payload.redstoneMode());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
