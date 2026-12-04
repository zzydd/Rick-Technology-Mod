package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.util.EntityPortalData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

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
            EntityPortalData.setYellowBorderPassDimension(player, player.level().dimension().location());
        }
    }

    @SubscribeEvent
    public static void afterLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel serverLevel)) return;

        // Forge has no post-entity tick event. Snapshot the eligible entities at
        // level tick end because a portal traversal can change the entity index.
        boolean hasPortals = PortalPairService.hasLoadedPortals(serverLevel);
        List<Entity> entities = new ArrayList<>();
        for (Entity entity : serverLevel.getAllEntities()) {
            if (entity instanceof PortalEntity || entity.isSpectator() || entity.isRemoved()) continue;
            if (!hasPortals && !EntityPortalData.hasExitLock(entity) && !EntityPortalData.hasYellowBorderPass(entity)) continue;
            if (entity.isAlwaysTicking() || serverLevel.isPositionEntityTicking(entity.blockPosition())) {
                entities.add(entity);
            }
        }
        for (Entity entity : entities) {
            if (!entity.isRemoved() && entity.level() == serverLevel) tickPortalInteraction(entity, serverLevel);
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

        if (!PortalPairService.hasLoadedPortals(serverLevel)) {
            if (lockedExit == null) EntityPortalData.removeExitLock(entity);
            return;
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
