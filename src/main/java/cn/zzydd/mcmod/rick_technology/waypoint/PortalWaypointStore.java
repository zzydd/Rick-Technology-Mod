package cn.zzydd.mcmod.rick_technology.waypoint;

import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PortalWaypointStore {
    private static final String ROOT_KEY = "rick_technology:portal_waypoints";
    private static final String ENTRIES_KEY = "entries";

    public static List<PortalWaypoint> get(ServerPlayer player) {
        List<PortalWaypoint> result = new ArrayList<>();
        CompoundTag data = player.getPersistentData().getCompound(ROOT_KEY);
        ListTag entries = data.getList(ENTRIES_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("dimension"));
            if (!entry.hasUUID("id") || dimension == null) continue;
            result.add(new PortalWaypoint(entry.getUUID("id"), entry.getString("name"),
                    entry.getInt("x"), entry.getInt("y"), entry.getInt("z"), dimension,
                    entry.getBoolean("horizontal"), Math.max(0, Math.min(entry.getInt("color"), 15)),
                    entry.getLong("created_at")));
        }
        return result;
    }

    public static boolean create(ServerPlayer player, String name, int x, int y, int z,
                                 ResourceLocation dimension, boolean horizontal, int color) {
        List<PortalWaypoint> entries = get(player);
        if (entries.size() >= ServerConfig.maxWaypointsPerPlayer() || !validName(name)) return false;
        entries.add(new PortalWaypoint(UUID.randomUUID(), name.trim(), x, y, z, dimension,
                horizontal, Math.max(0, Math.min(color, 15)), System.currentTimeMillis()));
        save(player, entries);
        return true;
    }

    public static boolean update(ServerPlayer player, UUID id, String name, int x, int y, int z,
                                 ResourceLocation dimension, boolean horizontal, int color) {
        if (!validName(name)) return false;
        List<PortalWaypoint> entries = get(player);
        for (int i = 0; i < entries.size(); i++) {
            PortalWaypoint old = entries.get(i);
            if (!old.id().equals(id)) continue;
            entries.set(i, new PortalWaypoint(old.id(), name.trim(), x, y, z, dimension,
                    horizontal, Math.max(0, Math.min(color, 15)), old.createdAt()));
            save(player, entries);
            return true;
        }
        return false;
    }

    public static boolean delete(ServerPlayer player, UUID id) {
        List<PortalWaypoint> entries = get(player);
        if (!entries.removeIf(entry -> entry.id().equals(id))) return false;
        save(player, entries);
        return true;
    }

    public static void copy(ServerPlayer from, ServerPlayer to) {
        if (from.getPersistentData().contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            to.getPersistentData().put(ROOT_KEY, from.getPersistentData().getCompound(ROOT_KEY).copy());
        }
    }

    private static boolean validName(String name) {
        return name != null && !name.trim().isEmpty() && name.length() <= PortalWaypoint.MAX_NAME_LENGTH;
    }

    private static void save(ServerPlayer player, List<PortalWaypoint> entries) {
        CompoundTag data = new CompoundTag();
        ListTag list = new ListTag();
        for (PortalWaypoint entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", entry.id());
            tag.putString("name", entry.name());
            tag.putInt("x", entry.x());
            tag.putInt("y", entry.y());
            tag.putInt("z", entry.z());
            tag.putString("dimension", entry.dimension().toString());
            tag.putBoolean("horizontal", entry.horizontal());
            tag.putInt("color", entry.color());
            tag.putLong("created_at", entry.createdAt());
            list.add(tag);
        }
        data.put(ENTRIES_KEY, list);
        player.getPersistentData().put(ROOT_KEY, data);
    }

    private PortalWaypointStore() {
    }
}
