package cn.zzydd.mcmod.rick_technology.block.entity;

import net.minecraft.util.Mth;

public enum EmitterTier {
    SUB_AETHER(2_000_000, 10_000, 1_000, 8, 64, false),
    SUPER_AETHER(100_000_000, 1_000_000, 5_000, 8, 128, true);

    private final int capacity;
    private final int maxReceive;
    private final int maxRadius;
    private final int minRadius;
    private final int defaultRadius;
    private final boolean blocksAllPortalGuns;

    EmitterTier(int capacity, int maxReceive, int maxRadius, int minRadius,
                int defaultRadius, boolean blocksAllPortalGuns) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxRadius = maxRadius;
        this.minRadius = minRadius;
        this.defaultRadius = defaultRadius;
        this.blocksAllPortalGuns = blocksAllPortalGuns;
    }

    public int capacity() { return capacity; }
    public int maxReceive() { return maxReceive; }
    public int maxRadius() { return maxRadius; }
    public int minRadius() { return minRadius; }
    public int defaultRadius() { return defaultRadius; }
    public boolean blocksAllPortalGuns() { return blocksAllPortalGuns; }

    public int energyCost(int radius) {
        // Super-aether is substantially more efficient at the same radius.
        int divisor = this == SUPER_AETHER ? 64 : 8;
        return Math.max(20, radius * radius / divisor);
    }

    public static EmitterTier byId(int id) {
        return values()[Mth.clamp(id, 0, values().length - 1)];
    }
}
