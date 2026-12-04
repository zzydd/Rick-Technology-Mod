package cn.zzydd.mcmod.rick_technology.item.gun;

import cn.zzydd.mcmod.rick_technology.menu.PortalGunMenu;
import cn.zzydd.mcmod.rick_technology.util.EnergyFormat;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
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
            PortalGunData.Target menuTarget = PortalGunData.target(stack, level.dimension().location());
            int sourcePortalDistance = PortalGunData.sourcePortalDistance(stack);
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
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
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents,
                                TooltipFlag tooltipFlag) {
        String tooltipKey = "item.rick_technology." + tier.itemId() + ".tooltip.";
        // Forge 1.20.1 translatable templates are split into independent fragments at every
        // %s, and section-sign styles do not cross fragment boundaries. The colour therefore
        // has to live inside each argument string, not in the template before the %s.
        String usesColour = tier == PortalGunTier.EVIL_MORTY ? "§6" : "§b";
        tooltipComponents.add(Component.translatable(
                "tooltip.rick_technology.energy",
                "§a" + EnergyFormat.compact(PortalGunData.energy(stack)),
                "§a" + EnergyFormat.compact(tier.defaultEnergyCapacity())));
        tooltipComponents.add(Component.translatable(
                "tooltip.rick_technology.portal_uses." + tier.itemId(),
                usesColour + PortalGunData.fluid(stack),
                usesColour + tier.defaultFuelCapacity()));

        tooltipComponents.add(Component.translatable(tooltipKey + "profile"));
        tooltipComponents.add(Component.translatable(tooltipKey + "status"));
        if (tier == PortalGunTier.PROTOTYPE) {
            tooltipComponents.add(Component.translatable(tooltipKey + "range",
                    "§7" + tier.defaultMaxRange()));
            tooltipComponents.add(Component.translatable(tooltipKey + "overload"));
        }
    }
}
