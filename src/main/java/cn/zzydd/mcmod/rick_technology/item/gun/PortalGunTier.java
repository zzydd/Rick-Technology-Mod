package cn.zzydd.mcmod.rick_technology.item.gun;

public enum PortalGunTier {
    PROTOTYPE("prototype_portal_gun", 10_000, 1_000, 10, false, 2_000, false),
    RICK("rick_portal_gun", 500_000, 500, 100, true, Integer.MAX_VALUE, false),
    EVIL_MORTY("evil_morty_portal_gun", 1_000_000, 1_500, 150, true, Integer.MAX_VALUE, true);

    private final String itemId;
    private final int defaultEnergyCapacity;
    private final int defaultOpenEnergyCost;
    private final int defaultFuelCapacity;
    private final boolean crossDimensional;
    private final int defaultMaxRange;
    private final boolean bypassesInterference;

    PortalGunTier(
            String itemId,
            int defaultEnergyCapacity,
            int defaultOpenEnergyCost,
            int defaultFuelCapacity,
            boolean crossDimensional,
            int defaultMaxRange,
            boolean bypassesInterference
    ) {
        this.itemId = itemId;
        this.defaultEnergyCapacity = defaultEnergyCapacity;
        this.defaultOpenEnergyCost = defaultOpenEnergyCost;
        this.defaultFuelCapacity = defaultFuelCapacity;
        this.crossDimensional = crossDimensional;
        this.defaultMaxRange = defaultMaxRange;
        this.bypassesInterference = bypassesInterference;
    }

    public String itemId() {
        return itemId;
    }

    public int defaultEnergyCapacity() {
        return defaultEnergyCapacity;
    }

    public int defaultOpenEnergyCost() {
        return defaultOpenEnergyCost;
    }

    public int defaultFuelCapacity() {
        return defaultFuelCapacity;
    }

    public boolean crossDimensional() {
        return crossDimensional;
    }

    public int defaultMaxRange() {
        return defaultMaxRange;
    }

    public boolean bypassesInterference() {
        return bypassesInterference;
    }
}
