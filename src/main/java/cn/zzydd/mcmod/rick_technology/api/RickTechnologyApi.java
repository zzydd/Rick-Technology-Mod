package cn.zzydd.mcmod.rick_technology.api;

import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.util.EntityPortalData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Small, stable integration surface for optional Rick Technology extensions.
 * The main mod never loads extension classes directly.
 *
 * Forge 1.20.1 port: the 1.21.1 build read the yellow-border pass from
 * NeoForge Data Attachments; 1.20.1 reads the same value from the entity
 * persistent data compound via {@link EntityPortalData}.
 */
public final class RickTechnologyApi {
    private static volatile boolean extremeCoordinatesEnabled;
    private static final ThreadLocal<Entity> EXTREME_TRANSITION = new ThreadLocal<>();
    private static volatile ExternalDimensionResolver externalDimensionResolver = (server, dimension) -> false;
    private static volatile ExternalDimensionAsyncPreparer externalDimensionAsyncPreparer = (server, dimension) -> null;
    private static volatile Predicate<ResourceLocation> externalDimensionClassifier = dimension -> false;
    private static volatile ExtremePortalFootprintValidator extremePortalFootprintValidator =
            (centerX, centerZ, radius) -> true;

    @FunctionalInterface
    public interface ExternalDimensionResolver {
        boolean ensureAvailable(MinecraftServer server, ResourceLocation dimension);
    }

    @FunctionalInterface
    public interface ExtremePortalFootprintValidator {
        boolean isSafe(double centerX, double centerZ, double radius);
    }

    /**
     * Optional asynchronous preparation for a dimension that is not yet loaded
     * (for example an external-save dimension that still has to be mounted).
     * The returned future completes with true once the dimension is usable, or
     * with false on failure. Returning null means this dimension cannot be
     * prepared asynchronously and the portal request fails immediately.
     */
    @FunctionalInterface
    public interface ExternalDimensionAsyncPreparer {
        CompletableFuture<Boolean> prepare(MinecraftServer server, ResourceLocation dimension);
    }

    public static void registerExternalDimensionAsyncPreparer(ExternalDimensionAsyncPreparer preparer) {
        externalDimensionAsyncPreparer = java.util.Objects.requireNonNull(preparer);
    }

    public static CompletableFuture<Boolean> prepareExternalDimension(
            MinecraftServer server, ResourceLocation dimension) {
        return externalDimensionAsyncPreparer.prepare(server, dimension);
    }

    public static void registerExternalDimensionResolver(ExternalDimensionResolver resolver) {
        externalDimensionResolver = java.util.Objects.requireNonNull(resolver);
    }

    public static boolean ensureDimensionAvailable(MinecraftServer server, ResourceLocation dimension) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension)) != null
                || externalDimensionResolver.ensureAvailable(server, dimension);
    }

    /**
     * Registers how an optional extension identifies its synthetic external-save
     * dimensions. The parent uses this classification for gun-tier authorization
     * before it asks the extension to mount or resolve any world.
     */
    public static void registerExternalDimensionClassifier(Predicate<ResourceLocation> classifier) {
        externalDimensionClassifier = java.util.Objects.requireNonNull(classifier);
    }

    public static boolean isExternalDimension(ResourceLocation dimension) {
        return externalDimensionClassifier.test(dimension);
    }

    /**
     * Lets an optional extreme-coordinate extension reject a portal footprint
     * before the parent submits any chunk-generation work. The default parent
     * implementation imposes no additional restriction.
     */
    public static void registerExtremePortalFootprintValidator(ExtremePortalFootprintValidator validator) {
        extremePortalFootprintValidator = java.util.Objects.requireNonNull(validator);
    }

    public static boolean isExtremePortalFootprintSafe(double centerX, double centerZ, double radius) {
        return !extremeCoordinatesEnabled || extremePortalFootprintValidator.isSafe(centerX, centerZ, radius);
    }

    /**
     * Returns whether an entity currently owns a valid yellow-portal pass for
     * interacting outside the configured border of its current dimension.
     */
    public static boolean hasYellowBorderPass(Entity entity) {
        if (!ServerConfig.evilMortyBypassesWorldBorder()
                || entity.level().getWorldBorder().isWithinBounds(entity.getBoundingBox())) {
            return false;
        }
        return EntityPortalData.hasYellowBorderPass(entity)
                && EntityPortalData.yellowBorderPassDimension(entity)
                .equals(entity.level().dimension().location());
    }

    /**
     * Enables the opt-in extreme-coordinate integration point. Intended for
     * optional extensions; the parent mod keeps vanilla limits unless called.
     */
    public static void enableExtremeCoordinates() {
        extremeCoordinatesEnabled = true;
    }

    public static boolean extremeCoordinatesEnabled() {
        return extremeCoordinatesEnabled;
    }

    /**
     * True while an authorized yellow-portal transition is being applied, or
     * after the entity has legitimately arrived outside the configured border.
     */
    public static boolean mayUseExtremeCoordinates(Entity entity) {
        return extremeCoordinatesEnabled
                && (EXTREME_TRANSITION.get() == entity || hasYellowBorderPass(entity));
    }

    /** Runs one yellow-portal entity transition with the optional clamp bypass active. */
    public static <T> T withExtremeCoordinateTransition(Entity entity, Supplier<T> transition) {
        if (!extremeCoordinatesEnabled) return transition.get();
        Entity previous = EXTREME_TRANSITION.get();
        EXTREME_TRANSITION.set(entity);
        try {
            return transition.get();
        } finally {
            if (previous == null) EXTREME_TRANSITION.remove();
            else EXTREME_TRANSITION.set(previous);
        }
    }

    private RickTechnologyApi() {
    }
}
