package cn.zzydd.mcmod.rick_technology_btc.network;

import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.registry.ModSoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.PacketDistributor;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalSaveScanner;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;

public final class BtcNetworking {
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(EmergencyReturnPayload.TYPE,
                StreamCodec.of(EmergencyReturnPayload::encode, EmergencyReturnPayload::decode),
                BtcNetworking::emergencyReturn);
        registrar.playToServer(ExternalSaveListRequestPayload.TYPE,
                StreamCodec.of(ExternalSaveListRequestPayload::encode, ExternalSaveListRequestPayload::decode),
                BtcNetworking::requestExternalSaves);
        registrar.playToClient(ExternalSaveListPayload.TYPE,
                StreamCodec.of(ExternalSaveListPayload::encode, ExternalSaveListPayload::decode),
                BtcNetworking::receiveExternalSaves);
        registrar.playToServer(OpenExternalInventoryPayload.TYPE,
                StreamCodec.of(OpenExternalInventoryPayload::encode, OpenExternalInventoryPayload::decode),
                BtcNetworking::openExternalInventory);
    }

    private static void requestExternalSaves(ExternalSaveListRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.server.isDedicatedServer()
                && cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcAllowCrossSaves()) {
            PacketDistributor.sendToPlayer(player,
                    new ExternalSaveListPayload(ExternalSaveScanner.scan(player.server),
                            ExternalWorldManager.mountedFolder(player.server)));
        }
    }

    private static void receiveExternalSaves(ExternalSaveListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> cn.zzydd.mcmod.rick_technology_btc.client.ExternalSaveClientState.receive(
                payload.saves(), payload.mountedFolder()));
    }

    private static void openExternalInventory(OpenExternalInventoryPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.server.isDedicatedServer()
                || !ExternalWorldManager.hasMount(player.server)) return;
        net.neoforged.neoforge.network.handling.IPayloadContext unused = context;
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

    private static void emergencyReturn(EmergencyReturnPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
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

        var sourceLevel = player.serverLevel();
        var sourcePosition = player.position();
        DimensionTransition transition = player.findRespawnPositionAndUseSpawnBlock(
                true, DimensionTransition.DO_NOTHING);
        Entity moved = player.changeDimension(transition);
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
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        if (moved instanceof ServerPlayer movedPlayer) {
            movedPlayer.serverLevel().playSound(null, movedPlayer.getX(), movedPlayer.getY(), movedPlayer.getZ(),
                    ModSoundEvents.PORTAL_TRAVEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            movedPlayer.serverLevel().playSound(null, movedPlayer.getX(), movedPlayer.getY(), movedPlayer.getZ(),
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            int damage = cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcEmergencyReturnDamage();
            if (damage > 0) {
                var damageType = movedPlayer.registryAccess()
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
