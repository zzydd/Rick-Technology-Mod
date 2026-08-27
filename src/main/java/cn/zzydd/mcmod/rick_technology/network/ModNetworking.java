package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.block.entity.SubAetherEmitterBlockEntity;
import cn.zzydd.mcmod.rick_technology.block.entity.EmitterRedstoneMode;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.menu.PortalGunMenu;
import cn.zzydd.mcmod.rick_technology.menu.SubAetherEmitterMenu;
import cn.zzydd.mcmod.rick_technology.world.SubAetherInterference;
import cn.zzydd.mcmod.rick_technology.portal.PortalPairService;
import cn.zzydd.mcmod.rick_technology.portal.ModDamageTypes;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypointStore;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryStore;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class ModNetworking {
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(SetPortalTargetPayload.TYPE,
                StreamCodec.of(SetPortalTargetPayload::encode, SetPortalTargetPayload::decode), ModNetworking::setTarget);
        registrar.playToServer(FirePortalPayload.TYPE,
                StreamCodec.of(FirePortalPayload::encode, FirePortalPayload::decode), ModNetworking::fire);
        registrar.playToServer(SetEmitterRadiusPayload.TYPE,
                StreamCodec.of(SetEmitterRadiusPayload::encode, SetEmitterRadiusPayload::decode), ModNetworking::setEmitterRadius);
        registrar.playToServer(ClosePortalPayload.TYPE,
                StreamCodec.of(ClosePortalPayload::encode, ClosePortalPayload::decode), ModNetworking::closePortal);
        registrar.playToServer(WaypointListRequestPayload.TYPE,
                StreamCodec.of(WaypointListRequestPayload::encode, WaypointListRequestPayload::decode), ModNetworking::requestWaypoints);
        registrar.playToServer(WaypointMutationPayload.TYPE,
                StreamCodec.of(WaypointMutationPayload::encode, WaypointMutationPayload::decode), ModNetworking::mutateWaypoint);
        registrar.playToServer(WaypointOrderPayload.TYPE,
                StreamCodec.of(WaypointOrderPayload::encode, WaypointOrderPayload::decode), ModNetworking::orderWaypoint);
        registrar.playToServer(PortalHistoryListRequestPayload.TYPE,
                StreamCodec.of(PortalHistoryListRequestPayload::encode, PortalHistoryListRequestPayload::decode),
                ModNetworking::requestPortalHistory);
        registrar.playToServer(PortalHistoryMutationPayload.TYPE,
                StreamCodec.of(PortalHistoryMutationPayload::encode, PortalHistoryMutationPayload::decode),
                ModNetworking::mutatePortalHistory);
        registrar.playToServer(RandomPortalTargetRequestPayload.TYPE,
                StreamCodec.of(RandomPortalTargetRequestPayload::encode, RandomPortalTargetRequestPayload::decode),
                ModNetworking::requestRandomTarget);
        registrar.playToClient(WaypointListPayload.TYPE,
                StreamCodec.of(WaypointListPayload::encode, WaypointListPayload::decode), ModNetworking::receiveWaypoints);
        registrar.playToClient(PortalHistoryListPayload.TYPE,
                StreamCodec.of(PortalHistoryListPayload::encode, PortalHistoryListPayload::decode),
                ModNetworking::receivePortalHistory);
        registrar.playToClient(RandomPortalTargetPayload.TYPE,
                StreamCodec.of(RandomPortalTargetPayload::encode, RandomPortalTargetPayload::decode),
                ModNetworking::receiveRandomTarget);
        registrar.playToClient(EmitterSettingsAppliedPayload.TYPE,
                StreamCodec.of(EmitterSettingsAppliedPayload::encode, EmitterSettingsAppliedPayload::decode),
                ModNetworking::receiveEmitterSettings);
    }

    private static void setTarget(SetPortalTargetPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof PortalGunMenu menu)
                || menu.hand() != payload.hand()) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof PortalGunItem gun)) return;

        if (gun.tier() == PortalGunTier.RICK
                && RickTechnologyApi.isExternalDimension(player.level().dimension().location())) {
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology.rick_gun_external_disabled"), true);
            return;
        }
        if (gun.tier() != PortalGunTier.EVIL_MORTY
                && RickTechnologyApi.isExternalDimension(payload.dimension())) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_rejected"), true);
            return;
        }

        // Server-side validation mirroring the checks applied when the portal is
        // actually fired: the dimension must not be blacklisted and the Y must be
        // inside the world column (including the safe below-build clearance used
        // by withinWorld). Horizontal coordinates are intentionally not clamped so
        // authorized extreme-coordinate (BTC) targets stay usable; firing
        // re-validates them through withinWorld/allowsPortalDimensions.
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> targetKey =
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.DIMENSION, payload.dimension());
        if (!cn.zzydd.mcmod.rick_technology.config.ServerConfig.allowsPortalDimensions(
                gun.tier(), player.level().dimension(), targetKey)) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_rejected"), true);
            return;
        }
        net.minecraft.server.level.ServerLevel sourceLevel =
                (net.minecraft.server.level.ServerLevel) player.level();
        if (payload.y() < sourceLevel.getMinBuildHeight() - 64
                || payload.y() > sourceLevel.getMaxBuildHeight()) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_rejected"), true);
            return;
        }

        PortalGunData.setTarget(stack, new PortalGunData.Target(
                payload.x(), payload.y(), payload.z(), payload.dimension(), payload.horizontal()));
        PortalGunData.setSourcePortalDistance(stack, payload.sourcePortalDistance());
        player.displayClientMessage(Component.translatable("message.rick_technology.target_saved"), true);
    }

    private static void requestWaypoints(WaypointListRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && validWaypointMenu(player, payload.hand())) {
            sendWaypoints(player, payload.hand());
        }
    }

    private static void mutateWaypoint(WaypointMutationPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !validWaypointMenu(player, payload.hand())) return;
        if (payload.action() != WaypointMutationPayload.Action.DELETE) {
            var dimensionKey = ResourceKey.create(Registries.DIMENSION, payload.dimension());
            if (player.server.getLevel(dimensionKey) == null
                    || !Level.isInSpawnableBounds(new net.minecraft.core.BlockPos(
                    payload.x(), payload.y(), payload.z()))) return;
        }
        switch (payload.action()) {
            case CREATE -> PortalWaypointStore.create(player, payload.name(), payload.x(), payload.y(), payload.z(),
                    payload.dimension(), payload.horizontal(), payload.color());
            case UPDATE -> PortalWaypointStore.update(player, payload.id(), payload.name(), payload.x(), payload.y(), payload.z(),
                    payload.dimension(), payload.horizontal(), payload.color());
            case DELETE -> PortalWaypointStore.delete(player, payload.id());
        }
        sendWaypoints(player, payload.hand());
    }

    private static void orderWaypoint(WaypointOrderPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !validWaypointMenu(player, payload.hand())) return;
        switch (payload.action()) {
            case MOVE_UP -> PortalWaypointStore.move(player, payload.id(), -1);
            case MOVE_DOWN -> PortalWaypointStore.move(player, payload.id(), 1);
            case SET_SORT -> PortalWaypointStore.setSort(player, payload.sortMode(), payload.descending());
        }
        sendWaypoints(player, payload.hand());
    }

    private static void requestPortalHistory(PortalHistoryListRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && validWaypointMenu(player, payload.hand())) {
            sendPortalHistory(player, payload.hand(), payload.offset());
        }
    }

    private static void mutatePortalHistory(PortalHistoryMutationPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !validWaypointMenu(player, payload.hand())) return;
        if (payload.action() == PortalHistoryMutationPayload.Action.CLEAR) PortalHistoryStore.clear(player);
        else PortalHistoryStore.delete(player, payload.id());
        sendPortalHistory(player, payload.hand(), 0);
    }

    private static boolean validWaypointMenu(ServerPlayer player, net.minecraft.world.InteractionHand hand) {
        return player.containerMenu instanceof PortalGunMenu menu && menu.hand() == hand
                && player.getItemInHand(hand).getItem() instanceof PortalGunItem;
    }

    private static void sendWaypoints(ServerPlayer player, net.minecraft.world.InteractionHand hand) {
        PacketDistributor.sendToPlayer(player, new WaypointListPayload(
                hand, ServerConfig.maxWaypointsPerPlayer(), PortalWaypointStore.sortMode(player),
                PortalWaypointStore.sortDescending(player), PortalWaypointStore.get(player)));
    }

    private static void sendPortalHistory(ServerPlayer player, net.minecraft.world.InteractionHand hand, int offset) {
        List<PortalHistoryEntry> history = PortalHistoryStore.get(player);
        int start = Math.clamp(offset, 0, history.size());
        int end = Math.min(history.size(), start + PortalHistoryListPayload.PAGE_SIZE);
        PacketDistributor.sendToPlayer(player, new PortalHistoryListPayload(
                hand, start, history.size(), List.copyOf(history.subList(start, end))));
    }

    private static void receiveWaypoints(WaypointListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology.client.waypoint.WaypointClientState.receive(payload));
    }

    private static void receivePortalHistory(PortalHistoryListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology.client.history.PortalHistoryClientState.receive(payload));
    }

    private static void requestRandomTarget(RandomPortalTargetRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !validWaypointMenu(player, payload.hand())) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof PortalGunItem gun)) return;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, payload.dimension());
        ServerLevel level = player.server.getLevel(key);
        if (level == null) return;
        if (gun.tier() == PortalGunTier.PROTOTYPE && level != player.serverLevel()) return;

        int[] coordinates = randomCoordinates(player, level, gun.tier());
        PacketDistributor.sendToPlayer(player, new RandomPortalTargetPayload(
                payload.hand(), payload.dimension(), coordinates[0], coordinates[1], coordinates[2]));
    }

    private static int[] randomCoordinates(ServerPlayer player, ServerLevel level, PortalGunTier tier) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 1;
        // A positive random range overrides the default random semantics; 0 keeps
        // the default (blue: within maxPortalDistance; green/gold: world border).
        int randomRange = cn.zzydd.mcmod.rick_technology.config.ServerConfig.gunMaxRandomPortalDistance(tier);
        if (randomRange > 0) {
            for (int attempt = 0; attempt < 128; attempt++) {
                long candidateX = (long)player.getBlockX()
                        + random.nextLong(-(long)randomRange, (long)randomRange + 1L);
                long candidateZ = (long)player.getBlockZ()
                        + random.nextLong(-(long)randomRange, (long)randomRange + 1L);
                if (candidateX < Integer.MIN_VALUE || candidateX > Integer.MAX_VALUE
                        || candidateZ < Integer.MIN_VALUE || candidateZ > Integer.MAX_VALUE) continue;
                int x = (int)candidateX;
                int y = randomInclusive(random, minY, maxY);
                int z = (int)candidateZ;
                double dx = x + 0.5 - player.getX();
                double dy = y + 0.5 - player.getY();
                double dz = z + 0.5 - player.getZ();
                BlockPos pos = new BlockPos(x, y, z);
                if (dx * dx + dy * dy + dz * dz <= (double)randomRange * randomRange
                        && Level.isInSpawnableBounds(pos)
                        && level.getWorldBorder().isWithinBounds(pos)) return new int[]{x, y, z};
            }
            return new int[]{player.getBlockX(), Math.clamp(player.getBlockY(), minY, maxY), player.getBlockZ()};
        }
        if (tier == PortalGunTier.PROTOTYPE) {
            int range = tier.defaultMaxRange();
            for (int attempt = 0; attempt < 128; attempt++) {
                long candidateX = (long)player.getBlockX()
                        + random.nextLong(-(long)range, (long)range + 1L);
                long candidateZ = (long)player.getBlockZ()
                        + random.nextLong(-(long)range, (long)range + 1L);
                if (candidateX < Integer.MIN_VALUE || candidateX > Integer.MAX_VALUE
                        || candidateZ < Integer.MIN_VALUE || candidateZ > Integer.MAX_VALUE) continue;
                int x = (int)candidateX;
                int y = randomInclusive(random, minY, maxY);
                int z = (int)candidateZ;
                double dx = x + 0.5 - player.getX();
                double dy = y + 0.5 - player.getY();
                double dz = z + 0.5 - player.getZ();
                BlockPos pos = new BlockPos(x, y, z);
                if (dx * dx + dy * dy + dz * dz <= (double)range * range
                        && Level.isInSpawnableBounds(pos)
                        && level.getWorldBorder().isWithinBounds(pos)) return new int[]{x, y, z};
            }
            return new int[]{player.getBlockX(), Math.clamp(player.getBlockY(), minY, maxY), player.getBlockZ()};
        }

        int minX = (int)Math.ceil(Math.max(level.getWorldBorder().getMinX(), -Level.MAX_LEVEL_SIZE + 1.0));
        int maxX = (int)Math.floor(Math.min(level.getWorldBorder().getMaxX(), Level.MAX_LEVEL_SIZE - 1.0));
        int minZ = (int)Math.ceil(Math.max(level.getWorldBorder().getMinZ(), -Level.MAX_LEVEL_SIZE + 1.0));
        int maxZ = (int)Math.floor(Math.min(level.getWorldBorder().getMaxZ(), Level.MAX_LEVEL_SIZE - 1.0));
        if (minX > maxX || minZ > maxZ) {
            return new int[]{player.getBlockX(), Math.clamp(player.getBlockY(), minY, maxY), player.getBlockZ()};
        }
        return new int[]{randomInclusive(random, minX, maxX), randomInclusive(random, minY, maxY),
                randomInclusive(random, minZ, maxZ)};
    }

    private static int randomInclusive(ThreadLocalRandom random, int minimum, int maximum) {
        return (int)random.nextLong(minimum, (long)maximum + 1L);
    }

    private static void receiveRandomTarget(RandomPortalTargetPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology.client.PortalGunClientState.receive(payload));
    }

    private static void receiveEmitterSettings(EmitterSettingsAppliedPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology.client.EmitterClientState.receive(payload));
    }

    private static void fire(FirePortalPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof PortalGunItem gun) || !PortalGunData.hasTarget(stack)) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_missing"), true);
            return;
        }
        if (gun.tier() == PortalGunTier.RICK
                && RickTechnologyApi.isExternalDimension(player.level().dimension().location())) {
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology.rick_gun_external_disabled"), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        if (PortalPairService.isPreparing(player)) return;
        PortalGunData.Target target = PortalGunData.target(stack, player.level().dimension().location());
        // An overload is still a firing attempt, so it must not be possible
        // without the energy and portal-fluid charge required for one shot.
        if (PortalGunData.energy(stack) < gun.tier().defaultOpenEnergyCost()) {
            player.displayClientMessage(Component.translatable("message.rick_technology.energy_low"), true);
            return;
        }
        if (PortalGunData.fluid(stack) <= 0) {
            player.displayClientMessage(Component.translatable("message.rick_technology.fluid_empty"), true);
            return;
        }
        if (gun.tier() == PortalGunTier.PROTOTYPE && isPrototypeOverRange(player, target)) {
            ModAdvancements.grant(player, ModAdvancements.FOOLS_RUSH_IN);
            PortalGunData.setEnergy(stack, 0, gun.tier());
            PortalGunData.setFluid(stack, 0, gun.tier());
            player.displayClientMessage(Component.translatable("message.rick_technology.prototype_overload"), true);
            var damageType = player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(ModDamageTypes.PORTAL_OVERLOAD);
            var damageSource = new net.minecraft.world.damagesource.DamageSource(damageType);
            // Explosion#getEntities deliberately excludes its source entity. Keep the player as
            // the visual/block explosion source, then apply the overload's exact base damage
            // separately so normal armor reduction still applies and our death message is used.
            player.serverLevel().explode(player, damageSource, null,
                    player.getX(), player.getY() + 0.75, player.getZ(), 5.0F, false,
                    ServerConfig.prototypeOverloadBreaksBlocks()
                            ? Level.ExplosionInteraction.BLOCK
                            : Level.ExplosionInteraction.NONE);
            player.hurt(damageSource, 40.0F);
            return;
        }
        SubAetherInterference.Strength interference = strongestInterference(player, target);
        if (interference.blocks(gun.tier().bypassesInterference())) {
            Component message = interference == SubAetherInterference.Strength.SUPER_AETHER
                    ? Component.translatable("message.rick_technology.super_interference_blocked",
                            Component.translatable("format.rick_technology.obfuscated", "INTERFERENCE"))
                    : Component.translatable("message.rick_technology.interference_blocked");
            player.displayClientMessage(message, true);
            return;
        }
        PortalPairService.OpenResult result = PortalPairService.open(player, stack, gun, target, payload.hand(),
                success -> {
                    if (!success) {
                        player.displayClientMessage(
                                Component.translatable("message.rick_technology.portal_failed"), true);
                    }
                });
        if (result == PortalPairService.OpenResult.OPENED) {
            player.getCooldowns().addCooldown(stack.getItem(), 10);
            player.displayClientMessage(Component.translatable("message.rick_technology.portal_opened"), true);
        } else if (result == PortalPairService.OpenResult.PREPARING) {
            player.displayClientMessage(
                    Component.translatable("message.rick_technology.portal_opened_generating"), true);
        } else if (result == PortalPairService.OpenResult.FAILED) {
            player.displayClientMessage(Component.translatable("message.rick_technology.portal_failed"), true);
        }
    }

    private static boolean isPrototypeOverRange(ServerPlayer player, PortalGunData.Target target) {
        if (!target.dimension().equals(player.level().dimension().location())) return true;
        double dx = target.x() + 0.5 - player.getX();
        double dy = target.y() + 0.5 - player.getY();
        double dz = target.z() + 0.5 - player.getZ();
        double max = PortalGunTier.PROTOTYPE.defaultMaxRange();
        return dx * dx + dy * dy + dz * dz > max * max;
    }

    private static SubAetherInterference.Strength strongestInterference(
            ServerPlayer player, PortalGunData.Target target) {
        SubAetherInterference.Strength source = SubAetherInterference.strengthAt(
                player.serverLevel(), player.getX(), player.getY(), player.getZ());
        SubAetherInterference.Strength destination = targetInterference(player, target);
        return source.ordinal() >= destination.ordinal() ? source : destination;
    }

    private static SubAetherInterference.Strength targetInterference(ServerPlayer player, PortalGunData.Target target) {
        var targetKey = ResourceKey.create(Registries.DIMENSION, target.dimension());
        ServerLevel targetLevel = player.server.getLevel(targetKey);
        return targetLevel == null ? SubAetherInterference.Strength.NONE : SubAetherInterference.strengthAt(
                targetLevel, target.x() + 0.5, target.y() + 0.5, target.z() + 0.5);
    }

    private static void closePortal(ClosePortalPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) PortalPairService.closeOwned(player, player);
    }

    private static void setEmitterRadius(SetEmitterRadiusPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)
                || !(player.containerMenu instanceof SubAetherEmitterMenu menu)
                || !menu.pos().equals(payload.pos())) return;
        if (player.blockPosition().distSqr(payload.pos()) > 64.0) return;
        if (player.level().getBlockEntity(payload.pos()) instanceof SubAetherEmitterBlockEntity emitter) {
            emitter.setRadius(payload.radius());
            emitter.setRedstoneMode(EmitterRedstoneMode.byId(payload.redstoneMode()));
            PacketDistributor.sendToPlayer(player, new EmitterSettingsAppliedPayload(
                    payload.pos(), emitter.radius(), emitter.redstoneMode().ordinal()));
            player.displayClientMessage(Component.translatable("message.rick_technology.emitter_updated",
                    Component.translatable("format.rick_technology.gold", emitter.radius())), true);
        }
    }

    private ModNetworking() {
    }
}
