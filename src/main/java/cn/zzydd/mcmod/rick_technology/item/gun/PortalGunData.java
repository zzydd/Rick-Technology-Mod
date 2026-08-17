package cn.zzydd.mcmod.rick_technology.item.gun;

import cn.zzydd.mcmod.rick_technology.registry.ModDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class PortalGunData {
    public static final int DEFAULT_SOURCE_PORTAL_DISTANCE = 5;
    public static final int MIN_SOURCE_PORTAL_DISTANCE = 1;
    public static final int MAX_SOURCE_PORTAL_DISTANCE = 32;

    public static int energy(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ENERGY.get(), 0);
    }

    public static void setEnergy(ItemStack stack, int value, PortalGunTier tier) {
        stack.set(ModDataComponents.ENERGY.get(), Math.clamp(value, 0, tier.defaultEnergyCapacity()));
    }

    public static int fluid(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.PORTAL_FLUID.get(), 0);
    }

    public static void setFluid(ItemStack stack, int value, PortalGunTier tier) {
        stack.set(ModDataComponents.PORTAL_FLUID.get(), Math.clamp(value, 0, tier.defaultFuelCapacity()));
    }

    public static boolean hasTarget(ItemStack stack) {
        return stack.has(ModDataComponents.TARGET_DIMENSION.get());
    }

    public static Target target(ItemStack stack, ResourceLocation fallbackDimension) {
        ResourceLocation dimension = ResourceLocation.tryParse(
                stack.getOrDefault(ModDataComponents.TARGET_DIMENSION.get(), fallbackDimension.toString()));
        if (dimension == null) dimension = fallbackDimension;
        return new Target(
                stack.getOrDefault(ModDataComponents.TARGET_X.get(), 0),
                stack.getOrDefault(ModDataComponents.TARGET_Y.get(), 64),
                stack.getOrDefault(ModDataComponents.TARGET_Z.get(), 0),
                dimension,
                stack.getOrDefault(ModDataComponents.TERMINAL_HORIZONTAL.get(), 0) != 0
        );
    }

    public static void setTarget(ItemStack stack, Target target) {
        stack.set(ModDataComponents.TARGET_X.get(), target.x());
        stack.set(ModDataComponents.TARGET_Y.get(), target.y());
        stack.set(ModDataComponents.TARGET_Z.get(), target.z());
        stack.set(ModDataComponents.TARGET_DIMENSION.get(), target.dimension().toString());
        stack.set(ModDataComponents.TERMINAL_HORIZONTAL.get(), target.horizontal() ? 1 : 0);
    }

    public static int sourcePortalDistance(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModDataComponents.SOURCE_PORTAL_DISTANCE.get(),
                        DEFAULT_SOURCE_PORTAL_DISTANCE),
                MIN_SOURCE_PORTAL_DISTANCE, MAX_SOURCE_PORTAL_DISTANCE);
    }

    public static void setSourcePortalDistance(ItemStack stack, int distance) {
        stack.set(ModDataComponents.SOURCE_PORTAL_DISTANCE.get(), Math.clamp(distance,
                MIN_SOURCE_PORTAL_DISTANCE, MAX_SOURCE_PORTAL_DISTANCE));
    }

    public record Target(int x, int y, int z, ResourceLocation dimension, boolean horizontal) {
    }

    private PortalGunData() {
    }
}
