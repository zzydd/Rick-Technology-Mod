package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SetEmitterRadiusPayload(BlockPos pos, int radius, int redstoneMode) implements CustomPacketPayload {
    public static final Type<SetEmitterRadiusPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "set_emitter_radius"));
    public static SetEmitterRadiusPayload decode(RegistryFriendlyByteBuf buffer) {
        return new SetEmitterRadiusPayload(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt());
    }
    public static void encode(RegistryFriendlyByteBuf buffer, SetEmitterRadiusPayload payload) {
        buffer.writeBlockPos(payload.pos);
        buffer.writeVarInt(payload.radius);
        buffer.writeVarInt(payload.redstoneMode);
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
