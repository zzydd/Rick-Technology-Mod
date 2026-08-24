package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.network.ClosePortalPayload;
import cn.zzydd.mcmod.rick_technology.network.EmitterSettingsAppliedPayload;
import cn.zzydd.mcmod.rick_technology.network.FirePortalPayload;
import cn.zzydd.mcmod.rick_technology.network.MenuOpenDataPayload;
import cn.zzydd.mcmod.rick_technology.network.PortalHistoryListRequestPayload;
import cn.zzydd.mcmod.rick_technology.network.RandomPortalTargetPayload;
import cn.zzydd.mcmod.rick_technology.network.SetEmitterRadiusPayload;
import cn.zzydd.mcmod.rick_technology.network.SetPortalTargetPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Round-trip encode/decode tests for the core network payloads. Uses only
 * Netty buffers and Minecraft's FriendlyByteBuf (no game runtime).
 */
class PayloadCodecTest {

    private static final ResourceLocation OVERWORLD = new ResourceLocation("minecraft:overworld");

    @Test
    void setPortalTargetRoundTrip() {
        SetPortalTargetPayload payload = new SetPortalTargetPayload(
                InteractionHand.MAIN_HAND, 123, 64, -456, OVERWORLD, true, 12);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SetPortalTargetPayload.encode(payload, buf);
        assertEquals(payload, SetPortalTargetPayload.decode(buf));
    }

    @Test
    void firePortalRoundTrip() {
        FirePortalPayload payload = new FirePortalPayload(InteractionHand.OFF_HAND);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        FirePortalPayload.encode(payload, buf);
        assertEquals(payload, FirePortalPayload.decode(buf));
    }

    @Test
    void setEmitterRadiusRoundTrip() {
        SetEmitterRadiusPayload payload = new SetEmitterRadiusPayload(new BlockPos(10, 20, 30), 64, 2);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SetEmitterRadiusPayload.encode(payload, buf);
        assertEquals(payload, SetEmitterRadiusPayload.decode(buf));
    }

    @Test
    void emitterSettingsAppliedRoundTrip() {
        EmitterSettingsAppliedPayload payload = new EmitterSettingsAppliedPayload(new BlockPos(1, 2, 3), 1000, 1);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        EmitterSettingsAppliedPayload.encode(payload, buf);
        assertEquals(payload, EmitterSettingsAppliedPayload.decode(buf));
    }

    @Test
    void menuOpenDataRoundTrip() {
        MenuOpenDataPayload payload = new MenuOpenDataPayload(1, new BlockPos(5, 6, 7), 2, 128, 0);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        MenuOpenDataPayload.encode(payload, buf);
        assertEquals(payload, MenuOpenDataPayload.decode(buf));
    }

    @Test
    void closePortalRoundTrip() {
        ClosePortalPayload payload = new ClosePortalPayload();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClosePortalPayload.encode(payload, buf);
        assertEquals(payload, ClosePortalPayload.decode(buf));
    }

    @Test
    void randomPortalTargetRoundTrip() {
        RandomPortalTargetPayload payload = new RandomPortalTargetPayload(
                InteractionHand.MAIN_HAND, OVERWORLD, 1000, 64, -2000);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        RandomPortalTargetPayload.encode(payload, buf);
        assertEquals(payload, RandomPortalTargetPayload.decode(buf));
    }

    @Test
    void portalHistoryListRequestRoundTrip() {
        PortalHistoryListRequestPayload payload = new PortalHistoryListRequestPayload(InteractionHand.MAIN_HAND);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PortalHistoryListRequestPayload.encode(payload, buf);
        assertEquals(payload, PortalHistoryListRequestPayload.decode(buf));
    }
}
