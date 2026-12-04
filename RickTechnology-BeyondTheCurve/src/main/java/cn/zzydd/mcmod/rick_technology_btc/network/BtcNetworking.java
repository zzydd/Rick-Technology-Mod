package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.registry.ModSoundEvents;
import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalSaveScanner;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Function;

public final class BtcNetworking {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    RickTechnologyBeyondTheCurve.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    static {
        int id = 0;
        CHANNEL.registerMessage(id++, EmergencyReturnPayload.class, EmergencyReturnPayload::encode,
                EmergencyReturnPayload::decode, EmergencyReturnPayload::handle);
        CHANNEL.registerMessage(id++, ExternalSaveListRequestPayload.class, ExternalSaveListRequestPayload::encode,
                ExternalSaveListRequestPayload::decode, ExternalSaveListRequestPayload::handle);
        CHANNEL.registerMessage(id++, ExternalSaveListPayload.class, ExternalSaveListPayload::encode,
                ExternalSaveListPayload::decode, ExternalSaveListPayload::handle);
        CHANNEL.registerMessage(id++, OpenExternalInventoryPayload.class, OpenExternalInventoryPayload::encode,
                OpenExternalInventoryPayload::decode, OpenExternalInventoryPayload::handle);
    }

    public static SimpleChannel channel() {
        return CHANNEL;
    }

    public static void handleExternalSaveListRequest(ExternalSaveListRequestPayload payload, ServerPlayer player) {
        if (player != null && !player.server.isDedicatedServer()
                && cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcAllowCrossSaves()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ExternalSaveListPayload(ExternalSaveScanner.scan(player.server),
                            ExternalWorldManager.mountedFolder(player.server)));
        }
    }

    public static void handleOpenExternalInventory(OpenExternalInventoryPayload payload, ServerPlayer player) {
        if (player == null || player.server.isDedicatedServer()
                || !ExternalWorldManager.hasMount(player.server)) return;
        player.openMenu(new net.minecraft.world.MenuProvider() {
            @Override public Component getDisplayName() {
                return Component.translatable("gui.rick_technology_btc.external_inventory");
            }
            @Override public net.minecraft.world.inventory.AbstractContainerMenu createMenu(
                    int id, net.minecraft.world.entity.player.Inventory inventory,
                    net.minecraft.world.entity.player.Player menuPlayer) {
                return new cn.zzydd.mcmod.rick_technology_btc.menu.ExternalPlayerInventoryMenu(
                        id, inventory, ExternalWorldManager.loadExternalInventory(player));
            }
        });
    }

    public static void handleEmergencyReturn(EmergencyReturnPayload payload, ServerPlayer player) {
        if (player == null) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof PortalGunItem gun)) return;

        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        int requiredEnergy = saturatedScaledCost(
                cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnExtraFE(),
                gun.tier().defaultOpenEnergyCost());
        int requiredFluid = saturatedScaledCost(
                cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnExtraPortalFluid(), 1);
        if (PortalGunData.energy(stack) < requiredEnergy) {
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology_btc.emergency_return_energy_low"), true);
            return;
        }
        if (PortalGunData.fluid(stack) < requiredFluid) {
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology_btc.emergency_return_fluid_low"), true);
            return;
        }

        RespawnLocation respawn = findRespawnLocation(player);
        var sourceLevel = player.serverLevel();
        var sourcePosition = player.position();
        Entity moved = player.changeDimension(respawn.level(), new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity teleported, ServerLevel destLevel,
                                            Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                if (respawn.missingRespawnBlock()) {
                    player.connection.send(new ClientboundGameEventPacket(
                            ClientboundGameEventPacket.NO_RESPAWN_BLOCK_AVAILABLE, 0.0F));
                }
                return new PortalInfo(respawn.position(), Vec3.ZERO, respawn.yaw(), 0.0F);
            }

            @Override
            public boolean playTeleportSound(ServerPlayer teleported, ServerLevel sourceLevel,
                                             ServerLevel destLevel) {
                return false;
            }
        });
        if (moved == null) {
            player.displayClientMessage(
                    Component.translatable("message.rick_technology_btc.emergency_return_failed"), true);
            return;
        }

        PortalGunData.setEnergy(stack, 0, gun.tier());
        PortalGunData.setFluid(stack, 0, gun.tier());
        player.getCooldowns().addCooldown(stack.getItem(),
                cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnCooldownTicks());
        sourceLevel.playSound(null, sourcePosition.x, sourcePosition.y, sourcePosition.z,
                ModSoundEvents.PORTAL_TRAVEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        sourceLevel.playSound(null, sourcePosition.x, sourcePosition.y, sourcePosition.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (moved instanceof ServerPlayer movedPlayer) {
            movedPlayer.serverLevel().playSound(null, movedPlayer.getX(), movedPlayer.getY(), movedPlayer.getZ(),
                    ModSoundEvents.PORTAL_TRAVEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            movedPlayer.serverLevel().playSound(null, movedPlayer.getX(), movedPlayer.getY(), movedPlayer.getZ(),
                    SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
            int damage = cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnDamage();
            if (damage > 0) {
                var damageType = movedPlayer.level().registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(cn.zzydd.mcmod.rick_technology.portal.ModDamageTypes.EMERGENCY_RETURN);
                movedPlayer.hurt(new net.minecraft.world.damagesource.DamageSource(damageType), damage);
            }
            movedPlayer.displayClientMessage(
                    Component.translatable("message.rick_technology_btc.emergency_return_success"), true);
        }
    }

    private static RespawnLocation findRespawnLocation(ServerPlayer player) {
        BlockPos pos = player.getRespawnPosition();
        ServerLevel level = player.server.getLevel(player.getRespawnDimension());
        boolean hasSpawn = level != null && pos != null;
        if (hasSpawn) {
            float angle = player.getRespawnAngle();
            var respawn = Player.findRespawnPositionAndUseSpawnBlock(
                    level, pos, angle, player.isRespawnForced(), true);
            if (respawn.isPresent()) {
                Vec3 position = respawn.get();
                var state = level.getBlockState(pos);
                if (state.is(BlockTags.BEDS) || state.is(Blocks.RESPAWN_ANCHOR)) {
                    Vec3 facing = Vec3.atBottomCenterOf(pos).subtract(position).normalize();
                    angle = (float)Mth.wrapDegrees(Mth.atan2(facing.z, facing.x)
                            * (180.0F / (float)Math.PI) - 90.0D);
                }
                return new RespawnLocation(level, position, angle, false);
            }
        }
        ServerLevel overworld = player.server.overworld();
        return new RespawnLocation(overworld, SharedSpawn.find(player, overworld), 0.0F, hasSpawn);
    }

    private record RespawnLocation(ServerLevel level, Vec3 position, float yaw, boolean missingRespawnBlock) {
    }

    // PlayerRespawnLogic exposes the per-column spawn lookup as a protected method in 1.20.1.
    private static final class SharedSpawn extends PlayerRespawnLogic {
        private static Vec3 find(ServerPlayer player, ServerLevel level) {
            AABB bounds = player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.ZERO);
            BlockPos spawn = level.getSharedSpawnPos();
            if (level.dimensionType().hasSkyLight() && player.server.getWorldData().getGameType() != GameType.ADVENTURE) {
                int radius = Math.max(0, player.server.getSpawnRadius(level));
                int distanceToBorder = Mth.floor(level.getWorldBorder().getDistanceToBorder(spawn.getX(), spawn.getZ()));
                radius = distanceToBorder <= 1 ? 1 : Math.min(radius, distanceToBorder);
                int side = radius * 2 + 1;
                int columns = (int)Math.min((long)side * side, Integer.MAX_VALUE);
                int stride = columns <= 16 ? columns - 1 : 17;
                int start = RandomSource.create().nextInt(columns);
                for (int i = 0; i < columns; i++) {
                    int index = (start + stride * i) % columns;
                    BlockPos candidate = getOverworldRespawnPos(level,
                            spawn.getX() + index % side - radius, spawn.getZ() + index / side - radius);
                    if (candidate != null && level.noCollision(player, bounds.move(Vec3.atBottomCenterOf(candidate)))) {
                        return Vec3.atBottomCenterOf(candidate);
                    }
                }
            }
            while (!level.noCollision(player, bounds.move(Vec3.atBottomCenterOf(spawn)))
                    && spawn.getY() < level.getMaxBuildHeight() - 1) {
                spawn = spawn.above();
            }
            while (level.noCollision(player, bounds.move(Vec3.atBottomCenterOf(spawn.below())))
                    && spawn.getY() > level.getMinBuildHeight() + 1) {
                spawn = spawn.below();
            }
            return Vec3.atBottomCenterOf(spawn);
        }
    }

    private static int saturatedScaledCost(double multiplier, int baseCost) {
        double result = multiplier * Math.max(1, baseCost);
        if (!Double.isFinite(result) || result >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        return Math.max(1, (int)Math.round(result));
    }

    private BtcNetworking() {
    }
}
