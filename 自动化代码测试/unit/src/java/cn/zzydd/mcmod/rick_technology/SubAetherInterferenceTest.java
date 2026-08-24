package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.world.SubAetherInterference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure-logic unit test for {@link SubAetherInterference.Strength#blocks}.
 * No Minecraft runtime required (only the enum's pure boolean logic).
 */
class SubAetherInterferenceTest {

    @Test
    void noneNeverBlocks() {
        assertFalse(SubAetherInterference.Strength.NONE.blocks(false));
        assertFalse(SubAetherInterference.Strength.NONE.blocks(true));
    }

    @Test
    void subAetherBlockedUnlessGunBypasses() {
        // Ordinary guns are blocked by Sub-Aether interference...
        assertTrue(SubAetherInterference.Strength.SUB_AETHER.blocks(false));
        // ...but Evil Morty (bypassesInterference=true) is not.
        assertFalse(SubAetherInterference.Strength.SUB_AETHER.blocks(true));
    }

    @Test
    void superAetherAlwaysBlocks() {
        assertTrue(SubAetherInterference.Strength.SUPER_AETHER.blocks(false));
        assertTrue(SubAetherInterference.Strength.SUPER_AETHER.blocks(true));
    }
}
