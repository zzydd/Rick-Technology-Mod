package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = RickPortalTechnology.MOD_ID)
public final class PortalGameEvents {
    /**
     * Portal lifecycle is driven here (once per server tick) instead of the entity
     * tick: an endpoint in an extreme chunk that is not fully loaded is never
     * entity-ticked, freezing the portal in OPENING (invisible + wall).
     */
    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        PortalPairService.tickPortals(event.getServer());
    }

    // Clone 在重生定位包之前触发。只把有效黄门授权交给原维度的边界外重生点。
    @SubscribeEvent
    public static void restoreYellowPassOnRespawn(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !RickTechnologyApi.extremeCoordinatesEnabled()
                || !(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (original.level() != player.level() || !RickTechnologyApi.hasYellowBorderPass(original)) return;

        BlockPos spawn = original.getRespawnPosition();
        if (spawn != null && original.getRespawnDimension().equals(player.level().dimension())
                && !player.level().getWorldBorder().isWithinBounds(spawn)) {
            player.setData(ModAttachments.YELLOW_BORDER_PASS_DIMENSION, player.level().dimension().location());
        }
    }

    @SubscribeEvent
    public static void afterEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel serverLevel)
                || entity instanceof PortalEntity || entity.isSpectator() || entity.isRemoved()) return;

        if (entity.hasData(ModAttachments.YELLOW_BORDER_PASS_DIMENSION)
                && !RickTechnologyApi.hasYellowBorderPass(entity)) {
            entity.removeData(ModAttachments.YELLOW_BORDER_PASS_DIMENSION);
        }

        PortalEntity lockedExit = null;
        if (entity.hasData(ModAttachments.PORTAL_EXIT_LOCK)) {
            Entity locked = serverLevel.getEntity(entity.getData(ModAttachments.PORTAL_EXIT_LOCK));
            if (locked instanceof PortalEntity portal && !portal.isRemoved()) lockedExit = portal;
        }

        if (!PortalPairService.hasLoadedPortals(serverLevel)) {
            if (lockedExit == null) entity.removeData(ModAttachments.PORTAL_EXIT_LOCK);
            return;
        }

        // The swept bounds must stay small: the portal chunk index iterates every
        // chunk the AABB touches. A stale previous-tick position (e.g. right after
        // an extreme teleport before xo/yo/zo are synced) would otherwise span
        // millions of chunks and freeze the server tick.
        net.minecraft.world.phys.Vec3 moveDelta = new net.minecraft.world.phys.Vec3(
                entity.xo, entity.yo, entity.zo).subtract(entity.position());
        moveDelta = new net.minecraft.world.phys.Vec3(
                net.minecraft.util.Mth.clamp(moveDelta.x, -1024.0, 1024.0),
                net.minecraft.util.Mth.clamp(moveDelta.y, -1024.0, 1024.0),
                net.minecraft.util.Mth.clamp(moveDelta.z, -1024.0, 1024.0));
        var sweptBounds = entity.getBoundingBox().expandTowards(moveDelta).inflate(0.25);
        for (PortalEntity portal : PortalPairService.nearbyPortals(serverLevel, sweptBounds)) {
            if (portal.phase() == PortalEntity.PHASE_CLOSING) continue;
            if (lockedExit != null && portal.getUUID().equals(lockedExit.getUUID())) continue;
            if (portal.phase() == PortalEntity.PHASE_STABLE && portal.transmissionEnabled()) {
                if (!portal.crossedPassage(entity)) continue;
                PortalTeleportService.TraversalResult result = PortalTeleportService.tryTeleport(entity, portal);
                if (result == PortalTeleportService.TraversalResult.TELEPORTED) return;
            } else if (!portal.intersectsPassage(entity)) {
                continue;
            }
            portal.resolveRigidCollision(entity);
        }


        if (lockedExit == null || !lockedExit.holdsExitLock(entity)) {
            entity.removeData(ModAttachments.PORTAL_EXIT_LOCK);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.OUTSIDE_BORDER)
                && RickTechnologyApi.hasYellowBorderPass(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private PortalGameEvents() {
    }
}
