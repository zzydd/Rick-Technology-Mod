package cn.zzydd.mcmod.rick_technology;

import cn.zzydd.mcmod.rick_technology.history.PortalHistoryEntry;
import cn.zzydd.mcmod.rick_technology.portal.PortalStyle;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Pure-logic unit test for the {@link PortalHistoryEntry} record. Only
 * Minecraft's {@link ResourceLocation} (a plain string parser) is touched.
 */
class PortalHistoryEntryTest {

    @Test
    void recordAccessors() {
        UUID id = UUID.randomUUID();
        PortalHistoryEntry.Endpoint source = new PortalHistoryEntry.Endpoint(
                1, 64, 2, new ResourceLocation("minecraft:overworld"), false);
        PortalHistoryEntry.Endpoint destination = new PortalHistoryEntry.Endpoint(
                100, 64, 200, new ResourceLocation("minecraft:the_nether"), true);
        long createdAt = 123456789L;
        PortalHistoryEntry entry = new PortalHistoryEntry(id, source, destination, PortalStyle.GREEN, createdAt);

        assertEquals(id, entry.id());
        assertEquals(source, entry.source());
        assertEquals(destination, entry.destination());
        assertEquals(PortalStyle.GREEN, entry.style());
        assertEquals(createdAt, entry.createdAt());
    }

    @Test
    void endpointHorizontalFlag() {
        PortalHistoryEntry.Endpoint vertical = new PortalHistoryEntry.Endpoint(
                0, 0, 0, new ResourceLocation("minecraft:overworld"), false);
        PortalHistoryEntry.Endpoint horizontal = new PortalHistoryEntry.Endpoint(
                0, 0, 0, new ResourceLocation("minecraft:overworld"), true);
        assertEquals(false, vertical.horizontal());
        assertEquals(true, horizontal.horizontal());
        assertNotEquals(vertical, horizontal);
    }
}
