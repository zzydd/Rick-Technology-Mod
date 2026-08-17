package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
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
import java.util.Set;

@Mod.EventBusSubscriber(modid = RickPortalTechnology.MOD_ID)
public final class PortalGameEvents {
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
            int chunkMinX = ChunkPos.getX(chunkKey) * 16;
            int chunkMinZ = ChunkPos.getZ(chunkKey) * 16;
            // One extra block on every side covers sweeps crossing chunk borders.
            AABB area = new AABB(chunkMinX - 1, serverLevel.getMinBuildHeight(), chunkMinZ - 1,
                    chunkMinX + 17, serverLevel.getMaxBuildHeight(), chunkMinZ + 17);
            for (Entity entity : serverLevel.getEntitiesOfClass(Entity.class, area,
                    e -> !(e instanceof PortalEntity) && !e.isSpectator() && !e.isRemoved())) {
                if (processed.add(entity)) tickPortalInteraction(entity, serverLevel);
            }
        }
    }

    private static void tickPortalInteraction(Entity entity, ServerLevel serverLevel) {
        if (EntityPortalData.hasYellowBorderPass(entity)
                && !validYellowBorderPass(entity)) {
            EntityPortalData.removeYellowBorderPass(entity);
        }

        PortalEntity lockedExit = null;
        if (EntityPortalData.hasExitLock(entity)) {
            Entity locked = serverLevel.getEntity(EntityPortalData.exitLock(entity));
            if (locked instanceof PortalEntity portal && !portal.isRemoved()) lockedExit = portal;
        }

        var sweptBounds = entity.getBoundingBox().expandTowards(
                new Vec3(entity.xo, entity.yo, entity.zo)
                        .subtract(entity.position())).inflate(0.25);
        for (PortalEntity portal : PortalPairService.nearbyPortals(serverLevel, sweptBounds)) {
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
                && validYellowBorderPass(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypes.OUTSIDE_BORDER)
                && validYellowBorderPass(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static boolean validYellowBorderPass(Entity entity) {
        if (!ServerConfig.evilMortyBypassesWorldBorder()
                || entity.level().getWorldBorder().isWithinBounds(entity.getBoundingBox())) {
            return false;
        }
        return EntityPortalData.hasYellowBorderPass(entity)
                && EntityPortalData.yellowBorderPassDimension(entity)
                .equals(entity.level().dimension().location());
    }

    private PortalGameEvents() {
    }
}
