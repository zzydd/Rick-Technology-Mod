package cn.zzydd.mcmod.rick_technology.waypoint;

public enum WaypointSortMode {
    CUSTOM,
    NAME,
    TIME;

    public static WaypointSortMode byId(int id) {
        return values()[Math.max(0, Math.min(id, values().length - 1))];
    }
}
