package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.config.PortalClosingDamageMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test for {@link PortalClosingDamageMode#canSever} boundary behaviour.
 * Minecraft entity instances cannot be created in a plain JVM (their class
 * initialisation needs a game runtime), so the player/non-player branches of
 * NORMAL are covered by the GameTest severanceKillsOnClose scenario instead.
 * Here we assert the branches that do not dereference the entity:
 * - OFF returns false for everything (null is never touched),
 * - MAX returns true for everything (null is never touched),
 * - NORMAL treats a null entity as a non-player (true).
 */
class PortalClosingDamageModeTest {

    @Test
    void offNeverSevers() {
        assertFalse(PortalClosingDamageMode.OFF.canSever(null));
    }

    @Test
    void maxAlwaysSevers() {
        assertTrue(PortalClosingDamageMode.MAX.canSever(null));
    }

    @Test
    void normalTreatsNullAsNonPlayer() {
        // null instanceof ServerPlayer is false -> !(false) -> true
        assertTrue(PortalClosingDamageMode.NORMAL.canSever(null));
    }

    @Test
    void enumValues() {
        assertTrue(PortalClosingDamageMode.values().length == 3);
        assertTrue(PortalClosingDamageMode.valueOf("OFF") == PortalClosingDamageMode.OFF);
        assertTrue(PortalClosingDamageMode.valueOf("NORMAL") == PortalClosingDamageMode.NORMAL);
        assertTrue(PortalClosingDamageMode.valueOf("MAX") == PortalClosingDamageMode.MAX);
    }
}
