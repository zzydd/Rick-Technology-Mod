package cn.zzydd.mcmod.rick_technology.item.gun;

import cn.zzydd.mcmod.rick_technology.util.NbtKeys;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * ItemStack state for the portal guns. The 1.21.1 build stored this in Data
 * Components; Forge 1.20.1 has no component system, so the same values live in
 * the stack NBT under the mod namespace. Reads never create a tag compound on
 * a stack that has none.
 */
public final class PortalGunData {
    public static int defaultSourcePortalDistance() {
        return cn.zzydd.mcmod.rick_technology.config.ServerConfig.portalOpenDistance();
    }

    public static int minSourcePortalDistance() {
        return 1;
    }

    public static int maxSourcePortalDistance() {
        return cn.zzydd.mcmod.rick_technology.config.ServerConfig.maxPortalOpenDistance();
    }

    public static int energy(ItemStack stack) {
        return tag(stack).getInt(NbtKeys.GUN_ENERGY);
    }

    public static void setEnergy(ItemStack stack, int value, PortalGunTier tier) {
        stack.getOrCreateTag().putInt(NbtKeys.GUN_ENERGY, Math.max(0, Math.min(value, tier.defaultEnergyCapacity())));
    }

    public static int fluid(ItemStack stack) {
        return tag(stack).getInt(NbtKeys.GUN_PORTAL_FLUID);
    }

    public static void setFluid(ItemStack stack, int value, PortalGunTier tier) {
        stack.getOrCreateTag().putInt(NbtKeys.GUN_PORTAL_FLUID, Math.max(0, Math.min(value, tier.defaultFuelCapacity())));
    }

    public static boolean hasTarget(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag.contains(NbtKeys.GUN_TARGET_DIMENSION) && !tag.getString(NbtKeys.GUN_TARGET_DIMENSION).isEmpty();
    }

    public static Target target(ItemStack stack, ResourceLocation fallbackDimension) {
        CompoundTag tag = tag(stack);
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString(NbtKeys.GUN_TARGET_DIMENSION));
        if (dimension == null || dimension.getPath().isEmpty()) dimension = fallbackDimension;
        return new Target(
                tag.getInt(NbtKeys.GUN_TARGET_X),
                tag.contains(NbtKeys.GUN_TARGET_Y) ? tag.getInt(NbtKeys.GUN_TARGET_Y) : 64,
                tag.getInt(NbtKeys.GUN_TARGET_Z),
                dimension,
                tag.getInt(NbtKeys.GUN_TERMINAL_HORIZONTAL) != 0
        );
    }

    public static void setTarget(ItemStack stack, Target target) {
        stack.getOrCreateTag().putInt(NbtKeys.GUN_TARGET_X, target.x());
        stack.getOrCreateTag().putInt(NbtKeys.GUN_TARGET_Y, target.y());
        stack.getOrCreateTag().putInt(NbtKeys.GUN_TARGET_Z, target.z());
        stack.getOrCreateTag().putString(NbtKeys.GUN_TARGET_DIMENSION, target.dimension().toString());
        stack.getOrCreateTag().putInt(NbtKeys.GUN_TERMINAL_HORIZONTAL, target.horizontal() ? 1 : 0);
    }

    public static int sourcePortalDistance(ItemStack stack) {
        int distance = tag(stack).getInt(NbtKeys.GUN_SOURCE_PORTAL_DISTANCE);
        if (distance < minSourcePortalDistance()) distance = defaultSourcePortalDistance();
        return Math.min(distance, maxSourcePortalDistance());
    }

    public static void setSourcePortalDistance(ItemStack stack, int distance) {
        stack.getOrCreateTag().putInt(NbtKeys.GUN_SOURCE_PORTAL_DISTANCE,
                Math.max(minSourcePortalDistance(), Math.min(distance, maxSourcePortalDistance())));
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getTag() != null ? stack.getTag() : new CompoundTag();
    }

    public record Target(int x, int y, int z, ResourceLocation dimension, boolean horizontal) {
    }

    private PortalGunData() {
    }
}
