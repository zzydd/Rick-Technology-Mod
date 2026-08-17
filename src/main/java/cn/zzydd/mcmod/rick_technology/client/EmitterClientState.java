package cn.zzydd.mcmod.rick_technology.client;

import cn.zzydd.mcmod.rick_technology.client.screen.SubAetherEmitterScreen;
import cn.zzydd.mcmod.rick_technology.network.EmitterSettingsAppliedPayload;
import net.minecraft.client.Minecraft;

public final class EmitterClientState {
    public static void receive(EmitterSettingsAppliedPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SubAetherEmitterScreen screen
                && screen.getMenu().pos().equals(payload.pos())) {
            screen.acceptServerSettings(payload.radius(), payload.redstoneMode());
        }
    }

    private EmitterClientState() {
    }
}
