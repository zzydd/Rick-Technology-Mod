package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.registry.ModSoundEvents;
import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalSaveScanner;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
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
        int energyCost = saturatedScaledCost(
                cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnExtraFE(),
                gun.tier().defaultOpenEnergyCost());
        int fluidCost = saturatedScaledCost(
                cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnExtraPortalFluid(), 1);
        if (PortalGunData.energy(stack) < energyCost) {
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology_btc.emergency_return_energy_low"), true);
            return;
        }
        if (PortalGunData.fluid(stack) < fluidCost) {
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology_btc.emergency_return_fluid_low"), true);
            return;
        }

        // Resolve the player's actual respawn destination under vanilla rules,
        // mirroring PlayerList.respawn: respawn dimension with overworld
        // fallback, then the respawn position or the shared spawn.
        ResourceKey<Level> respawnKey = player.getRespawnDimension();
        ServerLevel respawnLevel = player.server.getLevel(respawnKey);
        if (respawnLevel == null) respawnLevel = player.server.overworld();
        final ServerLevel resolvedRespawnLevel = respawnLevel;
        Vec3 destination;
        if (player.getRespawnPosition() != null) {
            Optional<Vec3> optional = Player.findRespawnPositionAndUseSpawnBlock(resolvedRespawnLevel,
                    player.getRespawnPosition(), player.getRespawnAngle(), player.isRespawnForced(), true);
            destination = optional.orElseGet(() -> Vec3.atBottomCenterOf(resolvedRespawnLevel.getSharedSpawnPos()));
        } else {
            destination = Vec3.atBottomCenterOf(resolvedRespawnLevel.getSharedSpawnPos());
        }

        var sourceLevel = (ServerLevel) player.level();
        var sourcePosition = player.position();
        Entity moved = player.changeDimension(respawnLevel, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity teleported, ServerLevel destLevel,
                                            Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(destination, Vec3.ZERO, player.getYRot(), player.getXRot());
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

        PortalGunData.setEnergy(stack, PortalGunData.energy(stack) - energyCost, gun.tier());
        PortalGunData.setFluid(stack, PortalGunData.fluid(stack) - fluidCost, gun.tier());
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

    private static int saturatedScaledCost(double multiplier, int baseCost) {
        double result = multiplier * Math.max(1, baseCost);
        if (!Double.isFinite(result) || result >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        return Math.max(1, (int)Math.round(result));
    }

    private BtcNetworking() {
    }
}
