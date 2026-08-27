package cn.zzydd.mcmod.rick_technology.item.gun;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import cn.zzydd.mcmod.rick_technology.menu.PortalGunMenu;
import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import cn.zzydd.mcmod.rick_technology.util.EnergyFormat;

import java.util.List;

public final class PortalGunItem extends Item {
    private final PortalGunTier tier;

    public PortalGunItem(PortalGunTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public PortalGunTier tier() {
        return tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (usedHand == InteractionHand.OFF_HAND) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (tier == PortalGunTier.RICK
                    && RickTechnologyApi.isExternalDimension(level.dimension().location())) {
                serverPlayer.displayClientMessage(Component.translatable(
                        "message.rick_technology.rick_gun_external_disabled"), true);
                return InteractionResultHolder.fail(stack);
            }
            PortalGunData.Target target = PortalGunData.target(stack, level.dimension().location());
            PortalGunData.Target menuTarget = target;
            int sourcePortalDistance = PortalGunData.sourcePortalDistance(stack);
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, ignored) -> new PortalGunMenu(
                            id, inventory, usedHand, menuTarget, sourcePortalDistance),
                    Component.translatable("container.rick_technology.portal_gun")), buffer -> {
                buffer.writeVarInt(usedHand.ordinal());
                buffer.writeInt(menuTarget.x());
                buffer.writeInt(menuTarget.y());
                buffer.writeInt(menuTarget.z());
                buffer.writeResourceLocation(menuTarget.dimension());
                buffer.writeBoolean(menuTarget.horizontal());
                buffer.writeVarInt(sourcePortalDistance);
            });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        String tooltipKey = "item.rick_technology." + tier.itemId() + ".tooltip.";
        tooltipComponents.add(Component.translatable(
                "tooltip.rick_technology.energy",
                EnergyFormat.compact(PortalGunData.energy(stack)),
                EnergyFormat.compact(tier.defaultEnergyCapacity())));
        tooltipComponents.add(Component.translatable(
                "tooltip.rick_technology.portal_uses." + tier.itemId(),
                PortalGunData.fluid(stack),
                tier.defaultFuelCapacity()));

        tooltipComponents.add(Component.translatable(tooltipKey + "profile"));
        tooltipComponents.add(Component.translatable(tooltipKey + "status"));
        if (tier == PortalGunTier.PROTOTYPE) {
            tooltipComponents.add(Component.translatable(tooltipKey + "range",
                    Component.translatable("format.rick_technology.gray", tier.defaultMaxRange())));
            tooltipComponents.add(Component.translatable(tooltipKey + "overload"));
        }
    }
}
