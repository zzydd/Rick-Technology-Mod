package cn.zzydd.mcmod.rick_technology.waypoint;

public enum WaypointSortMode {
    CUSTOM,
    NAME,
    TIME;

    public static WaypointSortMode byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }
}
