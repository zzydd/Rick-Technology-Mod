package cn.zzydd.mcmod.rick_technology_btc.mixin.client;

import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeServerLoadGuard;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(IntegratedServer.class)
interface IntegratedServerMixin extends ExtremeServerLoadGuard.PauseState {
    @Override
    @Accessor("paused")
    boolean rickTechnologyBtc$isPaused();
}
