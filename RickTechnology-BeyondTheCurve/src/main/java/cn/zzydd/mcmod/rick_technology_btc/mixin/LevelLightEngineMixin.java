package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.world.LightChunkLookup;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLightEngine.class)
abstract class LevelLightEngineMixin implements LightChunkLookup.Access {
    @Unique private LightChunkLookup rickTechnologyBtc$lightChunks;

    @Override
    public LightChunkLookup rickTechnologyBtc$getLightChunks() {
        return rickTechnologyBtc$lightChunks;
    }

    // 在创建方块光和天光引擎前，给两者及其存储层共用同一个区块查询入口。
    @ModifyVariable(method = "<init>", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/LightChunkGetter;getLevel()Lnet/minecraft/world/level/BlockGetter;",
            shift = At.Shift.AFTER))
    private LightChunkGetter rickTechnologyBtc$wrapLightSource(LightChunkGetter source) {
        rickTechnologyBtc$lightChunks = new LightChunkLookup(source);
        return rickTechnologyBtc$lightChunks;
    }

    @Inject(method = "setLightEnabled", at = @At("HEAD"))
    private void rickTechnologyBtc$lightColumn(ChunkPos pos, boolean enabled, CallbackInfo ci) {
        rickTechnologyBtc$lightChunks.setEnabled(pos, enabled);
    }

    @Inject(method = "propagateLightSources", at = @At("HEAD"))
    private void rickTechnologyBtc$newLightColumn(ChunkPos pos, CallbackInfo ci) {
        rickTechnologyBtc$lightChunks.setEnabled(pos, true);
    }
}
