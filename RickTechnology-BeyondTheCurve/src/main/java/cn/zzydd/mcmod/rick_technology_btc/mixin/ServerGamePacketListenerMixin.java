package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.BoundaryAccess;
import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerMixin {
    @Accessor("player")
    abstract ServerPlayer rickTechnologyBtc$player();

    private static boolean rickTechnologyBtc$isExtreme(double x, double z) {
        return Math.abs(x) >= 30_000_000.0 || Math.abs(z) >= 30_000_000.0;
    }

    @Redirect(
            method = "teleport(DDDFFLjava/util/Set;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;absMoveTo(DDDFF)V")
    )
    private void rickTechnologyBtc$applyExtremeTeleportPosition(
            ServerPlayer teleportedPlayer, double x, double y, double z, float yaw, float pitch) {
        if (BoundaryAccess.mayUseExtremeCoordinates(teleportedPlayer)) {
            // ServerGamePacketListenerImpl normally enters Entity.absMoveTo here,
            // which hard-clamps X/Z to +/-30,000,000 before the position packet is
            // acknowledged. moveTo performs the same full position/rotation reset
            // without that coordinate clamp.
            double safeX = BoundaryAccess.clampHorizontal(teleportedPlayer, x, -3.0E7, 3.0E7);
            double safeZ = BoundaryAccess.clampHorizontal(teleportedPlayer, z, -3.0E7, 3.0E7);
            teleportedPlayer.moveTo(safeX, y, safeZ, yaw, pitch);
            if (rickTechnologyBtc$isExtreme(x, z)) {
                RickTechnologyBeyondTheCurve.LOGGER.info(
                        "[BTC_COORD] Connection teleport bypass: requested=({}, {}, {}) actual=({}, {}, {})",
                        x, y, z, teleportedPlayer.getX(), teleportedPlayer.getY(), teleportedPlayer.getZ());
            }
        } else {
            teleportedPlayer.absMoveTo(x, y, z, yaw, pitch);
            if (rickTechnologyBtc$isExtreme(x, z)) {
                RickTechnologyBeyondTheCurve.LOGGER.warn(
                        "[BTC_COORD] Connection teleport was not authorized: requested=({}, {}, {}) actual=({}, {}, {})",
                        x, y, z, teleportedPlayer.getX(), teleportedPlayer.getY(), teleportedPlayer.getZ());
            }
        }
    }

    @Redirect(
            method = "handleMovePlayer",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;clampHorizontal(D)D")
    )
    private double rickTechnologyBtc$acceptExtremePlayerMovement(double value) {
        ServerPlayer player = rickTechnologyBtc$player();
        return BoundaryAccess.mayUseExtremeCoordinates(player)
                ? BoundaryAccess.clampHorizontal(player, value, -3.0E7, 3.0E7)
                : net.minecraft.util.Mth.clamp(value, -3.0E7, 3.0E7);
    }
}
