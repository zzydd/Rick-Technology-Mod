package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypoint;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Pure-logic unit test for the {@link PortalWaypoint} record.
 */
class PortalWaypointTest {

    @Test
    void recordAccessors() {
        UUID id = UUID.randomUUID();
        PortalWaypoint waypoint = new PortalWaypoint(
                id, "基地", 10, 64, -20, new ResourceLocation("minecraft:overworld"),
                false, 3, 1000L);
        assertEquals(id, waypoint.id());
        assertEquals("基地", waypoint.name());
        assertEquals(10, waypoint.x());
        assertEquals(64, waypoint.y());
        assertEquals(-20, waypoint.z());
        assertEquals(new ResourceLocation("minecraft:overworld"), waypoint.dimension());
        assertEquals(false, waypoint.horizontal());
        assertEquals(3, waypoint.color());
        assertEquals(1000L, waypoint.createdAt());
    }

    @Test
    void constants() {
        assertEquals(32, PortalWaypoint.MAX_NAME_LENGTH);
        assertEquals(16, PortalWaypoint.COLOR_COUNT);
    }

    @Test
    void equalityIsFieldBased() {
        PortalWaypoint a = new PortalWaypoint(UUID.randomUUID(), "A", 1, 2, 3,
                new ResourceLocation("minecraft:overworld"), false, 1, 1L);
        PortalWaypoint b = new PortalWaypoint(UUID.randomUUID(), "A", 1, 2, 3,
                new ResourceLocation("minecraft:overworld"), false, 1, 1L);
        assertNotEquals(a, b); // different ids
    }
}
