package cn.zzydd.mcmod.rick_technology_btc;

import cn.zzydd.mcmod.rick_technology.api.RickTechnologyApi;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import cn.zzydd.mcmod.rick_technology_btc.world.ExtremeWorldgenPolicy;

/** Central policy used by both the server mixin and future extension features. */
public final class BoundaryAccess {
    private static final double VANILLA_HORIZONTAL_LIMIT = 30_000_000.0D;

    public static boolean mayInteractOutsideBorder(Player player) {
        return RickTechnologyApi.hasYellowBorderPass(player);
    }

    public static boolean mayUseExtremeCoordinates(Entity entity) {
        // Client positions originate from the authoritative server packet. The
        // server path additionally requires the yellow-portal authorization.
        return entity.level().isClientSide()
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

    /** Entity.load clamps Pos before Forge restores the entity's persistent NBT. */
    public static double clampSavedHorizontal(Entity entity, double value, double vanillaMin, double vanillaMax) {
        if (RickTechnologyApi.extremeCoordinatesEnabled() && Math.abs(value) > VANILLA_HORIZONTAL_LIMIT) {
            return Mth.clamp(value, ExtremeWorldgenPolicy.MIN_SAFE_ENTITY_COORDINATE,
                    ExtremeWorldgenPolicy.MAX_SAFE_ENTITY_COORDINATE);
        }
        return clampHorizontal(entity, value, vanillaMin, vanillaMax);
    }

    public static double clampHorizontal(Entity entity, double value, double vanillaMin, double vanillaMax) {
        return mayUseExtremeCoordinates(entity)
                ? Mth.clamp(value, ExtremeWorldgenPolicy.MIN_SAFE_ENTITY_COORDINATE,
                ExtremeWorldgenPolicy.MAX_SAFE_ENTITY_COORDINATE)
                : Mth.clamp(value, vanillaMin, vanillaMax);
    }

    private BoundaryAccess() {
    }
}
