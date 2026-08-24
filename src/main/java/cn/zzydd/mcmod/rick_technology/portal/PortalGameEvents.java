package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.util.EntityPortalData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RickPortalTechnology.MOD_ID)
public final class PortalGameEvents {
    /**
     * Portal lifecycle is driven here (once per server tick) instead of the entity
     * tick: on 1.20.1 an endpoint in an extreme chunk that is not fully loaded is
     * never entity-ticked, freezing the portal in OPENING (invisible + wall).
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PortalPairService.tickPortals(event.getServer());
        }
    }

    /**
     * Forge 1.20.1 has no generic entity-tick event. Portal interaction is
     * instead evaluated from the level tick, scanning only the small set of
     * chunks that actually contain portal endpoints (the spatial index), so the
     * per-tick cost stays proportional to the number of loaded portals.
     */
    @SubscribeEvent
    public static void afterLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel serverLevel)) return;
        if (!PortalPairService.hasLoadedPortals(serverLevel)) return;

        Set<Entity> processed = new HashSet<>();
        for (long chunkKey : PortalPairService.loadedPortalChunkKeys(serverLevel)) {
            int[] yBounds = PortalPairService.portalYBounds(serverLevel, chunkKey);
            if (yBounds == null) continue;
            int chunkMinX = ChunkPos.getX(chunkKey) * 16;
            int chunkMinZ = ChunkPos.getZ(chunkKey) * 16;
            // One extra block on every side covers sweeps crossing chunk borders.
            // The vertical range is limited to one section around the doors: a
            // portal face is a fixed-height disc, so an entity must pass within
            // a few blocks of its centre to interact (sweeps are small).
            int minY = Math.max(serverLevel.getMinBuildHeight(), yBounds[0] - 16);
            int maxY = Math.min(serverLevel.getMaxBuildHeight(), yBounds[1] + 16);
            AABB area = new AABB(chunkMinX - 1, minY, chunkMinZ - 1,
                    chunkMinX + 17, maxY, chunkMinZ + 17);
            for (Entity entity : serverLevel.getEntitiesOfClass(Entity.class, area,
                    e -> !(e instanceof PortalEntity) && !e.isSpectator() && !e.isRemoved())) {
                if (processed.add(entity)) tickPortalInteraction(entity, serverLevel);
            }
        }
    }

    private static void tickPortalInteraction(Entity entity, ServerLevel serverLevel) {
        if (EntityPortalData.hasYellowBorderPass(entity)
                && !RickTechnologyApi.hasYellowBorderPass(entity)) {
            EntityPortalData.removeYellowBorderPass(entity);
        }

        PortalEntity lockedExit = null;
        if (EntityPortalData.hasExitLock(entity)) {
            Entity locked = serverLevel.getEntity(EntityPortalData.exitLock(entity));
            if (locked instanceof PortalEntity portal && !portal.isRemoved()) lockedExit = portal;
        }

        // The swept bounds must stay small: the portal chunk index iterates every
        // chunk the AABB touches. A stale previous-tick position (e.g. right after
        // an extreme teleport before xo/yo/zo are synced) would otherwise span
        // millions of chunks and freeze the server tick.
        Vec3 moveDelta = new Vec3(entity.xo, entity.yo, entity.zo).subtract(entity.position());
        moveDelta = new Vec3(
                net.minecraft.util.Mth.clamp(moveDelta.x, -1024.0, 1024.0),
                net.minecraft.util.Mth.clamp(moveDelta.y, -1024.0, 1024.0),
                net.minecraft.util.Mth.clamp(moveDelta.z, -1024.0, 1024.0));
        var sweptBounds = entity.getBoundingBox().expandTowards(moveDelta).inflate(0.25);
        List<PortalEntity> nearby = PortalPairService.nearbyPortals(serverLevel, sweptBounds);
        for (PortalEntity portal : nearby) {
            if (portal.phase() != PortalEntity.PHASE_STABLE) continue;
            if (lockedExit != null && portal.getUUID().equals(lockedExit.getUUID())) continue;
            if (portal.transmissionEnabled()) {
                if (!portal.crossedPassage(entity)) continue;
                PortalTeleportService.TraversalResult result = PortalTeleportService.tryTeleport(entity, portal);
                if (result == PortalTeleportService.TraversalResult.TELEPORTED) return;
            } else if (!portal.intersectsPassage(entity)) {
                continue;
            }
            portal.resolveRigidCollision(entity);
        }

        if (lockedExit == null || !lockedExit.holdsExitLock(entity)) {
            EntityPortalData.removeExitLock(entity);
        }
    }

    /**
     * Forge 1.20.1 fires LivingHurtEvent inside actuallyHurt, after hurt() has
     * already decided to broadcast damage events and play the hurt sound. Cancelling
     * it removes the damage but leaves the sound. LivingAttackEvent fires first in
     * hurt(), so cancelling there fully suppresses both damage and sound.
     */
    @SubscribeEvent
    public static void onIncomingAttack(LivingAttackEvent event) {
        if (event.getSource().is(DamageTypes.OUTSIDE_BORDER)
                && RickTechnologyApi.hasYellowBorderPass(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypes.OUTSIDE_BORDER)
                && RickTechnologyApi.hasYellowBorderPass(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private PortalGameEvents() {
    }
}
