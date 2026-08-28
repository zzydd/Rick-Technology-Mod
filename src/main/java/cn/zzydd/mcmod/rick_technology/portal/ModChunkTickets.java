package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;
import net.neoforged.neoforge.common.world.chunk.TicketSet;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = RickPortalTechnology.MOD_ID)
public final class ModChunkTickets {
    private static final long VALIDATION_GRACE_TICKS = 200L;
    private static final Map<ServerLevel, Map<UUID, PendingTicketValidation>> PENDING_VALIDATION =
            new IdentityHashMap<>();
    public static final TicketController PORTALS = new TicketController(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "portal_endpoints"),
            PortalTicketLedger::validateLoadedTickets);
    public static final TicketController PORTAL_PREPARATION = new TicketController(
            ResourceLocation.fromNamespaceAndPath(RickPortalTechnology.MOD_ID, "portal_preparation"),
            ModChunkTickets::discardLoadedPreparationTickets);

    public static void register(RegisterTicketControllersEvent event) {
        event.register(PORTALS);
        event.register(PORTAL_PREPARATION);
    }

    static boolean acquirePreparationTickets(ServerLevel level, UUID owner, Collection<ChunkPos> chunks) {
        Set<ChunkPos> acquired = new LinkedHashSet<>();
        try {
            for (ChunkPos chunk : chunks) {
                if (!PORTAL_PREPARATION.forceChunk(level, owner, chunk.x, chunk.z, true, false)) {
                    releasePreparationTickets(level, owner, acquired);
                    return false;
                }
                acquired.add(chunk);
            }
            return true;
        } catch (RuntimeException error) {
            releasePreparationTickets(level, owner, acquired);
            throw error;
        }
    }

    static void releasePreparationTickets(ServerLevel level, UUID owner, Collection<ChunkPos> chunks) {
        for (ChunkPos chunk : chunks) {
            PORTAL_PREPARATION.forceChunk(level, owner, chunk.x, chunk.z, false, false);
        }
    }

    /** Preparation tickets are temporary and must never survive a server restart. */
    private static void discardLoadedPreparationTickets(ServerLevel level, TicketHelper tickets) {
        for (UUID owner : tickets.getEntityTickets().keySet()) {
            tickets.removeAllTickets(owner);
        }
    }

    static void queueValidation(ServerLevel level, UUID owner, TicketSet tickets) {
        Set<Long> ticking = new LinkedHashSet<>();
        tickets.ticking().forEach((long chunk) -> ticking.add(chunk));
        Set<Long> nonTicking = new LinkedHashSet<>();
        tickets.nonTicking().forEach((long chunk) -> nonTicking.add(chunk));
        PENDING_VALIDATION.computeIfAbsent(level, ignored -> new HashMap<>())
                .put(owner, new PendingTicketValidation(
                        ticking, nonTicking, level.getGameTime() + VALIDATION_GRACE_TICKS));
    }

    static void confirmPortalLoaded(ServerLevel level, UUID owner) {
        Map<UUID, PendingTicketValidation> pending = PENDING_VALIDATION.get(level);
        if (pending == null) return;
        pending.remove(owner);
        if (pending.isEmpty()) PENDING_VALIDATION.remove(level);
    }

    @SubscribeEvent
    public static void afterLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Map<UUID, PendingTicketValidation> pending = PENDING_VALIDATION.get(level);
        if (pending == null || pending.isEmpty()) return;
        long now = level.getGameTime();
        var iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            PendingTicketValidation validation = entry.getValue();
            if (now < validation.deadline()) continue;
            UUID owner = entry.getKey();
            for (long chunk : validation.tickingChunks()) {
                PORTALS.forceChunk(level, owner, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false, true);
            }
            for (long chunk : validation.nonTickingChunks()) {
                PORTALS.forceChunk(level, owner, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false, false);
            }
            PortalTicketLedger.get(level).remove(owner);
            iterator.remove();
        }
        if (pending.isEmpty()) PENDING_VALIDATION.remove(level);
    }

    static void clearServer(net.minecraft.server.MinecraftServer server) {
        PENDING_VALIDATION.keySet().removeIf(level -> level.getServer() == server);
    }

    private record PendingTicketValidation(Set<Long> tickingChunks, Set<Long> nonTickingChunks,
                                           long deadline) {
    }

    private ModChunkTickets() {
    }
}
