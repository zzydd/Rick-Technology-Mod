package cn.zzydd.mcmod.rick_technology_btc.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FluidInteractionRegistry.class, remap = false)
abstract class FluidInteractionRegistryMixin {
    // Keep the matched reaction handled, but skip the obsidian write and its neighbor updates.
    @WrapWithCondition(method = "canInteract", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/fluids/FluidInteractionRegistry$FluidInteraction;interact("
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)V"))
    private static boolean rickTechnologyBtc$allowInteraction(FluidInteractionRegistry.FluidInteraction interaction,
            Level level, BlockPos pos, BlockPos neighbor, FluidState fluid) {
        if (!fluid.is(Fluids.LAVA)) return true;
        if (Math.max(Math.abs((long)pos.getX()), Math.abs((long)pos.getZ())) < 2_000_000_000L) return true;
        return level.getFluidState(neighbor).getFluidType() != NeoForgeMod.WATER_TYPE.value();
    }
}
