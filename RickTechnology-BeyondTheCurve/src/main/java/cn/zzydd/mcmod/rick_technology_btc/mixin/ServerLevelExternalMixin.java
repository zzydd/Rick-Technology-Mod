package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldContext;
import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelExternalMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;getWorldData()Lnet/minecraft/world/level/storage/WorldData;"))
    private WorldData rickTechnologyBtc$externalConstructionData(MinecraftServer server) {
        return ExternalWorldContext.worldData(server, server.getWorldData());
    }

    @Inject(method = "getSeed", at = @At("HEAD"), cancellable = true)
    private void rickTechnologyBtc$externalSeed(CallbackInfoReturnable<Long> cir) {
        // ChunkMap asks level.getSeed() from inside ServerLevel's constructor, before the
        // candidate external level can be installed in ExternalWorldManager.MOUNTS.
        Long seed = ExternalWorldContext.seed();
        if (seed == null) seed = ExternalWorldManager.externalSeed((ServerLevel)(Object)this);
        if (seed != null) cir.setReturnValue(seed);
    }
}
