package cn.zzydd.mcmod.rick_technology.client.api;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;

public final class RickTechnologyClientApi {
    private static volatile PortalGunScreenExtension portalGunScreenExtension = PortalGunScreenExtension.NONE;
    private static volatile UnaryOperator<ResourceLocation> dimensionDisplayResolver = UnaryOperator.identity();
    private static volatile Function<ResourceLocation, Optional<ExternalSaveDisplayInfo>> externalSaveDisplayResolver =
            dimension -> Optional.empty();

    public static void registerPortalGunScreenExtension(PortalGunScreenExtension extension) {
        portalGunScreenExtension = Objects.requireNonNull(extension);
    }

    public static PortalGunScreenExtension portalGunScreenExtension() {
        return portalGunScreenExtension;
    }

    public static void registerDimensionDisplayResolver(UnaryOperator<ResourceLocation> resolver) {
        dimensionDisplayResolver = Objects.requireNonNull(resolver);
    }

    public static ResourceLocation displayDimension(ResourceLocation dimension) {
        return dimensionDisplayResolver.apply(dimension);
    }

    public static void registerExternalSaveDisplayResolver(
            Function<ResourceLocation, Optional<ExternalSaveDisplayInfo>> resolver) {
        externalSaveDisplayResolver = Objects.requireNonNull(resolver);
    }

    public static Optional<ExternalSaveDisplayInfo> externalSaveDisplayInfo(ResourceLocation dimension) {
        return externalSaveDisplayResolver.apply(dimension);
    }

    public record ExternalSaveDisplayInfo(String name, String folder) {
    }

    private RickTechnologyClientApi() {
    }
}
