package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.network.BtcNetworking;
import cn.zzydd.mcmod.rick_technology_btc.network.EmergencyReturnPayload;
import cn.zzydd.mcmod.rick_technology_btc.network.OpenExternalInventoryPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = RickTechnologyBeyondTheCurve.MOD_ID, value = Dist.CLIENT)
public final class BtcClientEvents {
    public static final KeyMapping EMERGENCY_RETURN = new KeyMapping(
            "key.rick_technology_btc.emergency_return", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F4, "key.categories.rick_technology_btc");
    public static final KeyMapping EXTERNAL_INVENTORY = new KeyMapping(
            "key.rick_technology_btc.external_inventory", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O, "key.categories.rick_technology_btc");

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (EMERGENCY_RETURN.consumeClick()) {
            if (Minecraft.getInstance().player != null) {
                BtcNetworking.channel().sendToServer(new EmergencyReturnPayload());
            }
        }
        while (EXTERNAL_INVENTORY.consumeClick()) {
            if (Minecraft.getInstance().player != null)
                BtcNetworking.channel().sendToServer(new OpenExternalInventoryPayload());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ExternalSaveClientState.clear();
    }

    private BtcClientEvents() {
    }
}
