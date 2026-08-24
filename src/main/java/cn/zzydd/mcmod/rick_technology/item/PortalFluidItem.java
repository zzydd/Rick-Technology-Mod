package cn.zzydd.mcmod.rick_technology.item;

import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class PortalFluidItem extends Item {
    private final PortalGunTier compatibleTier;

    public PortalFluidItem(PortalGunTier compatibleTier, Properties properties) {
        super(properties);
        this.compatibleTier = compatibleTier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack fluidStack = player.getItemInHand(usedHand);
        if (usedHand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(fluidStack);
        ItemStack gunStack = player.getOffhandItem();
        if (!(gunStack.getItem() instanceof PortalGunItem gun) || gun.tier() != compatibleTier) {
            if (!level.isClientSide) player.displayClientMessage(
                    Component.translatable("message.rick_technology.wrong_refill_pair"), true);
            return InteractionResultHolder.fail(fluidStack);
        }

        int current = PortalGunData.fluid(gunStack);
        int threshold = Math.max(1, compatibleTier.defaultFuelCapacity() / 10);
        if (current > threshold) {
            if (!level.isClientSide) player.displayClientMessage(
                    Component.translatable("message.rick_technology.refill_too_full",
                            Component.translatable("format.rick_technology.gold", threshold)), true);
            return InteractionResultHolder.fail(fluidStack);
        }

        if (!level.isClientSide && player instanceof ServerPlayer) {
            PortalGunData.setFluid(gunStack, compatibleTier.defaultFuelCapacity(), compatibleTier);
            if (!player.getAbilities().instabuild) {
                fluidStack.shrink(1);
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!player.getInventory().add(bottle)) player.drop(bottle, false);
            }
            player.displayClientMessage(Component.translatable(
                    "message.rick_technology.refill_success",
                    Component.translatable("format.rick_technology.aqua",
                            compatibleTier.defaultFuelCapacity())), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(fluidStack, level.isClientSide);
    }
}
