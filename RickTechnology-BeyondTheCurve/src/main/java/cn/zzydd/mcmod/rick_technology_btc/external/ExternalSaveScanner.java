package cn.zzydd.mcmod.rick_technology_btc.external;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DirectoryLock;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.ModList;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ExternalSaveScanner {
    public static List<ExternalSaveSummary> scan(MinecraftServer server) {
        if (server.isDedicatedServer()) return List.of();
        Set<String> mountedFolders = ExternalWorldManager.mountedFolders(server);
        Path current = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path saves = current.getParent();
        if (saves == null || !Files.isDirectory(saves)) return List.of();

        List<ExternalSaveSummary> result = new ArrayList<>();
        try (var directories = Files.list(saves)) {
            directories.filter(path -> Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> !Files.isSymbolicLink(path))
                    .filter(path -> !path.toAbsolutePath().normalize().equals(current))
                    .filter(path -> Files.isRegularFile(path.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS))
                    .forEach(path -> result.add(read(server, saves, path,
                            mountedFolders.contains(path.getFileName().toString()))));
        } catch (IOException ignored) {
            return List.of();
        }
        result.sort(Comparator.comparingLong(ExternalSaveSummary::lastPlayed).reversed()
                .thenComparing(ExternalSaveSummary::name));
        return List.copyOf(result);
    }

    private static ExternalSaveSummary read(MinecraftServer server, Path saves, Path path,
                                            boolean mountedByThisServer) {
        String folder = path.getFileName().toString();
        if (!path.toAbsolutePath().normalize().startsWith(saves.toAbsolutePath().normalize())) {
            return rejected(folder, folder, 0L, "outside_saves");
        }
        try {
            if (!mountedByThisServer && DirectoryLock.isLocked(path)) {
                return rejected(folder, folder, 0L, "locked");
            }
            CompoundTag root = NbtIo.readCompressed(path.resolve("level.dat").toFile());
            CompoundTag data = root.getCompound("Data");
            String name = data.getString("LevelName");
            if (name.isBlank()) name = folder;
            long lastPlayed = data.getLong("LastPlayed");
            int dataVersion = data.getInt("DataVersion");
            if (dataVersion != SharedConstants.getCurrentVersion().getDataVersion().getVersion()) {
                return rejected(folder, name, lastPlayed, "minecraft_version");
            }
            if (!sameWorldContentMods(server, root)) return rejected(folder, name, lastPlayed, "mods");
            List<ResourceLocation> dimensions = dimensions(data);
            if (dimensions.isEmpty()) return rejected(folder, name, lastPlayed, "dimensions");
            return new ExternalSaveSummary(folder, name, lastPlayed, true, "", dimensions);
        } catch (Exception exception) {
            return rejected(folder, folder, 0L, "unreadable");
        }
    }

    private static boolean sameWorldContentMods(MinecraftServer server, CompoundTag root) {
        Map<String, String> expected = new HashMap<>();
        ModList.get().getMods().forEach(info -> expected.put(info.getModId(), info.getVersion().toString()));
        CompoundTag fml = root.getCompound("fml");
        ListTag list = fml.getList("LoadingModList", CompoundTag.TAG_COMPOUND);
        if (list.isEmpty()) return false;
        Map<String, String> actual = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            actual.put(entry.getString("ModId"), entry.getString("ModVersion"));
        }

        // A save may have been created before a newly installed client-only utility mod was present.
        // Such a mod has no entries in the server's registries and cannot affect world decoding.
        // Content mods remain strict: every currently registered namespace must exist with the same version,
        // and a removed mod recorded by the save is always rejected.
        if (actual.keySet().stream().anyMatch(id -> !expected.containsKey(id))) return false;
        Set<String> registeredNamespaces = new HashSet<>();
        server.registryAccess().registries().forEach(entry -> entry.value().keySet().forEach(
                key -> registeredNamespaces.add(key.getNamespace())));
        return ModList.get().getMods().stream()
                .filter(info -> registeredNamespaces.contains(info.getNamespace()))
                .allMatch(info -> info.getVersion().toString().equals(actual.get(info.getModId())));
    }

    private static List<ResourceLocation> dimensions(CompoundTag data) {
        CompoundTag settings = data.getCompound("WorldGenSettings");
        CompoundTag dimensions = settings.getCompound("dimensions");
        Set<ResourceLocation> ids = new HashSet<>();
        for (String key : dimensions.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) ids.add(id);
        }
        if (ids.isEmpty()) {
            ids.add(ResourceLocation.fromNamespaceAndPath("minecraft", "overworld"));
            ids.add(ResourceLocation.fromNamespaceAndPath("minecraft", "the_nether"));
            ids.add(ResourceLocation.fromNamespaceAndPath("minecraft", "the_end"));
        }
        return ids.stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
    }

    private static ExternalSaveSummary rejected(String folder, String name, long time, String reason) {
        return new ExternalSaveSummary(folder, name, time, false, reason, List.of());
    }

    private ExternalSaveScanner() {
    }
}
