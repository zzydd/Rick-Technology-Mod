package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.registry.ModSoundEvents;
import cn.zzydd.mcmod.rick_technology.util.EntityPortalData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PortalTeleportService {
    /*
     * EntitySectionStorage packs section X/Z into a finite-width long key and
     * expands every collision query by two blocks. A query touching the edge
     * of that range can wrap the sorted-set bounds and crash before it returns
     * any entities. Block collision lookup does not use that entity index.
     */
    private static final double MIN_SAFE_ENTITY_SECTION_QUERY = -33_554_429.0;
    private static final double MAX_SAFE_ENTITY_SECTION_QUERY = 33_554_429.0;
    private static final String CYCLE_PAIR_TAG = "rick_technology:terminal_velocity_pair";
    private static final String CYCLE_START_TAG = "rick_technology:terminal_velocity_start";
    private static final String CYCLE_STEPS_TAG = "rick_technology:terminal_velocity_steps";
    private static final double EXIT_CLEARANCE = 0.28;
    private static final double EXIT_SEARCH_STEP = 0.25;

    public static TraversalResult tryTeleport(Entity entity, PortalEntity source) {
        if (entity.isPassenger() || !source.transmissionEnabled()) return TraversalResult.BLOCKED;
        PortalEntity target = PortalPairService.partner(source);
        if (target == null || !target.transmissionEnabled() || target.phase() != PortalEntity.PHASE_STABLE) {
            return TraversalResult.BLOCKED;
        }
        if (!(target.level() instanceof ServerLevel targetLevel)) return TraversalResult.BLOCKED;

        Vec3 oldCenter = entity.getBoundingBox().getCenter();
        double entrySide = source.signedPlaneDistance(new Vec3(
                entity.xo, entity.yo + entity.getBbHeight() * 0.5, entity.zo));
        if (Math.abs(entrySide) < 1.0E-4) entrySide = source.signedPlaneDistance(oldCenter);
        double sideSign = entrySide >= 0.0 ? 1.0 : -1.0;
        Basis sourceBasis = Basis.entering(source.normal(), sideSign);
        Basis preferredTargetBasis = Basis.exiting(target.normal(), sideSign);
        Vec3 relative = oldCenter.subtract(source.position());
        double localU = relative.dot(sourceBasis.u());
        double localV = relative.dot(sourceBasis.v());

        ExitSolution exit = findSafeExit(entity, targetLevel, target, preferredTargetBasis, localU, localV);
        if (exit == null) return TraversalResult.BLOCKED;

        Vec3 transformedVelocity = transform(entity.getDeltaMovement(), sourceBasis, exit.basis());
        Vec3 transformedLook = transform(entity.getLookAngle(), sourceBasis, exit.basis()).normalize();
        float yaw = (float)(Mth.atan2(-transformedLook.x, transformedLook.z) * Mth.RAD_TO_DEG);
        float pitch = (float)(Math.asin(Mth.clamp(-transformedLook.y, -1.0, 1.0)) * Mth.RAD_TO_DEG);
        Vec3 destination = centerToPosition(entity, exit.center());

        ServerLevel sourceLevel = (ServerLevel) source.level();
        playTeleportSound(sourceLevel, source.position());

        boolean extremeDestination = Math.abs(destination.x) >= Level.MAX_LEVEL_SIZE
                || Math.abs(destination.z) >= Level.MAX_LEVEL_SIZE;
        if (extremeDestination) {
            RickPortalTechnology.LOGGER.info(
                    "[BTC_COORD] Yellow traversal requested: entity={} source={} target={} destination=({}, {}, {})",
                    entity.getUUID(), source.position(), target.position(),
                    destination.x, destination.y, destination.z);
        }

        boolean grantsYellowPass = target.style() == PortalStyle.YELLOW
                && ServerConfig.evilMortyBypassesWorldBorder();
        ResourceLocation previousPass = EntityPortalData.hasYellowBorderPass(entity)
                ? EntityPortalData.yellowBorderPassDimension(entity)
                : null;
        // Install destination authorization before applying the transition so
        // no same-tick movement/collision path can observe an unauthorized
        // yellow arrival and push it back once.
        if (grantsYellowPass) {
            EntityPortalData.setYellowBorderPassDimension(entity, targetLevel.dimension().location());
        }

        // Same-dimension travel for non-player entities must NOT go through
        // Entity#changeDimension: that path rebuilds the entity and joins the
        // fresh instance into the target level, but the old instance (same UUID)
        // is still registered there, so PersistentEntitySectionManager rejects
        // the new one ("UUID of added entity already exists") and the entity
        // vanishes after the old instance is removed. Vanilla portals never
        // teleport within one level, so vanilla never hits this; our portals do.
        // Move the existing entity in place instead; cross-dimension travel keeps
        // changeDimension (target level has no duplicate UUID).
        if (!(entity instanceof ServerPlayer) && sourceLevel == targetLevel) {
            entity.moveTo(destination.x, destination.y, destination.z, yaw, pitch);
            entity.setDeltaMovement(transformedVelocity);
            entity.fallDistance = 0.0F;
            entity.setPortalCooldown(20);
            // The 1.20.1 portal-interaction scan builds the swept AABB from the
            // previous-tick position (xo/yo/zo). Without syncing them after an
            // in-place move, the next scan sees a bounding box spanning from the
            // old to the extreme new position and the chunk index explodes.
            entity.xo = entity.getX();
            entity.yo = entity.getY();
            entity.zo = entity.getZ();
            EntityPortalData.setExitLock(entity, target.getUUID());
            if (grantsYellowPass && !targetLevel.getWorldBorder().isWithinBounds(entity.getBoundingBox())) {
                EntityPortalData.setYellowBorderPassDimension(entity, targetLevel.dimension().location());
            }
            playTeleportSound(targetLevel, exit.center());
            return TraversalResult.TELEPORTED;
        }

        net.minecraftforge.common.util.ITeleporter teleporter = new net.minecraftforge.common.util.ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity teleported, ServerLevel destLevel,
                                            java.util.function.Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(destination, transformedVelocity, yaw, pitch);
            }

            @Override
            public boolean playTeleportSound(ServerPlayer teleported, ServerLevel sourceLevel,
                                             ServerLevel destLevel) {
                // Keep the vanilla teleport sound out of portal travel; only the
                // project's own portal_travel sound plays at both endpoints below.
                return false;
            }

            @Override
            public Entity placeEntity(Entity teleported, ServerLevel currentLevel, ServerLevel destLevel,
                                      float teleportYaw,
                                      java.util.function.Function<Boolean, Entity> defaultEntity) {
                Entity placed = defaultEntity.apply(false);
                placed.setDeltaMovement(transformedVelocity);
                placed.setYRot(yaw);
                placed.setXRot(pitch);
                placed.setYHeadRot(yaw);
                placed.fallDistance = 0.0F;
                placed.setPortalCooldown(20);
                EntityPortalData.setExitLock(placed, target.getUUID());
                if (grantsYellowPass && !destLevel.getWorldBorder().isWithinBounds(placed.getBoundingBox())) {
                    EntityPortalData.setYellowBorderPassDimension(placed, destLevel.dimension().location());
                }
                return placed;
            }
        };
        Entity moved = target.style() == PortalStyle.YELLOW
                ? RickTechnologyApi.withExtremeCoordinateTransition(entity,
                () -> entity.changeDimension(targetLevel, teleporter))
                : entity.changeDimension(targetLevel, teleporter);
        if (moved == null) {
            if (previousPass == null) EntityPortalData.removeYellowBorderPass(entity);
            else EntityPortalData.setYellowBorderPassDimension(entity, previousPass);
            return TraversalResult.BLOCKED;
        }
        // Sync the previous-tick position like the in-place branch above: the
        // 1.20.1 portal-interaction scan builds its swept AABB from xo/yo/zo,
        // and a stale pre-teleport value would make the next scan span from the
        // old to the extreme new position, exploding the chunk index.
        moved.xo = moved.getX();
        moved.yo = moved.getY();
        moved.zo = moved.getZ();
        if (extremeDestination) {
            RickPortalTechnology.LOGGER.info(
                    "[BTC_COORD] Yellow traversal applied: entity={} actual=({}, {}, {}) dimension={} extremeAuthorized={}",
                    moved.getUUID(), moved.getX(), moved.getY(), moved.getZ(),
                    moved.level().dimension().location(), RickTechnologyApi.mayUseExtremeCoordinates(moved));
        }
        if (grantsYellowPass && !targetLevel.getWorldBorder().isWithinBounds(moved.getBoundingBox())) {
            EntityPortalData.setYellowBorderPassDimension(moved, targetLevel.dimension().location());
            if (extremeDestination) {
                RickPortalTechnology.LOGGER.info(
                        "[BTC_COORD] Yellow border pass granted: entity={} actual=({}, {}, {}) dimension={}",
                        moved.getUUID(), moved.getX(), moved.getY(), moved.getZ(),
                        targetLevel.dimension().location());
            }
            if (moved instanceof ServerPlayer player) {
                ModAdvancements.grant(player, ModAdvancements.BREAK_FINITE_CURVE);
            }
        } else if (grantsYellowPass) {
            EntityPortalData.removeYellowBorderPass(moved);
        }
        if (moved instanceof ServerPlayer player) {
            recordTerminalVelocityStep(player, source, target, player.server.overworld().getGameTime());
        }
        playTeleportSound(targetLevel, exit.center());
        return TraversalResult.TELEPORTED;
    }

    private static void recordTerminalVelocityStep(ServerPlayer player, PortalEntity source,
                                                   PortalEntity target, long gameTime) {
        // The Portal-inspired challenge requires a pair of floor/ceiling portals.
        // A horizontal portal has a vertical normal (UP or DOWN).
        if (source.normal().getAxis() != Direction.Axis.Y
                || target.normal().getAxis() != Direction.Axis.Y) {
            return;
        }
        var data = player.getPersistentData();
        boolean samePair = data.hasUUID(CYCLE_PAIR_TAG) && data.getUUID(CYCLE_PAIR_TAG).equals(source.pairId());
        boolean withinWindow = samePair && gameTime - data.getLong(CYCLE_START_TAG) <= 600L;

        int steps;
        if (!withinWindow) {
            data.putUUID(CYCLE_PAIR_TAG, source.pairId());
            data.putLong(CYCLE_START_TAG, gameTime);
            steps = 1;
        } else {
            // This method is reached only after a server-authoritative successful traversal.
            // Counting those traversals directly avoids endpoint UUID/exit-lock timing from
            // suppressing otherwise valid A->B->A cycles.
            steps = data.getInt(CYCLE_STEPS_TAG) + 1;
        }
        data.putInt(CYCLE_STEPS_TAG, steps);

        if (steps >= 10) {
            ModAdvancements.grant(player, ModAdvancements.TERMINAL_VELOCITY);
            data.remove(CYCLE_PAIR_TAG);
            data.remove(CYCLE_START_TAG);
            data.remove(CYCLE_STEPS_TAG);
        }
    }

    public enum TraversalResult {
        TELEPORTED,
        BLOCKED
    }

    private static ExitSolution findSafeExit(Entity entity, ServerLevel level, PortalEntity target,
                                             Basis preferredBasis, double preferredU, double preferredV) {
        double maxOffset = Math.max(0.0, PortalEntity.PASSAGE_RADIUS - entity.getBbWidth() * 0.5 - 0.1);
        double clampedU = Mth.clamp(preferredU, -maxOffset, maxOffset);
        double clampedV = Mth.clamp(preferredV, -maxOffset, maxOffset);
        Vec3 preferredTangent = preferredBasis.u().scale(clampedU)
                .add(preferredBasis.v().scale(clampedV));

        ExitSolution preferredSide = findSafeExitOnSide(
                entity, level, target, preferredBasis,
                preferredTangent.dot(preferredBasis.u()), preferredTangent.dot(preferredBasis.v()), maxOffset);
        if (preferredSide != null) return preferredSide;

        Basis oppositeBasis = Basis.create(preferredBasis.forward().scale(-1.0));
        return findSafeExitOnSide(
                entity, level, target, oppositeBasis,
                preferredTangent.dot(oppositeBasis.u()), preferredTangent.dot(oppositeBasis.v()), maxOffset);
    }

    private static ExitSolution findSafeExitOnSide(Entity entity, ServerLevel level, PortalEntity target,
                                                    Basis basis, double preferredU, double preferredV,
                                                    double maxOffset) {
        double forwardExtent = projectedHalfExtent(entity.getBoundingBox(), target.normal().getAxis());

        for (LocalExit candidateOffset : exitCandidates(preferredU, preferredV, maxOffset)) {
            double u = candidateOffset.u();
            double v = candidateOffset.v();
            Vec3 center = target.position()
                    .add(basis.u().scale(u))
                    .add(basis.v().scale(v))
                    .add(basis.forward().scale(forwardExtent + EXIT_CLEARANCE));
            Vec3 destination = centerToPosition(entity, center);
            AABB candidate = entity.getBoundingBox().move(destination.subtract(entity.position()));
            BlockPos candidateCenter = BlockPos.containing(candidate.getCenter());
            boolean bypassesEngineLimits = target.style() == PortalStyle.YELLOW
                    && RickTechnologyApi.extremeCoordinatesEnabled();
            boolean withinEngineLimits = (bypassesEngineLimits || Level.isInSpawnableBounds(candidateCenter))
                    && candidate.minY >= level.getMinBuildHeight() - 64;
            boolean withinConfiguredBorder = (target.style() == PortalStyle.YELLOW
                    && ServerConfig.evilMortyBypassesWorldBorder())
                    || level.getWorldBorder().isWithinBounds(candidate);
            boolean collisionFree = bypassesEngineLimits && !supportsEntityCollisionQuery(candidate)
                    ? noBlockCollision(level, entity, candidate)
                    : level.noCollision(entity, candidate);
            if (withinEngineLimits && withinConfiguredBorder && collisionFree) {
                return new ExitSolution(center, basis);
            }
        }
        return null;
    }

    private static boolean supportsEntityCollisionQuery(AABB box) {
        return box.minX >= MIN_SAFE_ENTITY_SECTION_QUERY
                && box.maxX <= MAX_SAFE_ENTITY_SECTION_QUERY
                && box.minZ >= MIN_SAFE_ENTITY_SECTION_QUERY
                && box.maxZ <= MAX_SAFE_ENTITY_SECTION_QUERY;
    }

    /**
     * 1.20.1 has no {@code Level.noBlockCollision}; the block-only shape list
     * returned by {@code CollisionGetter.getBlockCollisions} is an Iterable, so
     * scan it manually. Used only when the entity-section index would be unsafe
     * to query at extreme coordinates.
     */
    private static boolean noBlockCollision(ServerLevel level, Entity entity, AABB box) {
        for (VoxelShape shape : level.getBlockCollisions(entity, box)) {
            if (!shape.isEmpty()) return false;
        }
        return true;
    }

    private static List<LocalExit> exitCandidates(double preferredU, double preferredV, double maxOffset) {
        List<LocalExit> candidates = new ArrayList<>();
        candidates.add(new LocalExit(preferredU, preferredV, 0.0));
        int steps = (int)Math.ceil(maxOffset / EXIT_SEARCH_STEP);
        for (int uStep = -steps; uStep <= steps; uStep++) {
            double u = Mth.clamp(uStep * EXIT_SEARCH_STEP, -maxOffset, maxOffset);
            for (int vStep = -steps; vStep <= steps; vStep++) {
                double v = Mth.clamp(vStep * EXIT_SEARCH_STEP, -maxOffset, maxOffset);
                if (u * u + v * v > maxOffset * maxOffset + 1.0E-6) continue;
                double distance = Mth.square(u - preferredU) + Mth.square(v - preferredV);
                candidates.add(new LocalExit(u, v, distance));
            }
        }
        candidates.sort(Comparator.comparingDouble(LocalExit::distance));
        return candidates;
    }

    private static Vec3 centerToPosition(Entity entity, Vec3 center) {
        AABB box = entity.getBoundingBox();
        return new Vec3(center.x, center.y - box.getYsize() * 0.5, center.z);
    }

    private static double projectedHalfExtent(AABB box, Direction.Axis axis) {
        return switch (axis) {
            case X -> box.getXsize() * 0.5;
            case Y -> box.getYsize() * 0.5;
            case Z -> box.getZsize() * 0.5;
        };
    }

    private static Vec3 transform(Vec3 vector, Basis source, Basis target) {
        return target.u().scale(vector.dot(source.u()))
                .add(target.v().scale(vector.dot(source.v())))
                .add(target.forward().scale(vector.dot(source.forward())));
    }

    private static void playTeleportSound(ServerLevel level, Vec3 pos) {
        level.playSound(null, pos.x, pos.y, pos.z, ModSoundEvents.PORTAL_TRAVEL.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private record Basis(Vec3 u, Vec3 v, Vec3 forward) {
        private static Basis entering(Direction normal, double sideSign) {
            return create(Vec3.atLowerCornerOf(normal.getNormal()).scale(-sideSign));
        }

        private static Basis exiting(Direction normal, double sideSign) {
            return create(Vec3.atLowerCornerOf(normal.getNormal()).scale(sideSign));
        }

        private static Basis create(Vec3 forward) {
            Vec3 u = Math.abs(forward.y) > 0.5 ? new Vec3(1.0, 0.0, 0.0)
                    : new Vec3(forward.z, 0.0, -forward.x).normalize();
            Vec3 v = forward.cross(u).normalize();
            return new Basis(u, v, forward);
        }
    }

    private record ExitSolution(Vec3 center, Basis basis) {
    }

    private record LocalExit(double u, double v, double distance) {
    }

    private PortalTeleportService() {
    }
}
