package cn.zzydd.mcmod.rick_technology.block;

import cn.zzydd.mcmod.rick_technology.block.entity.AetherCrystalGeneratorBlockEntity;
import cn.zzydd.mcmod.rick_technology.registry.ModBlockEntities;
import cn.zzydd.mcmod.rick_technology.registry.ModDataComponents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import cn.zzydd.mcmod.rick_technology.util.EnergyFormat;

public final class AetherCrystalGeneratorBlock extends Block implements EntityBlock {
    public static final MapCodec<AetherCrystalGeneratorBlock> CODEC = simpleCodec(AetherCrystalGeneratorBlock::new);

    public AetherCrystalGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AetherCrystalGeneratorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBlockEntities.AETHER_CRYSTAL_GENERATOR.get()) return null;
        return (tickerLevel, pos, tickerState, blockEntity) -> AetherCrystalGeneratorBlockEntity.serverTick(
                tickerLevel, pos, tickerState, (AetherCrystalGeneratorBlockEntity) blockEntity);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof AetherCrystalGeneratorBlockEntity generator) {
            generator.recordUser(serverPlayer);
            serverPlayer.openMenu(generator, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        BlockEntity blockEntity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof AetherCrystalGeneratorBlockEntity generator
                && (generator.getEnergyStored() > 0 || generator.burnTimeRemaining() > 0)) {
            for (ItemStack drop : drops) {
                if (drop.is(asItem())) {
                    drop.set(ModDataComponents.GENERATOR_ENERGY.get(), generator.getEnergyStored());
                    drop.set(ModDataComponents.GENERATOR_FUEL_ENERGY.get(), generator.burnTimeRemaining());
                }
            }
        }
        return drops;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide
                && level.getBlockEntity(pos) instanceof AetherCrystalGeneratorBlockEntity generator) {
            generator.restoreStoredState(
                    stack.getOrDefault(ModDataComponents.GENERATOR_ENERGY.get(), 0),
                    stack.getOrDefault(ModDataComponents.GENERATOR_FUEL_ENERGY.get(), 0));
        }
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        int storedEnergy = stack.getOrDefault(ModDataComponents.GENERATOR_ENERGY.get(), 0);
        int fuelEnergy = stack.getOrDefault(ModDataComponents.GENERATOR_FUEL_ENERGY.get(), 0);
        if (storedEnergy <= 0 && fuelEnergy <= 0) {
            return;
        }

        tooltipComponents.add(Component.translatable(
                "tooltip.rick_technology.generator_energy",
                EnergyFormat.compact(storedEnergy),
                EnergyFormat.compact(AetherCrystalGeneratorBlockEntity.capacity())));
        tooltipComponents.add(Component.translatable(
                "tooltip.rick_technology.generator_fuel",
                EnergyFormat.compact(fuelEnergy),
                EnergyFormat.compact(AetherCrystalGeneratorBlockEntity.maxFuelEnergy())));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel && !state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof AetherCrystalGeneratorBlockEntity generator) {
            Containers.dropContents(level, pos, generator.asContainer());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
