package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.waypoint.WaypointSortMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pure-logic unit test for {@link WaypointSortMode}. No Minecraft runtime required.
 */
class WaypointSortModeTest {

    @Test
    void enumValues() {
        assertEquals(3, WaypointSortMode.values().length);
        assertEquals(WaypointSortMode.CUSTOM, WaypointSortMode.valueOf("CUSTOM"));
        assertEquals(WaypointSortMode.NAME, WaypointSortMode.valueOf("NAME"));
        assertEquals(WaypointSortMode.TIME, WaypointSortMode.valueOf("TIME"));
    }

    @Test
    void byIdMapsValidIds() {
        assertEquals(WaypointSortMode.CUSTOM, WaypointSortMode.byId(0));
        assertEquals(WaypointSortMode.NAME, WaypointSortMode.byId(1));
        assertEquals(WaypointSortMode.TIME, WaypointSortMode.byId(2));
    }

    @Test
    void byIdClampsOutOfRange() {
        assertEquals(WaypointSortMode.CUSTOM, WaypointSortMode.byId(-5));
        assertEquals(WaypointSortMode.TIME, WaypointSortMode.byId(99));
    }
}
