package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.util.EnergyFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pure-logic unit test for {@link EnergyFormat}. No Minecraft runtime required.
 */
class EnergyFormatTest {

    @Test
    void plainValuesStayUntouched() {
        assertEquals("0", EnergyFormat.compact(0));
        assertEquals("999", EnergyFormat.compact(999));
    }

    @Test
    void thousandsUseKiloSuffix() {
        assertEquals("1.00 K", EnergyFormat.compact(1_000));
        assertEquals("10.50 K", EnergyFormat.compact(10_500));
        assertEquals("999.99 K", EnergyFormat.compact(999_990));
    }

    @Test
    void millionsUseMegaSuffix() {
        assertEquals("1.00 M", EnergyFormat.compact(1_000_000));
        assertEquals("2.00 M", EnergyFormat.compact(2_000_000));
        assertEquals("500.00 M", EnergyFormat.compact(500_000_000));
    }

    @Test
    void billionsUseGigaSuffix() {
        assertEquals("1.00 G", EnergyFormat.compact(1_000_000_000L));
        assertEquals("100.00 G", EnergyFormat.compact(100_000_000_000L));
    }

    @Test
    void negativeValuesUseAbsoluteMagnitude() {
        assertEquals("-1.00 K", EnergyFormat.compact(-1_000));
        assertEquals("-1.00 M", EnergyFormat.compact(-1_000_000));
    }

    @Test
    void gunDefaultsRenderConsistently() {
        // Blue gun: 10,000 FE capacity -> "10.00 K"
        assertEquals("10.00 K", EnergyFormat.compact(10_000));
        // Green gun: 500,000 FE capacity -> "500.00 K"
        assertEquals("500.00 K", EnergyFormat.compact(500_000));
        // Gold gun: 1,000,000 FE capacity -> "1.00 M"
        assertEquals("1.00 M", EnergyFormat.compact(1_000_000));
    }
}
