package cn.zzydd.mcmod.rick_technology_btc.external;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import net.minecraft.resources.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

public final class ExternalDimensionId {
    public static ResourceLocation create(String folder, ResourceLocation original) {
        return ResourceLocation.fromNamespaceAndPath(RickTechnologyBeyondTheCurve.MOD_ID,
                "external/" + saveId(folder) + "/" + original.getNamespace() + "/" + original.getPath());
    }

    public static String saveId(String folder) {
        return UUID.nameUUIDFromBytes(folder.getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
    }

    public static Optional<Parsed> parse(ResourceLocation dimension) {
        if (!dimension.getNamespace().equals(RickTechnologyBeyondTheCurve.MOD_ID)) return Optional.empty();
        String[] parts = dimension.getPath().split("/", 4);
        if (parts.length != 4 || !parts[0].equals("external")) return Optional.empty();
        ResourceLocation original = ResourceLocation.tryBuild(parts[2], parts[3]);
        return original == null ? Optional.empty() : Optional.of(new Parsed(parts[1], original));
    }

    public record Parsed(String saveId, ResourceLocation original) { }
    private ExternalDimensionId() { }
}
