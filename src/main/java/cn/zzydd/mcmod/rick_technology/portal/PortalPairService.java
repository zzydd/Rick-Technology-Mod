package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.world.SubAetherInterference;
import cn.zzydd.mcmod.rick_technology.registry.ModEntities;
import cn.zzydd.mcmod.rick_technology.registry.ModSoundEvents;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

public final class PortalPairService {
    private static final long CHUNK_PREPARATION_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(60L);
    private static final Map<MinecraftServer, RuntimeState> STATES = new IdentityHashMap<>();

    public static OpenResult open(ServerPlayer player, ItemStack gunStack, PortalGunItem gun,
                                  PortalGunData.Target target, InteractionHand hand,
                                  Consumer<Boolean> asynchronousResult) {
        MinecraftServer server = player.server;
        RuntimeState runtime = state(server);
        if (!runtime.active) return OpenResult.FAILED;
        ServerLevel sourceLevel = (ServerLevel) player.level();
        ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, target.dimension());
        if (gun.tier() == PortalGunTier.RICK
                && RickTechnologyApi.isExternalDimension(sourceLevel.dimension().location())) {
            return OpenResult.FAILED;
        }
        // External-save dimensions are a BTC-only Evil Morty capability. Repeat
        // this check at the authoritative firing boundary even if an old item,
        // history entry or crafted packet already contains a synthetic target.
        if (gun.tier() != PortalGunTier.EVIL_MORTY
                && RickTechnologyApi.isExternalDimension(target.dimension())) {
            return OpenResult.FAILED;
        }
        if (!ServerConfig.allowsPortalDimensions(gun.tier(), sourceLevel.dimension(), targetKey)) {
            return OpenResult.FAILED;
        }

        PortalPlacementService.Placement sourcePlacement = PortalPlacementService.source(
                player, PortalGunData.sourcePortalDistance(gunStack));
        PortalPlacementService.Placement targetPlacement = PortalPlacementService.terminal(player, target);
        PortalStyle style = PortalStyle.fromTier(gun.tier());
        if (!canFireFrom(player, style)
                || !withinWorld(sourceLevel, sourcePlacement, style)) {
            return OpenResult.FAILED;
        }

        double portalFootprintRadius = PortalEntity.OUTER_RADIUS + 0.75;
        if (!RickTechnologyApi.isExtremePortalFootprintSafe(
                sourcePlacement.center().x, sourcePlacement.center().z, portalFootprintRadius)
                || !RickTechnologyApi.isExtremePortalFootprintSafe(
                targetPlacement.center().x, targetPlacement.center().z,
                portalFootprintRadius)) {
            return OpenResult.FAILED;
        }

        ServerLevel targetLevel = server.getLevel(targetKey);
        if (targetLevel == null) {
            // The target dimension is not loaded yet (for example an external save
            // that still has to be mounted). Let the extension prepare it in the
            // background while the entrance portal plays its opening animation.
            CompletableFuture<Boolean> dimensionPreparation =
                    RickTechnologyApi.prepareExternalDimension(server, target.dimension());
            if (dimensionPreparation == null) return OpenResult.FAILED;
            return preparePending(player, gunStack, gun, target, hand, asynchronousResult,
                    sourceLevel, targetKey, sourcePlacement, targetPlacement, style,
                    dimensionPreparation, null);
        }
        if (!withinWorld(targetLevel, targetPlacement, style)) {
            return OpenResult.FAILED;
        }

        Set<ChunkPos> targetChunks = requiredChunks(targetPlacement);
        List<ChunkPos> missingTargetChunks = targetChunks.stream()
                .filter(chunk -> targetLevel.getChunkSource().getChunkNow(chunk.x, chunk.z) == null)
                .toList();
        if (!missingTargetChunks.isEmpty()) {
            ChunkPreparation chunkPreparation = new ChunkPreparation(
                    server, targetLevel, missingTargetChunks);
            return preparePending(player, gunStack, gun, target, hand, asynchronousResult,
                    sourceLevel, targetKey, sourcePlacement, targetPlacement, style,
                    chunkPreparation.future(), chunkPreparation);
        }

        return createPair(player, gunStack, gun, target, sourcePlacement, targetPlacement,
                sourceLevel, targetLevel, style) ? OpenResult.OPENED : OpenResult.FAILED;
    }

    /**
     * Entrance-first preparation shared by both async paths: the entrance portal is
     * created immediately with its opening animation while a background preparation
     * (remote chunk generation or external-save mounting) completes. The terminal
     * portal is created, resources are deducted and transmission is enabled only
     * after the preparation succeeded and the request is still valid.
     */
    private static OpenResult preparePending(ServerPlayer player, ItemStack gunStack, PortalGunItem gun,
                                             PortalGunData.Target target, InteractionHand hand,
                                             Consumer<Boolean> asynchronousResult,
                                             ServerLevel sourceLevel, ResourceKey<Level> targetKey,
                                             PortalPlacementService.Placement sourcePlacement,
                                             PortalPlacementService.Placement targetPlacement,
                                             PortalStyle style, CompletableFuture<?> preparation,
                                             @Nullable ChunkPreparation chunkPreparation) {
        MinecraftServer server = player.server;
        RuntimeState runtime = state(server);
        if (!runtime.pendingOpenByOwner.add(player.getUUID())) {
            if (chunkPreparation != null) chunkPreparation.cancel();
            return OpenResult.PREPARING;
        }
        Vec3 source = sourcePlacement.center();
        if (SubAetherInterference.strengthAt(sourceLevel, source.x, source.y, source.z)
                .blocks(gun.tier().bypassesInterference())) {
            runtime.pendingOpenByOwner.remove(player.getUUID());
            if (chunkPreparation != null) chunkPreparation.cancel();
            return OpenResult.FAILED;
        }
        PendingPair pendingPair = createPendingPair(player, target, sourcePlacement, targetPlacement,
                sourceLevel, style);
        if (pendingPair == null) {
            runtime.pendingOpenByOwner.remove(player.getUUID());
            if (chunkPreparation != null) chunkPreparation.cancel();
            return OpenResult.FAILED;
        }
        if (chunkPreparation != null) {
            runtime.chunkPreparationByPair.put(pendingPair.pairId(),
                    new PendingChunkPreparation(player.getUUID(), chunkPreparation));
        }
        player.getCooldowns().addCooldown(gunStack.getItem(), 10);
        preparation.whenComplete((ignored, error) -> server.execute(() -> {
            try {
                if (!isCurrent(server, runtime)) return;
                runtime.pendingOpenByOwner.remove(player.getUUID());
                boolean validPlayer = server.getPlayerList().getPlayer(player.getUUID()) == player;
                // The accepted request belongs to this exact stack, not to the hand slot.
                // Switching hotbar slots while remote chunks generate must not invalidate
                // an already visible, half-open portal. Dropping or replacing the stack
                // still cancels the transaction.
                boolean validStack = validPlayer && ownsExactStack(player, gunStack)
                        && gunStack.getItem() == gun;
                boolean unchangedRequest = validStack && player.level() == sourceLevel
                        && target.equals(PortalGunData.target(
                        gunStack, player.level().dimension().location()));
                boolean enoughResources = validStack
                        && PortalGunData.energy(gunStack) >= gun.tier().defaultOpenEnergyCost()
                        && PortalGunData.fluid(gunStack) > 0;
                ServerLevel resolvedTarget = server.getLevel(targetKey);
                boolean opened = error == null && unchangedRequest && enoughResources
                        && resolvedTarget != null
                        && withinWorld(resolvedTarget, targetPlacement, style)
                        && !isInterfered(sourceLevel, sourcePlacement, resolvedTarget, targetPlacement,
                        gun.tier().bypassesInterference())
                        && completePendingPair(player, gunStack, gun, pendingPair, resolvedTarget, style);
                if (!opened) cancelPendingPair(pendingPair);
                if (validPlayer) {
                    asynchronousResult.accept(opened);
                }
            } finally {
                if (chunkPreparation != null) {
                    finishChunkPreparation(runtime, pendingPair.pairId(), chunkPreparation);
                }
            }
        }));
        return OpenResult.PREPARING;
    }

    /**
     * Removes the preparation from the active session and releases every temporary
     * target ticket. The operation is intentionally idempotent because normal
     * completion, close, timeout and shutdown can converge during the same tick.
     */
    private static void finishChunkPreparation(RuntimeState runtime, UUID pairId,
                                               ChunkPreparation preparation) {
        PendingChunkPreparation current = runtime.chunkPreparationByPair.get(pairId);
        if (current != null && current.preparation() == preparation) {
            runtime.chunkPreparationByPair.remove(pairId);
        }
        preparation.releaseTickets();
    }

    private static void cancelChunkPreparation(RuntimeState runtime, UUID pairId) {
        PendingChunkPreparation pending = runtime.chunkPreparationByPair.remove(pairId);
        if (pending == null) return;
        runtime.pendingOpenByOwner.remove(pending.ownerId());
        pending.preparation().cancel();
    }

    private static boolean ownsExactStack(ServerPlayer player, ItemStack expected) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot) == expected) return true;
        }
        return false;
    }

    @Nullable
    private static PendingPair createPendingPair(
            ServerPlayer player, PortalGunData.Target target,
            PortalPlacementService.Placement sourcePlacement,
            PortalPlacementService.Placement targetPlacement,
            ServerLevel sourceLevel, PortalStyle style) {
        PortalEntity sourcePortal = new PortalEntity(ModEntities.PORTAL.get(), sourceLevel);
        UUID pairId = UUID.randomUUID();
        RuntimeState runtime = state(player.server);
        UUID previousPairId = runtime.activePairByOwner.get(player.getUUID());
        // The partner UUID is generated later, when the terminal portal is created
        // after the background preparation finished. Configure a placeholder now;
        // completePendingPair links both sides before the pair becomes active.
        sourcePortal.configure(player.getUUID(), pairId, UUID.randomUUID(), target.dimension(),
                style, sourcePlacement.normal(), sourcePlacement.center());
        sourcePortal.setAwaitingPartner(true);

        if (!sourcePortal.acquireChunkTickets()) return null;
        if (!sourceLevel.addFreshEntity(sourcePortal)) {
            sourcePortal.releaseTicket();
            return null;
        }
        // The previous pair is closed only after the background preparation
        // succeeded and the new pair is fully usable. Closing it here would leave
        // the player with no portals if the preparation later failed.
        runtime.activePairByOwner.put(player.getUUID(), pairId);
        playOpeningSound(sourceLevel, sourcePortal.blockPosition());
        return new PendingPair(sourcePortal, pairId, player.getUUID(), previousPairId,
                targetPlacement, style,
                historyEntry(pairId, sourceLevel.dimension().location(), sourcePlacement, target, style));
    }

    private static boolean completePendingPair(
            ServerPlayer player, ItemStack gunStack, PortalGunItem gun,
            PendingPair pendingPair, ServerLevel targetLevel, PortalStyle style) {
        PortalEntity sourcePortal = pendingPair.sourcePortal();
        RuntimeState runtime = state(player.server);
        if (sourcePortal.isRemoved() || sourcePortal.phase() == PortalEntity.PHASE_CLOSING
                || !pendingPair.pairId().equals(runtime.activePairByOwner.get(pendingPair.ownerId()))) {
            return false;
        }
        PortalEntity targetPortal = new PortalEntity(ModEntities.PORTAL.get(), targetLevel);
        targetPortal.configure(player.getUUID(), pendingPair.pairId(), sourcePortal.getUUID(),
                sourcePortal.level().dimension().location(), style,
                pendingPair.targetPlacement().normal(), pendingPair.targetPlacement().center());
        sourcePortal.setPartner(targetPortal.getUUID(), targetLevel.dimension().location());
        if (!targetPortal.acquireChunkTickets()) return false;
        if (!targetLevel.addFreshEntity(targetPortal)) {
            targetPortal.releaseTicket();
            return false;
        }

        sourcePortal.setAwaitingPartner(false);
        runtime.activePairByOwner.put(pendingPair.ownerId(), pendingPair.pairId());
        // Both new endpoints now exist and are fully usable; only now release the
        // player's previous pair (with its closing animation).
        if (pendingPair.previousPairId() != null && !pendingPair.previousPairId().equals(pendingPair.pairId())) {
            beginClosing(player.server, pendingPair.previousPairId(), player);
        }
        consumeOpenResourcesAndGrantAdvancement(player, gunStack, gun, style);
        PortalHistoryStore.record(player, pendingPair.historyEntry());
        playOpeningSound(targetLevel, targetPortal.blockPosition());
        return true;
    }

    private static void cancelPendingPair(PendingPair pendingPair) {
        PortalEntity sourcePortal = pendingPair.sourcePortal();
        RuntimeState runtime = state(sourcePortal.level().getServer());
        // A pending pair temporarily owns the active slot so the close key can
        // cancel it. If preparation fails, restore the previous still-live pair;
        // otherwise that older pair remains visible but can no longer be closed
        // or replaced through the owner's active-pair mapping.
        runtime.activePairByOwner.compute(pendingPair.ownerId(), (owner, current) -> {
            if (current != null && !current.equals(pendingPair.pairId())) return current;
            return isLivePair(runtime, pendingPair.previousPairId())
                    ? pendingPair.previousPairId() : null;
        });
        sourcePortal.setAwaitingPartner(false);
        if (!sourcePortal.isRemoved() && sourcePortal.phase() != PortalEntity.PHASE_CLOSING) {
            beginClosing(sourcePortal, null);
        }
    }

    private static boolean isLivePair(RuntimeState runtime, @Nullable UUID pairId) {
        if (pairId == null) return false;
        Set<Endpoint> endpoints = runtime.endpointsByPair.get(pairId);
        if (endpoints == null || endpoints.isEmpty()) return false;
        for (Endpoint endpoint : endpoints) {
            PortalEntity portal = endpoint.portal();
            if (portal != null && !portal.isRemoved()
                    && portal.phase() != PortalEntity.PHASE_CLOSING) return true;
        }
        return false;
    }

    private static boolean createPair(ServerPlayer player, ItemStack gunStack, PortalGunItem gun,
                                      PortalGunData.Target target,
                                      PortalPlacementService.Placement sourcePlacement,
                                      PortalPlacementService.Placement targetPlacement,
                                      ServerLevel sourceLevel, ServerLevel targetLevel, PortalStyle style) {
        if (!canFireFrom(player, style)
                || !ServerConfig.allowsPortalDimensions(gun.tier(), sourceLevel.dimension(), targetLevel.dimension())
                || !withinWorld(sourceLevel, sourcePlacement, style)
                || !withinWorld(targetLevel, targetPlacement, style)) {
            return false;
        }

        PortalEntity sourcePortal = new PortalEntity(ModEntities.PORTAL.get(), sourceLevel);
        PortalEntity targetPortal = new PortalEntity(ModEntities.PORTAL.get(), targetLevel);
        UUID pairId = UUID.randomUUID();
        RuntimeState runtime = state(player.server);
        UUID previousPairId = runtime.activePairByOwner.get(player.getUUID());
        sourcePortal.configure(player.getUUID(), pairId, targetPortal.getUUID(), target.dimension(),
                style, sourcePlacement.normal(), sourcePlacement.center());
        targetPortal.configure(player.getUUID(), pairId, sourcePortal.getUUID(), sourceLevel.dimension().location(),
                style, targetPlacement.normal(), targetPlacement.center());

        if (!sourcePortal.acquireChunkTickets() || !targetPortal.acquireChunkTickets()) {
            sourcePortal.releaseTicket();
            targetPortal.releaseTicket();
            return false;
        }

        boolean sourceAdded = sourceLevel.addFreshEntity(sourcePortal);
        boolean targetAdded = sourceAdded && targetLevel.addFreshEntity(targetPortal);
        if (!targetAdded) {
            if (sourceAdded) sourcePortal.discard(); else sourcePortal.releaseTicket();
            targetPortal.releaseTicket();
            return false;
        }

        // onAddedToLevel registers each new endpoint immediately. When the
        // player did not already have a pair, that registration also installs
        // this new pair as the active one. Calling closeOwned here would then
        // close the pair we just created. Preserve the old id before spawning
        // and close only that pair after both new endpoints exist.
        if (previousPairId != null && !previousPairId.equals(pairId)) {
            beginClosing(player.server, previousPairId, player);
        }
        runtime.activePairByOwner.put(player.getUUID(), pairId);

        consumeOpenResourcesAndGrantAdvancement(player, gunStack, gun, style);
        PortalHistoryStore.record(player,
                historyEntry(pairId, sourceLevel.dimension().location(), sourcePlacement, target, style));
        playOpeningSound(sourceLevel, sourcePortal.blockPosition());
        playOpeningSound(targetLevel, targetPortal.blockPosition());
        return true;
    }

    private static void consumeOpenResourcesAndGrantAdvancement(
            ServerPlayer player, ItemStack gunStack, PortalGunItem gun, PortalStyle style) {
        PortalGunData.setEnergy(gunStack,
                PortalGunData.energy(gunStack) - gun.tier().defaultOpenEnergyCost(), gun.tier());
        PortalGunData.setFluid(gunStack, PortalGunData.fluid(gunStack) - 1, gun.tier());
        ModAdvancements.grant(player, switch (style) {
            case BLUE -> ModAdvancements.SPACE_TELEPORTATION;
            case GREEN -> ModAdvancements.INTERDIMENSIONAL_TELEPORTATION;
            case YELLOW -> ModAdvancements.SEASON_5_EPISODE_10;
        });
    }

    private static PortalHistoryEntry historyEntry(
            UUID pairId, ResourceLocation sourceDimension,
            PortalPlacementService.Placement sourcePlacement,
            PortalGunData.Target target, PortalStyle style) {
        BlockPos sourcePos = BlockPos.containing(sourcePlacement.center());
        PortalHistoryEntry.Endpoint source = new PortalHistoryEntry.Endpoint(
                sourcePos.getX(), sourcePos.getY(), sourcePos.getZ(), sourceDimension,
                sourcePlacement.normal().getAxis() == net.minecraft.core.Direction.Axis.Y);
        PortalHistoryEntry.Endpoint destination = new PortalHistoryEntry.Endpoint(
                target.x(), target.y(), target.z(), target.dimension(), target.horizontal());
        return new PortalHistoryEntry(pairId, source, destination, style, System.currentTimeMillis());
    }

    private static boolean withinWorld(ServerLevel level, PortalPlacementService.Placement placement,
                                       PortalStyle style) {
        BlockPos pos = BlockPos.containing(placement.center());
        boolean bypassesEngineLimits = style == PortalStyle.YELLOW
                && RickTechnologyApi.extremeCoordinatesEnabled();
        boolean withinEngineLimits = (bypassesEngineLimits || Level.isInSpawnableBounds(pos))
                && pos.getY() >= level.getMinBuildHeight() - 63;
        boolean bypassesBorder = style == PortalStyle.YELLOW && ServerConfig.evilMortyBypassesWorldBorder();
        boolean withinConfiguredBorder = bypassesBorder || level.getWorldBorder().isWithinBounds(pos);
        return withinEngineLimits && withinConfiguredBorder;
    }

    private static boolean canFireFrom(ServerPlayer player, PortalStyle style) {
        return (style == PortalStyle.YELLOW && ServerConfig.evilMortyBypassesWorldBorder())
                || ((ServerLevel) player.level()).getWorldBorder().isWithinBounds(player.blockPosition());
    }

    private static Set<ChunkPos> requiredChunks(PortalPlacementService.Placement placement) {
        Vec3 center = placement.center();
        double radius = PortalEntity.OUTER_RADIUS + 0.75;
        int minX = ((int)Math.floor(center.x - radius)) >> 4;
        int maxX = ((int)Math.floor(center.x + radius)) >> 4;
        int minZ = ((int)Math.floor(center.z - radius)) >> 4;
        int maxZ = ((int)Math.floor(center.z + radius)) >> 4;
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) chunks.add(new ChunkPos(x, z));
        }
        return chunks;
    }

    private static boolean isInterfered(ServerLevel sourceLevel,
                                        PortalPlacementService.Placement sourcePlacement,
                                        ServerLevel targetLevel,
                                        PortalPlacementService.Placement targetPlacement,
                                        boolean bypassesOrdinaryInterference) {
        Vec3 source = sourcePlacement.center();
        Vec3 target = targetPlacement.center();
        SubAetherInterference.Strength sourceStrength = SubAetherInterference.strengthAt(
                sourceLevel, source.x, source.y, source.z);
        SubAetherInterference.Strength targetStrength = SubAetherInterference.strengthAt(
                targetLevel, target.x, target.y, target.z);
        SubAetherInterference.Strength strongest = sourceStrength.ordinal() >= targetStrength.ordinal()
                ? sourceStrength : targetStrength;
        return strongest.blocks(bypassesOrdinaryInterference);
    }

    private static void playOpeningSound(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, ModSoundEvents.PORTAL_OPEN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    public static void closeInterferedPortals(Level level, Vec3 center, double radius) {
        closeInterferedPortals(level, center, radius, false);
    }

    public static void closeInterferedPortals(Level level, Vec3 center, double radius, boolean blocksAllPortalGuns) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        RuntimeState runtime = STATES.get(serverLevel.getServer());
        if (runtime == null || !runtime.active) return;
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk.get(serverLevel.dimension().location());
        if (dimensionIndex == null || dimensionIndex.isEmpty()) return;

        Set<UUID> candidates = new LinkedHashSet<>();
        for (Set<UUID> ids : dimensionIndex.values()) candidates.addAll(ids);
        double radiusSquared = radius * radius;
        for (UUID id : candidates) {
            Endpoint endpoint = runtime.endpointsByEntity.get(id);
            PortalEntity portal = endpoint == null ? null : endpoint.portal();
            if (portal == null || portal.isRemoved() || portal.level() != serverLevel
                    || (!blocksAllPortalGuns && portal.style() == PortalStyle.YELLOW)
                    || portal.position().distanceToSqr(center) > radiusSquared) continue;
            beginClosing(portal, null);
        }
    }

    public static void registerLoaded(PortalEntity portal) {
        if (!(portal.level() instanceof ServerLevel level)) return;
        RuntimeState runtime = state(level.getServer());
        if (!runtime.active) return;
        if (runtime.endpointsByEntity.containsKey(portal.getUUID())) return;
        ResourceLocation dimension = portal.level().dimension().location();
        Set<Long> chunkKeys = indexedChunks(portal.getBoundingBox());
        Endpoint endpoint = new Endpoint(dimension, portal, portal.ownerId(), chunkKeys);
        runtime.endpointsByEntity.put(portal.getUUID(), endpoint);
        runtime.endpointsByPair.computeIfAbsent(portal.pairId(), ignored -> new LinkedHashSet<>()).add(endpoint);
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk
                .computeIfAbsent(dimension, ignored -> new HashMap<>());
        for (long chunkKey : chunkKeys) {
            dimensionIndex.computeIfAbsent(chunkKey, ignored -> new LinkedHashSet<>()).add(portal.getUUID());
        }
        runtime.activePairByOwner.putIfAbsent(portal.ownerId(), portal.pairId());
        if (SubAetherInterference.blocks(level, portal.getX(), portal.getY(), portal.getZ(),
                portal.style() == PortalStyle.YELLOW)) {
            beginClosing(portal, null);
        }
    }

    /** Returns only portals from the small set of chunk buckets touched by an entity's swept bounds. */
    public static List<PortalEntity> nearbyPortals(ServerLevel level, AABB sweptBounds) {
        RuntimeState runtime = STATES.get(level.getServer());
        if (runtime == null || !runtime.active) return List.of();
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk.get(level.dimension().location());
        if (dimensionIndex == null || dimensionIndex.isEmpty()) return List.of();

        Set<UUID> ids = new LinkedHashSet<>();
        for (long chunkKey : indexedChunks(sweptBounds)) {
            Set<UUID> bucket = dimensionIndex.get(chunkKey);
            if (bucket != null) ids.addAll(bucket);
        }
        if (ids.isEmpty()) return List.of();
        List<PortalEntity> result = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            Endpoint endpoint = runtime.endpointsByEntity.get(id);
            PortalEntity portal = endpoint == null ? null : endpoint.portal();
            if (portal != null && !portal.isRemoved() && portal.level() == level) result.add(portal);
        }
        return result;
    }

    public static boolean hasLoadedPortals(ServerLevel level) {
        RuntimeState runtime = STATES.get(level.getServer());
        if (runtime == null || !runtime.active) return false;
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk.get(level.dimension().location());
        return dimensionIndex != null && !dimensionIndex.isEmpty();
    }

    /** Chunk keys that currently contain at least one portal endpoint in the given level. */
    public static Set<Long> loadedPortalChunkKeys(ServerLevel level) {
        RuntimeState runtime = STATES.get(level.getServer());
        if (runtime == null || !runtime.active) return Set.of();
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk.get(level.dimension().location());
        return dimensionIndex == null ? Set.of() : Set.copyOf(dimensionIndex.keySet());
    }

    /**
     * Min/max Y of the live portal endpoints in the given chunk, or null if the
     * chunk currently holds none. Lets the level-tick interaction scan restrict
     * its entity query to a small vertical band around the doors instead of the
     * whole column height.
     */
    @Nullable
    public static int[] portalYBounds(ServerLevel level, long chunkKey) {
        RuntimeState runtime = STATES.get(level.getServer());
        if (runtime == null || !runtime.active) return null;
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk.get(level.dimension().location());
        if (dimensionIndex == null) return null;
        Set<UUID> ids = dimensionIndex.get(chunkKey);
        if (ids == null || ids.isEmpty()) return null;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (UUID id : ids) {
            Endpoint endpoint = runtime.endpointsByEntity.get(id);
            PortalEntity portal = endpoint == null ? null : endpoint.portal();
            if (portal == null || portal.isRemoved() || portal.level() != level) continue;
            int portalY = net.minecraft.util.Mth.floor(portal.getY());
            minY = Math.min(minY, portalY);
            maxY = Math.max(maxY, portalY);
        }
        return minY == Integer.MAX_VALUE ? null : new int[]{minY, maxY};
    }

    public static boolean isPreparing(ServerPlayer player) {
        RuntimeState runtime = STATES.get(player.server);
        return runtime != null && runtime.active && runtime.pendingOpenByOwner.contains(player.getUUID());
    }

    private static Set<Long> indexedChunks(AABB bounds) {
        int minX = net.minecraft.util.Mth.floor(bounds.minX) >> 4;
        int maxX = net.minecraft.util.Mth.floor(bounds.maxX) >> 4;
        int minZ = net.minecraft.util.Mth.floor(bounds.minZ) >> 4;
        int maxZ = net.minecraft.util.Mth.floor(bounds.maxZ) >> 4;
        Set<Long> result = new LinkedHashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) result.add(ChunkPos.asLong(x, z));
        }
        return result;
    }

    @Nullable
    public static PortalEntity partner(PortalEntity portal) {
        if (!(portal.level() instanceof ServerLevel currentLevel)) return null;
        RuntimeState runtime = STATES.get(currentLevel.getServer());
        Endpoint endpoint = runtime == null ? null : runtime.endpointsByEntity.get(portal.partnerId());
        PortalEntity partner = endpoint == null ? null : endpoint.portal();
        return partner != null && !partner.isRemoved()
                && endpoint.dimension().equals(portal.partnerDimension()) ? partner : null;
    }

    /**
     * Drives the server-side lifecycle of every registered portal once per server
     * tick. On 1.20.1 an endpoint whose extreme chunk is not fully loaded is never
     * entity-ticked, which would freeze the portal in its OPENING phase (invisible
     * and transmission-disabled => wall). Driving lifecycle here instead of the
     * entity tick keeps portals working regardless of the target chunk state.
     * Pending chunk preparations are also ticked here: their tickets start
     * generation, while tick() only observes completed FULL chunks and therefore
     * never waits on the server thread.
     */
    public static void tickPortals(MinecraftServer server) {
        RuntimeState runtime = STATES.get(server);
        if (runtime == null || !runtime.active) return;
        for (PendingChunkPreparation pending : List.copyOf(runtime.chunkPreparationByPair.values())) {
            pending.preparation().tick();
        }
        if (runtime.endpointsByEntity.isEmpty()) return;
        List<PortalEntity> portals = new ArrayList<>(runtime.endpointsByEntity.size());
        for (Endpoint endpoint : runtime.endpointsByEntity.values()) {
            PortalEntity portal = endpoint.portal();
            if (portal != null && !portal.isRemoved()) portals.add(portal);
        }
        for (PortalEntity portal : portals) {
            portal.tickServerLifecycle();
        }
    }

    public static void refreshTransmissionState(PortalEntity portal) {
        PortalEntity partner = partner(portal);
        boolean enabled = partner != null
                && portal.phase() == PortalEntity.PHASE_STABLE
                && partner.phase() == PortalEntity.PHASE_STABLE
                && hasAnyExitSpace(portal)
                && hasAnyExitSpace(partner);
        portal.setTransmissionEnabled(enabled);
        if (partner != null) partner.setTransmissionEnabled(enabled);
    }

    private static boolean hasAnyExitSpace(PortalEntity portal) {
        Vec3 normal = Vec3.atLowerCornerOf(portal.normal().getNormal());
        Vec3 u = Math.abs(normal.y) > 0.5 ? new Vec3(1.0, 0.0, 0.0)
                : new Vec3(normal.z, 0.0, -normal.x).normalize();
        Vec3 v = normal.cross(u).normalize();
        for (int side : new int[]{1, -1}) {
            Vec3 base = portal.position().add(normal.scale(0.65 * side));
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    BlockPos pos = BlockPos.containing(base.add(u.scale(du)).add(v.scale(dv)));
                    if (portal.level().getBlockState(pos).getCollisionShape(portal.level(), pos).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static void unregister(PortalEntity portal) {
        if (!(portal.level() instanceof ServerLevel level)) return;
        RuntimeState runtime = STATES.get(level.getServer());
        if (runtime == null) return;
        Endpoint endpoint = runtime.endpointsByEntity.remove(portal.getUUID());
        if (endpoint == null) return;
        Set<Endpoint> endpoints = runtime.endpointsByPair.get(portal.pairId());
        if (endpoints != null) {
            endpoints.remove(endpoint);
            if (endpoints.isEmpty()) runtime.endpointsByPair.remove(portal.pairId());
        }
        Map<Long, Set<UUID>> dimensionIndex = runtime.portalIdsByChunk.get(endpoint.dimension());
        if (dimensionIndex != null) {
            for (long chunkKey : endpoint.chunkKeys()) {
                Set<UUID> bucket = dimensionIndex.get(chunkKey);
                if (bucket == null) continue;
                bucket.remove(portal.getUUID());
                if (bucket.isEmpty()) dimensionIndex.remove(chunkKey);
            }
            if (dimensionIndex.isEmpty()) runtime.portalIdsByChunk.remove(endpoint.dimension());
        }
        runtime.activePairByOwner.computeIfPresent(portal.ownerId(),
                (owner, pair) -> pair.equals(portal.pairId()) ? null : pair);
    }

    public static void closeOwned(ServerPlayer player, @Nullable LivingEntity closer) {
        RuntimeState runtime = state(player.server);
        UUID pairId = runtime.activePairByOwner.remove(player.getUUID());
        if (pairId != null) beginClosing(player.server, pairId, closer);
    }

    public static void beginClosing(PortalEntity portal, @Nullable LivingEntity closer) {
        if (!(portal.level() instanceof ServerLevel level)) return;
        RuntimeState runtime = state(level.getServer());
        runtime.activePairByOwner.computeIfPresent(portal.ownerId(),
                (owner, pair) -> pair.equals(portal.pairId()) ? null : pair);
        beginClosing(level.getServer(), portal.pairId(), closer);
    }

    private static void beginClosing(MinecraftServer server, UUID pairId, @Nullable LivingEntity closer) {
        RuntimeState runtime = STATES.get(server);
        if (runtime == null || !runtime.active) return;
        cancelChunkPreparation(runtime, pairId);
        Set<Endpoint> endpoints = runtime.endpointsByPair.get(pairId);
        if (endpoints == null || endpoints.isEmpty()) return;
        for (Endpoint endpoint : Set.copyOf(endpoints)) {
            ResourceKey<Level> levelKey = ResourceKey.create(Registries.DIMENSION, endpoint.dimension());
            ServerLevel level = server.getLevel(levelKey);
            PortalEntity portal = endpoint.portal();
            if (level != null && portal.level() == level && !portal.isRemoved()) portal.beginClosing(closer);
        }
    }

    public static void beginServerShutdown(MinecraftServer server) {
        RuntimeState runtime = STATES.get(server);
        if (runtime == null) return;
        runtime.active = false;
        for (PendingChunkPreparation pending : List.copyOf(runtime.chunkPreparationByPair.values())) {
            pending.preparation().cancel();
        }
        runtime.chunkPreparationByPair.clear();
        runtime.activePairByOwner.clear();
        runtime.endpointsByPair.clear();
        runtime.endpointsByEntity.clear();
        runtime.portalIdsByChunk.clear();
        runtime.pendingOpenByOwner.clear();
    }

    public static void finishServerShutdown(MinecraftServer server) {
        STATES.remove(server);
    }

    private static RuntimeState state(MinecraftServer server) {
        return STATES.computeIfAbsent(server, ignored -> new RuntimeState());
    }

    private static boolean isCurrent(MinecraftServer server, RuntimeState runtime) {
        return runtime.active && STATES.get(server) == runtime;
    }

    private static final class RuntimeState {
        private final Map<UUID, UUID> activePairByOwner = new HashMap<>();
        private final Map<UUID, Set<Endpoint>> endpointsByPair = new HashMap<>();
        private final Map<UUID, Endpoint> endpointsByEntity = new HashMap<>();
        private final Map<ResourceLocation, Map<Long, Set<UUID>>> portalIdsByChunk = new HashMap<>();
        private final Set<UUID> pendingOpenByOwner = new LinkedHashSet<>();
        private final Map<UUID, PendingChunkPreparation> chunkPreparationByPair = new HashMap<>();
        private boolean active = true;
    }

    /**
     * A bounded, server-thread-owned request for the target portal's one-to-four
     * chunks. Tickets start generation; tick() only observes already completed FULL
     * chunks through getChunkNow and therefore never waits on the server thread.
     */
    private static final class ChunkPreparation {
        private final MinecraftServer server;
        private final ServerLevel level;
        private final UUID ticketOwner = UUID.randomUUID();
        private final List<ChunkPos> chunks;
        private final long deadlineNanos = System.nanoTime() + CHUNK_PREPARATION_TIMEOUT_NANOS;
        private final CompletableFuture<Void> future = new CompletableFuture<>();
        private boolean ticketsReleased;

        private ChunkPreparation(MinecraftServer server, ServerLevel level, List<ChunkPos> chunks) {
            this.server = server;
            this.level = level;
            this.chunks = List.copyOf(chunks);
            try {
                if (ModChunkTickets.acquirePreparationTickets(level, ticketOwner, this.chunks)) return;
                future.completeExceptionally(new IllegalStateException(
                        "Could not acquire target chunk preparation tickets"));
            } catch (RuntimeException error) {
                future.completeExceptionally(error);
            }
        }

        private CompletableFuture<Void> future() {
            return future;
        }

        private void tick() {
            if (future.isDone()) return;
            if (server.getLevel(level.dimension()) != level) {
                fail(new IllegalStateException("Target level was unloaded during portal preparation"));
                return;
            }
            if (System.nanoTime() >= deadlineNanos) {
                fail(new TimeoutException("Portal target chunk preparation exceeded 60 seconds"));
                return;
            }
            try {
                for (ChunkPos chunk : chunks) {
                    if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null) return;
                }
                future.complete(null);
            } catch (RuntimeException error) {
                fail(error);
            }
        }

        private void cancel() {
            releaseTickets();
            future.completeExceptionally(new CancellationException("Portal chunk preparation cancelled"));
        }

        private void fail(Throwable error) {
            releaseTickets();
            future.completeExceptionally(error);
        }

        private void releaseTickets() {
            if (ticketsReleased) return;
            ticketsReleased = true;
            ModChunkTickets.releasePreparationTickets(level, ticketOwner, chunks);
        }
    }

    /** The portal registry stays authoritative even outside vanilla's packed entity-section range. */
    private record Endpoint(ResourceLocation dimension, PortalEntity portal, UUID ownerId, Set<Long> chunkKeys) {
        private UUID entityId() {
            return portal.getUUID();
        }
    }

    private record PendingPair(
            PortalEntity sourcePortal, UUID pairId, UUID ownerId, UUID previousPairId,
            PortalPlacementService.Placement targetPlacement, PortalStyle style,
            PortalHistoryEntry historyEntry) {
    }

    private record PendingChunkPreparation(UUID ownerId, ChunkPreparation preparation) {
    }

    public enum OpenResult {
        OPENED,
        PREPARING,
        FAILED
    }

    private PortalPairService() {
    }
}
