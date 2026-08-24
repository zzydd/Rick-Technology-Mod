package cn.zzydd.mcmod.rick_technology_btc;

import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;

/** Central policy used by both the server mixin and future extension features. */
public final class BoundaryAccess {
    private static final double VANILLA_HORIZONTAL_LIMIT = 30_000_000.0D;
    private static final ThreadLocal<Entity> PERSISTED_EXTREME_LOAD = new ThreadLocal<>();

    public static boolean mayInteractOutsideBorder(Player player) {
        return RickTechnologyApi.hasYellowBorderPass(player);
    }

    public static boolean mayUseExtremeCoordinates(Entity entity) {
        // Client positions originate from the authoritative server packet. The
        // server path additionally requires the yellow-portal authorization.
        return entity.level().isClientSide()
                || PERSISTED_EXTREME_LOAD.get() == entity
                || RickTechnologyApi.mayUseExtremeCoordinates(entity);
    }

    /**
     * Whether the world-border collision body should be omitted for this entity.
     * On the server only authorized yellow-portal entities skip it. On the client
     * the authorization attachment is not available, so only entities that are
     * already outside the border (their position came from the authoritative
     * server packet) skip it; normal players keep the vanilla border wall.
     */
    public static boolean omitsBorderCollision(Entity entity) {
        if (entity.level().isClientSide()) {
            return !entity.level().getWorldBorder().isWithinBounds(entity.getBoundingBox());
        }
        return mayUseExtremeCoordinates(entity);
    }

    /**
     * Entity.load restores Pos before NeoForge restores persistent attachments.
     * Forge 1.20.1 restores the entity persistent-data compound inside the same
     * load call, but the position is applied before the yellow-border pass is
     * readable. Preserve an already-saved extreme position during that narrow
     * load window; normal movement still requires the yellow-portal authorization.
     */
    public static LoadScope beginPersistedExtremeLoad(Entity entity, CompoundTag tag) {
        if (!RickTechnologyApi.extremeCoordinatesEnabled()
                || !tag.contains("Pos", Tag.TAG_LIST)) return LoadScope.INACTIVE;
        var pos = tag.getList("Pos", Tag.TAG_DOUBLE);
        if (pos.size() < 3
                || (Math.abs(pos.getDouble(0)) <= VANILLA_HORIZONTAL_LIMIT
                && Math.abs(pos.getDouble(2)) <= VANILLA_HORIZONTAL_LIMIT)) {
            return LoadScope.INACTIVE;
        }
        Entity previous = PERSISTED_EXTREME_LOAD.get();
        PERSISTED_EXTREME_LOAD.set(entity);
        return new LoadScope(true, previous);
    }

    public static double clampHorizontal(Entity entity, double value, double vanillaMin, double vanillaMax) {
        return mayUseExtremeCoordinates(entity)
                ? Mth.clamp(value, ExtremeWorldgenPolicy.MIN_SAFE_ENTITY_COORDINATE,
                ExtremeWorldgenPolicy.MAX_SAFE_ENTITY_COORDINATE)
                : Mth.clamp(value, vanillaMin, vanillaMax);
    }

    public static final class LoadScope implements AutoCloseable {
        private static final LoadScope INACTIVE = new LoadScope(false, null);
        private final boolean active;
        private final Entity previous;
        private boolean closed;

        private LoadScope(boolean active, Entity previous) {
            this.active = active;
            this.previous = previous;
        }

        @Override
        public void close() {
            if (!active || closed) return;
            closed = true;
            if (previous == null) PERSISTED_EXTREME_LOAD.remove();
            else PERSISTED_EXTREME_LOAD.set(previous);
        }
    }

    private BoundaryAccess() {
    }
}
