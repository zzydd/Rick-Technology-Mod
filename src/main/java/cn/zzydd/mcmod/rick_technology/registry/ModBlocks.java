package cn.zzydd.mcmod.rick_technology.registry;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.block.SubAetherEmitterBlock;
import cn.zzydd.mcmod.rick_technology.block.AetherCrystalGeneratorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(RickPortalTechnology.MOD_ID);

    public static final DeferredBlock<SubAetherEmitterBlock> SUB_AETHER_EMITTER = BLOCKS.registerBlock(
            "sub_aether_emitter",
            SubAetherEmitterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(5.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 5)
    );

    public static final DeferredBlock<SubAetherEmitterBlock> SUPER_AETHER_EMITTER = BLOCKS.registerBlock(
            "super_aether_emitter",
            SubAetherEmitterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_MAGENTA)
                    .strength(6.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 8)
    );

    public static final DeferredBlock<AetherCrystalGeneratorBlock> AETHER_CRYSTAL_GENERATOR = BLOCKS.registerBlock(
            "aether_crystal_generator",
            AetherCrystalGeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(5.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 4)
    );

    public static final DeferredBlock<Block> AETHER_ORE = ore("aether_ore", MapColor.DEEPSLATE, 40.0F);
    public static final DeferredBlock<Block> SUB_AETHER_ORE = ore("sub_aether_ore", MapColor.DEEPSLATE, 50.0F);
    public static final DeferredBlock<Block> SUPER_AETHER_ORE = ore("super_aether_ore", MapColor.DEEPSLATE, 80.0F);

    private static DeferredBlock<Block> ore(String name, MapColor color, float destroyTime) {
        return BLOCKS.registerSimpleBlock(name, BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(destroyTime, 1200.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE));
    }

    private ModBlocks() {
    }
}
