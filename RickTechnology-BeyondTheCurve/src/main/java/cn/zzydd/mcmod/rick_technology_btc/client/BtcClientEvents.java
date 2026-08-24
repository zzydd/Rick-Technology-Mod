package cn.zzydd.mcmod.rick_technology_btc.client;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.network.EmergencyReturnPayload;
import cn.zzydd.mcmod.rick_technology_btc.network.OpenExternalInventoryPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = RickTechnologyBeyondTheCurve.MOD_ID, value = Dist.CLIENT)
public final class BtcClientEvents {
    public static final KeyMapping EMERGENCY_RETURN = new KeyMapping(
            "key.rick_technology_btc.emergency_return", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F4, "key.categories.rick_technology_btc");
    public static final KeyMapping EXTERNAL_INVENTORY = new KeyMapping(
            "key.rick_technology_btc.external_inventory", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O, "key.categories.rick_technology_btc");

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(EMERGENCY_RETURN);
        event.register(EXTERNAL_INVENTORY);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (EMERGENCY_RETURN.consumeClick()) {
            if (Minecraft.getInstance().player != null) {
                PacketDistributor.sendToServer(new EmergencyReturnPayload());
            }
        }
        while (EXTERNAL_INVENTORY.consumeClick()) {
            if (Minecraft.getInstance().player != null)
                PacketDistributor.sendToServer(new OpenExternalInventoryPayload());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ExternalSaveClientState.clear();
    }

    private BtcClientEvents() {
    }
}
