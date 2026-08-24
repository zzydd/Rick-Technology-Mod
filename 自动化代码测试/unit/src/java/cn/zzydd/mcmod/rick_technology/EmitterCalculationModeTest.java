package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.config.EmitterCalculationMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure-logic unit test for {@link EmitterCalculationMode}. No Minecraft runtime required.
 */
class EmitterCalculationModeTest {

    @Test
    void enumValues() {
        assertEquals(2, EmitterCalculationMode.values().length);
        assertTrue(EmitterCalculationMode.valueOf("MULTIPLE") == EmitterCalculationMode.MULTIPLE);
        assertTrue(EmitterCalculationMode.valueOf("EXPONENT") == EmitterCalculationMode.EXPONENT);
    }

    @Test
    void modeNameLowercaseUsedByConfig() {
        // The TOML config stores the mode as its enum name; both must round-trip.
        assertEquals("MULTIPLE", EmitterCalculationMode.MULTIPLE.name());
        assertEquals("EXPONENT", EmitterCalculationMode.EXPONENT.name());
    }
}
