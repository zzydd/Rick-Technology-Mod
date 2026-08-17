package cn.zzydd.mcmod.rick_technology.network;

import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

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
        registrar.playToClient(WaypointListPayload.TYPE,
                StreamCodec.of(WaypointListPayload::encode, WaypointListPayload::decode), ModNetworking::receiveWaypoints);
        registrar.playToClient(EmitterSettingsAppliedPayload.TYPE,
                StreamCodec.of(EmitterSettingsAppliedPayload::encode, EmitterSettingsAppliedPayload::decode),
                ModNetworking::receiveEmitterSettings);
    }

    private static void setTarget(SetPortalTargetPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof PortalGunMenu menu)
                || menu.hand() != payload.hand()) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof PortalGunItem gun)) return;

        var targetKey = ResourceKey.create(Registries.DIMENSION, payload.dimension());
        ServerLevel targetLevel = player.server.getLevel(targetKey);
        if (targetLevel == null) return;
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

    private static boolean validWaypointMenu(ServerPlayer player, net.minecraft.world.InteractionHand hand) {
        return player.containerMenu instanceof PortalGunMenu menu && menu.hand() == hand
                && player.getItemInHand(hand).getItem() instanceof PortalGunItem;
    }

    private static void sendWaypoints(ServerPlayer player, net.minecraft.world.InteractionHand hand) {
        PacketDistributor.sendToPlayer(player, new WaypointListPayload(
                hand, ServerConfig.maxWaypointsPerPlayer(), PortalWaypointStore.get(player)));
    }

    private static void receiveWaypoints(WaypointListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology.client.waypoint.WaypointClientState.receive(payload));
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
