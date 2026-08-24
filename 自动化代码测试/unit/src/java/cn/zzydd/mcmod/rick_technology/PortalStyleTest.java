package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.portal.PortalStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pure-logic unit test for {@link PortalStyle} tier mapping. No Minecraft runtime required.
 */
class PortalStyleTest {

    @Test
    void tierMapping() {
        assertEquals(PortalStyle.BLUE, PortalStyle.fromTier(PortalGunTier.PROTOTYPE));
        assertEquals(PortalStyle.GREEN, PortalStyle.fromTier(PortalGunTier.RICK));
        assertEquals(PortalStyle.YELLOW, PortalStyle.fromTier(PortalGunTier.EVIL_MORTY));
    }

    @Test
    void styleColors() {
        assertEquals(0x59E8F7, PortalStyle.BLUE.color());
        assertEquals(0x82F044, PortalStyle.GREEN.color());
        assertEquals(0xFFD75A, PortalStyle.YELLOW.color());
    }
}
