package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.block.entity.SubAetherEmitterBlockEntity;
import cn.zzydd.mcmod.rick_technology.block.entity.EmitterRedstoneMode;
import cn.zzydd.mcmod.rick_technology.client.EmitterClientState;
import cn.zzydd.mcmod.rick_technology.client.PortalGunClientState;
import cn.zzydd.mcmod.rick_technology.client.history.PortalHistoryClientState;
import cn.zzydd.mcmod.rick_technology.client.waypoint.WaypointClientState;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryStore;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            RickPortalTechnology.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    static {
        // Every message is registered with an explicit network direction,
        // mirroring the 1.21.1 playToServer/playToClient registration. Forge
        // 1.20.1 validates the packet direction at the network layer
        // (NetworkHooks.validatePacketDirection) and disconnects a connection
        // that sends a message in the wrong direction, so a client forging an
        // S2C message can never reach the client-side handler on the server.
        int id = 0;
        CHANNEL.registerMessage(id++, SetPortalTargetPayload.class, SetPortalTargetPayload::encode,
                SetPortalTargetPayload::decode, SetPortalTargetPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, FirePortalPayload.class, FirePortalPayload::encode,
                FirePortalPayload::decode, FirePortalPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SetEmitterRadiusPayload.class, SetEmitterRadiusPayload::encode,
                SetEmitterRadiusPayload::decode, SetEmitterRadiusPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ClosePortalPayload.class, ClosePortalPayload::encode,
                ClosePortalPayload::decode, ClosePortalPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, WaypointListRequestPayload.class, WaypointListRequestPayload::encode,
                WaypointListRequestPayload::decode, WaypointListRequestPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, WaypointMutationPayload.class, WaypointMutationPayload::encode,
                WaypointMutationPayload::decode, WaypointMutationPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, WaypointOrderPayload.class, WaypointOrderPayload::encode,
                WaypointOrderPayload::decode, WaypointOrderPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PortalHistoryListRequestPayload.class, PortalHistoryListRequestPayload::encode,
                PortalHistoryListRequestPayload::decode, PortalHistoryListRequestPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PortalHistoryMutationPayload.class, PortalHistoryMutationPayload::encode,
                PortalHistoryMutationPayload::decode, PortalHistoryMutationPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, RandomPortalTargetRequestPayload.class, RandomPortalTargetRequestPayload::encode,
                RandomPortalTargetRequestPayload::decode, RandomPortalTargetRequestPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, WaypointListPayload.class, WaypointListPayload::encode,
                WaypointListPayload::decode, WaypointListPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, PortalHistoryListPayload.class, PortalHistoryListPayload::encode,
                PortalHistoryListPayload::decode, PortalHistoryListPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, RandomPortalTargetPayload.class, RandomPortalTargetPayload::encode,
                RandomPortalTargetPayload::decode, RandomPortalTargetPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, EmitterSettingsAppliedPayload.class, EmitterSettingsAppliedPayload::encode,
                EmitterSettingsAppliedPayload::decode, EmitterSettingsAppliedPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, MenuOpenDataPayload.class, MenuOpenDataPayload::encode,
                MenuOpenDataPayload::decode, MenuOpenDataPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static SimpleChannel channel() {
        return CHANNEL;
    }

    public static void setTarget(SetPortalTargetPayload payload, ServerPlayer player) {
        if (player == null || !(player.containerMenu instanceof PortalGunMenu menu)
                || menu.hand() != payload.hand()) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof PortalGunItem gun)) return;

        if (gun.tier() != PortalGunTier.EVIL_MORTY
                && RickTechnologyApi.isExternalDimension(payload.dimension())) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_rejected"), true);
            return;
        }

        // Server-side validation mirroring the checks applied when the portal is
        // actually fired: the dimension must not be blacklisted and the Y must be
        // inside the world column (including the safe below-build clearance used
        // by withinWorld). Horizontal coordinates are intentionally not clamped
        // so authorized extreme-coordinate (BTC) targets stay usable; firing
        // re-validates them through withinWorld/allowsPortalDimensions.
        ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, payload.dimension());
        if (!ServerConfig.allowsPortalDimensions(gun.tier(), player.level().dimension(), targetKey)) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_rejected"), true);
            return;
        }
        ServerLevel sourceLevel = (ServerLevel) player.level();
        if (payload.y() < sourceLevel.getMinBuildHeight() - 64
                || payload.y() > sourceLevel.getMaxBuildHeight()) {
            player.displayClientMessage(Component.translatable("message.rick_technology.target_rejected"), true);
            return;
        }

        // Save the target unconditionally like the 1.21.1 original: a target may point
        // into an external save dimension (Beyond the Curve) that is not currently
        // mounted/loaded; the dimension is prepared when the portal is actually fired.
        PortalGunData.setTarget(stack, new PortalGunData.Target(
                payload.x(), payload.y(), payload.z(), payload.dimension(), payload.horizontal()));
        PortalGunData.setSourcePortalDistance(stack, payload.sourcePortalDistance());
        player.displayClientMessage(Component.translatable("message.rick_technology.target_saved"), true);
    }

    public static void requestWaypoints(WaypointListRequestPayload payload, ServerPlayer player) {
        if (player != null && validWaypointMenu(player, payload.hand())) {
            sendWaypoints(player, payload.hand());
        }
    }

    public static void mutateWaypoint(WaypointMutationPayload payload, ServerPlayer player) {
        if (player == null || !validWaypointMenu(player, payload.hand())) return;
        if (payload.action() != WaypointMutationPayload.Action.DELETE) {
            var dimensionKey = ResourceKey.create(Registries.DIMENSION, payload.dimension());
            if (player.server.getLevel(dimensionKey) == null
                    || !Level.isInSpawnableBounds(new BlockPos(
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

    public static void orderWaypoint(WaypointOrderPayload payload, ServerPlayer player) {
        if (player == null || !validWaypointMenu(player, payload.hand())) return;
        switch (payload.action()) {
            case MOVE_UP -> PortalWaypointStore.move(player, payload.id(), -1);
            case MOVE_DOWN -> PortalWaypointStore.move(player, payload.id(), 1);
            case SET_SORT -> PortalWaypointStore.setSort(player, payload.sortMode(), payload.descending());
        }
        sendWaypoints(player, payload.hand());
    }

    public static void requestPortalHistory(PortalHistoryListRequestPayload payload, ServerPlayer player) {
        if (player != null && validWaypointMenu(player, payload.hand())) {
            sendPortalHistory(player, payload.hand(), payload.offset());
        }
    }

    public static void mutatePortalHistory(PortalHistoryMutationPayload payload, ServerPlayer player) {
        if (player == null || !validWaypointMenu(player, payload.hand())) return;
        if (payload.action() == PortalHistoryMutationPayload.Action.CLEAR) PortalHistoryStore.clear(player);
        else PortalHistoryStore.delete(player, payload.id());
        sendPortalHistory(player, payload.hand(), 0);
    }

    public static void requestRandomTarget(RandomPortalTargetRequestPayload payload, ServerPlayer player) {
        if (player == null || !validWaypointMenu(player, payload.hand())) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof PortalGunItem gun)) return;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, payload.dimension());
        ServerLevel level = player.server.getLevel(key);
        if (level == null) return;
        if (gun.tier() == PortalGunTier.PROTOTYPE && level != (ServerLevel) player.level()) return;

        int[] coordinates = randomCoordinates(player, level, gun.tier());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RandomPortalTargetPayload(
                payload.hand(), payload.dimension(), coordinates[0], coordinates[1], coordinates[2]));
    }

    private static int[] randomCoordinates(ServerPlayer player, ServerLevel level, PortalGunTier tier) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 1;
        // A positive random range overrides the default random semantics; 0 keeps
        // the default (blue: within maxPortalDistance; green/gold: world border).
        int randomRange = ServerConfig.gunMaxRandomPortalDistance(tier);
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
            return new int[]{player.getBlockX(), Mth.clamp(player.getBlockY(), minY, maxY), player.getBlockZ()};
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
            return new int[]{player.getBlockX(), Mth.clamp(player.getBlockY(), minY, maxY), player.getBlockZ()};
        }

        int minX = (int)Math.ceil(Math.max(level.getWorldBorder().getMinX(), -Level.MAX_LEVEL_SIZE + 1.0));
        int maxX = (int)Math.floor(Math.min(level.getWorldBorder().getMaxX(), Level.MAX_LEVEL_SIZE - 1.0));
        int minZ = (int)Math.ceil(Math.max(level.getWorldBorder().getMinZ(), -Level.MAX_LEVEL_SIZE + 1.0));
        int maxZ = (int)Math.floor(Math.min(level.getWorldBorder().getMaxZ(), Level.MAX_LEVEL_SIZE - 1.0));
        if (minX > maxX || minZ > maxZ) {
            return new int[]{player.getBlockX(), Mth.clamp(player.getBlockY(), minY, maxY), player.getBlockZ()};
        }
        return new int[]{randomInclusive(random, minX, maxX), randomInclusive(random, minY, maxY),
                randomInclusive(random, minZ, maxZ)};
    }

    private static int randomInclusive(ThreadLocalRandom random, int minimum, int maximum) {
        return (int)random.nextLong(minimum, (long)maximum + 1L);
    }

    private static boolean validWaypointMenu(ServerPlayer player, InteractionHand hand) {
        return player.containerMenu instanceof PortalGunMenu menu && menu.hand() == hand
                && player.getItemInHand(hand).getItem() instanceof PortalGunItem;
    }

    private static void sendWaypoints(ServerPlayer player, InteractionHand hand) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WaypointListPayload(
                hand, ServerConfig.maxWaypointsPerPlayer(), PortalWaypointStore.sortMode(player),
                PortalWaypointStore.sortDescending(player), PortalWaypointStore.get(player)));
    }

    private static void sendPortalHistory(ServerPlayer player, InteractionHand hand, int offset) {
        List<PortalHistoryEntry> history = PortalHistoryStore.get(player);
        int start = Mth.clamp(offset, 0, history.size());
        int end = Math.min(history.size(), start + PortalHistoryListPayload.PAGE_SIZE);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PortalHistoryListPayload(
                hand, start, history.size(), List.copyOf(history.subList(start, end))));
    }

    public static void fire(FirePortalPayload payload, ServerPlayer player) {
        if (player == null) return;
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
            var damageType = player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(ModDamageTypes.PORTAL_OVERLOAD);
            var damageSource = new DamageSource(damageType);
            // Explosion#getEntities deliberately excludes its source entity. Keep the player as
            // the visual/block explosion source, then apply the overload's exact base damage
            // separately so normal armor reduction still applies and our death message is used.
            player.level().explode(player, damageSource, new ExplosionDamageCalculator(),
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
                            "§kINTERFERENCE§r")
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
                (ServerLevel) player.level(), player.getX(), player.getY(), player.getZ());
        SubAetherInterference.Strength destination = targetInterference(player, target);
        return source.ordinal() >= destination.ordinal() ? source : destination;
    }

    private static SubAetherInterference.Strength targetInterference(ServerPlayer player, PortalGunData.Target target) {
        var targetKey = ResourceKey.create(Registries.DIMENSION, target.dimension());
        ServerLevel targetLevel = player.server.getLevel(targetKey);
        return targetLevel == null ? SubAetherInterference.Strength.NONE : SubAetherInterference.strengthAt(
                targetLevel, target.x() + 0.5, target.y() + 0.5, target.z() + 0.5);
    }

    public static void setEmitterRadius(SetEmitterRadiusPayload payload, ServerPlayer player) {
        if (player == null || !(player.containerMenu instanceof SubAetherEmitterMenu menu)
                || !menu.pos().equals(payload.pos())) return;
        if (player.blockPosition().distSqr(payload.pos()) > 64.0) return;
        if (player.level().getBlockEntity(payload.pos()) instanceof SubAetherEmitterBlockEntity emitter) {
            emitter.setRadius(payload.radius());
            emitter.setRedstoneMode(EmitterRedstoneMode.byId(payload.redstoneMode()));
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new EmitterSettingsAppliedPayload(
                    payload.pos(), emitter.radius(), emitter.redstoneMode().ordinal()));
            player.displayClientMessage(Component.translatable("message.rick_technology.emitter_updated",
                    "§6" + emitter.radius()), true);
        }
    }

    /**
     * All S2C logic lives here, mirroring the 1.21.1 ModNetworking receive*
     * methods. The per-direction registration (PLAY_TO_CLIENT) already rejects
     * packets sent in the wrong direction at the network layer: Forge's
     * NetworkHooks.validatePacketDirection disconnects the sender, so a client
     * forging one of these messages can never reach this code on the server.
     */
    public static void closePortal(ClosePortalPayload payload, ServerPlayer player) {
        if (player != null) PortalPairService.closeOwned(player, player);
    }

    public static void receiveWaypoints(WaypointListPayload payload) {
        WaypointClientState.receive(payload);
    }

    public static void receivePortalHistory(PortalHistoryListPayload payload) {
        PortalHistoryClientState.receive(payload);
    }

    public static void receiveRandomTarget(RandomPortalTargetPayload payload) {
        PortalGunClientState.receive(payload);
    }

    public static void receiveEmitterSettings(EmitterSettingsAppliedPayload payload) {
        EmitterClientState.receive(payload);
    }

    public static void receiveMenuOpen(MenuOpenDataPayload payload) {
        EmitterClientState.receiveMenuOpen(payload);
    }

    private ModNetworking() {
    }
}
