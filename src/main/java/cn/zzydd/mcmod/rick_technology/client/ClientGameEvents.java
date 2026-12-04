package cn.zzydd.mcmod.rick_technology.client;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.network.FirePortalPayload;
import cn.zzydd.mcmod.rick_technology.network.ClosePortalPayload;
import cn.zzydd.mcmod.rick_technology.network.ModNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RickPortalTechnology.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
    public static final KeyMapping CLOSE_PORTALS = new KeyMapping(
            "key.rick_technology.close_portals", InputConstants.Type.KEYSYM,
            org.lwjgl.glfw.GLFW.GLFW_KEY_X, "key.categories.rick_technology");
    public static final KeyMapping RANDOM_PORTAL_TARGET = new KeyMapping(
            "key.rick_technology.random_portal_target", InputConstants.Type.KEYSYM,
            org.lwjgl.glfw.GLFW.GLFW_KEY_R, "key.categories.rick_technology");
    public static final KeyMapping CONFIRM_PORTAL_TARGET = new KeyMapping(
            "key.rick_technology.confirm_portal_target", InputConstants.Type.KEYSYM,
            org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, "key.categories.rick_technology");

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !(player.getMainHandItem().getItem() instanceof PortalGunItem)) return;
        event.setCanceled(true);
        event.setSwingHand(true);
        ModNetworking.channel().sendToServer(new FirePortalPayload(InteractionHand.MAIN_HAND));
    }

    @SubscribeEvent
    public static void onPortalStatus(ClientChatReceivedEvent.System event) {
        if (!CLOSE_PORTALS.isDown() || !event.isOverlay()
                || !(event.getMessage().getContents() instanceof TranslatableContents text)) return;
        if (text.getKey().equals("message.rick_technology.portal_opened")
                || text.getKey().equals("message.rick_technology.portal_opened_generating")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (CLOSE_PORTALS.consumeClick()) {
            if (Minecraft.getInstance().player != null) {
                ModNetworking.channel().sendToServer(new ClosePortalPayload());
            }
        }
    }

    private ClientGameEvents() {
    }
}
