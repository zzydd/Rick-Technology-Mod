package cn.zzydd.mcmod.rick_technology_btc.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidInteractionRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = FluidInteractionRegistry.class, remap = false)
abstract class FluidInteractionRegistryMixin {
    // Keep the matched reaction handled, but skip the obsidian write and its neighbor updates.
    @Redirect(method = "canInteract", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/FluidInteractionRegistry$FluidInteraction;interact("
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)V"))
    private static void rickTechnologyBtc$interact(FluidInteractionRegistry.FluidInteraction interaction,
            Level level, BlockPos pos, BlockPos neighbor, FluidState fluid) {
        if (fluid.is(Fluids.LAVA)
                && Math.max(Math.abs((long)pos.getX()), Math.abs((long)pos.getZ())) >= 2_000_000_000L
                && level.getFluidState(neighbor).getFluidType() == ForgeMod.WATER_TYPE.get()) return;
        interaction.interact(level, pos, neighbor, fluid);
    }
}
