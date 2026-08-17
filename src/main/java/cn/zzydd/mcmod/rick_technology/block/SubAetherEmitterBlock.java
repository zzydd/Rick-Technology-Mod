package cn.zzydd.mcmod.rick_technology.block;

import cn.zzydd.mcmod.rick_technology.block.entity.SubAetherEmitterBlockEntity;
import cn.zzydd.mcmod.rick_technology.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class SubAetherEmitterBlock extends Block implements EntityBlock {
    public static final MapCodec<SubAetherEmitterBlock> CODEC = simpleCodec(SubAetherEmitterBlock::new);

    public SubAetherEmitterBlock(Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SubAetherEmitterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBlockEntities.SUB_AETHER_EMITTER.get()) return null;
        return (tickerLevel, pos, tickerState, blockEntity) ->
                SubAetherEmitterBlockEntity.serverTick(tickerLevel, pos, tickerState, (SubAetherEmitterBlockEntity) blockEntity);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof SubAetherEmitterBlockEntity emitter) {
            serverPlayer.openMenu(emitter, buffer -> {
                buffer.writeBlockPos(pos);
                buffer.writeVarInt(emitter.radius());
                buffer.writeVarInt(emitter.redstoneMode().ordinal());
                buffer.writeVarInt(emitter.tier().ordinal());
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
