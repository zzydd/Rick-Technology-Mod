package cn.zzydd.mcmod.rick_technology.portal;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Authoritative list of portal entities that are allowed to own persistent chunk tickets.
 * The one-time bootstrap preserves tickets created by builds from before this ledger existed.
 */
public final class PortalTicketLedger extends SavedData {
    private static final String DATA_NAME = "rick_technology_portal_ticket_ledger";
    private static final Factory<PortalTicketLedger> FACTORY = new Factory<>(
            PortalTicketLedger::new, PortalTicketLedger::load, DataFixTypes.LEVEL);

    private final Set<UUID> owners = new LinkedHashSet<>();
    private boolean initialized;

    public static PortalTicketLedger get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static void validateLoadedTickets(ServerLevel level, TicketHelper helper) {
        PortalTicketLedger ledger = get(level);
        if (!ledger.initialized) {
            ledger.owners.addAll(helper.getEntityTickets().keySet());
            ledger.initialized = true;
            ledger.setDirty();
        }
        for (var entry : helper.getEntityTickets().entrySet()) {
            UUID owner = entry.getKey();
            if (!ledger.owners.contains(owner)) helper.removeAllTickets(owner);
            else ModChunkTickets.queueValidation(level, owner, entry.getValue());
        }
    }

    public void add(UUID owner) {
        initialized = true;
        if (owners.add(owner)) setDirty();
    }

    public void remove(UUID owner) {
        if (owners.remove(owner)) setDirty();
    }

    private static PortalTicketLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        PortalTicketLedger ledger = new PortalTicketLedger();
        ledger.initialized = tag.getBoolean("Initialized");
        ListTag list = tag.getList("Owners", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            try {
                ledger.owners.add(UUID.fromString(list.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("Initialized", initialized);
        ListTag list = new ListTag();
        for (UUID owner : owners) list.add(StringTag.valueOf(owner.toString()));
        tag.put("Owners", list);
        return tag;
    }
}
