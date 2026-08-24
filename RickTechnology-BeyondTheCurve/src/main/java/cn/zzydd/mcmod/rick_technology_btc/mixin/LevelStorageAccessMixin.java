package cn.zzydd.mcmod.rick_technology_btc.mixin;

import cn.zzydd.mcmod.rick_technology_btc.external.ExternalWorldManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelStorageAccessMixin {
    @Inject(method = "getDimensionPath", at = @At("RETURN"), cancellable = true)
    private void rickTechnologyBtc$redirectExternalDimension(ResourceKey<Level> dimension,
                                                              CallbackInfoReturnable<Path> cir) {
        cir.setReturnValue(ExternalWorldManager.redirectDimensionPath(
                (LevelStorageSource.LevelStorageAccess)(Object)this, dimension, cir.getReturnValue()));
    }
}
