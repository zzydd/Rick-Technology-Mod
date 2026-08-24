package cn.zzydd.mcmod.rick_technology_btc.external;

import cn.zzydd.mcmod.rick_technology.portal.PortalPairService;
import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Lifecycle;
import net.minecraft.Util;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class ExternalWorldManager {
    /**
     * Multiple external saves may be mounted at once. A save stays mounted while a
     * player is physically inside one of its dimensions or while an active portal
     * pair still references one of its dimensions. tickMounts() unmounts saves that
     * are neither occupied nor referenced, so a portal pair created from inside an
     * external save keeps the source save mounted and only the target save is
     * released when its pair closes.
     */
    private static final Map<MinecraftServer, Map<String, Mount>> MOUNTS = new IdentityHashMap<>();
    private static final Map<MinecraftServer, Map<String, CompletableFuture<Boolean>>> PREPARATIONS =
            new IdentityHashMap<>();
    private static final Map<LevelStorageSource.LevelStorageAccess,
            Map<ResourceKey<Level>, ResourceKey<Level>>> PATHS = new IdentityHashMap<>();
    private static final ChunkProgressListener NO_PROGRESS = new ChunkProgressListener() {
        @Override public void updateSpawnPos(net.minecraft.world.level.ChunkPos center) { }
        @Override public void onStatusChange(net.minecraft.world.level.ChunkPos pos,
                                             net.minecraft.world.level.chunk.ChunkStatus status) { }
        @Override public void start() { }
        @Override public void stop() { }
    };

    public static synchronized MountResult mount(MinecraftServer server, String folder,
                                                 ResourceLocation selectedDimension) {
        if (server.isDedicatedServer() || !cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcAllowCrossSaves())
                return MountResult.failure("multiplayer");
        if (folder.isBlank()) {
            MountResult last = MountResult.success(server.overworld().dimension().location());
            for (Mount mounted : mounts(server).values()) {
                if (!unmount(server, mounted)) last = MountResult.failure("unmount");
            }
            return last;
        }
        ExternalSaveSummary summary = ExternalSaveScanner.scan(server).stream()
                .filter(save -> save.folder().equals(folder)).findFirst().orElse(null);
        if (summary == null || !summary.compatible() || !summary.dimensions().contains(selectedDimension)) {
            return MountResult.failure("incompatible");
        }
        Mount existing = mounts(server).get(folder);
        if (existing != null) {
            ResourceLocation synthetic = existing.syntheticByOriginal.get(selectedDimension);
            return synthetic == null ? MountResult.failure("dimension") : MountResult.success(synthetic);
        }

        Path current = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path saves = current.getParent();
        if (saves == null) return MountResult.failure("unreadable");
        LevelStorageSource source = LevelStorageSource.createDefault(saves);
        LevelStorageSource.LevelStorageAccess access = null;
        Mount candidate = null;
        try {
            access = source.validateAndCreateAccess(folder);
            Registry<LevelStem> stems = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM);
            // Vanilla world loading decodes WorldGenSettings (dimension generators) through
            // RegistryOps so ChunkGenerator codecs can resolve the registry; plain NbtOps
            // fails every dimension with "Not a registry ops" (aligned with readSaveData).
            net.minecraft.resources.RegistryOps<Tag> registryOps =
                    net.minecraft.resources.RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
            Pair<WorldData, WorldDimensions.Complete> loaded = access.getDataTag(
                    registryOps, access.getDataConfiguration(), stems, Lifecycle.stable());
            WorldData worldData = loaded.getFirst();
            WorldDimensions.Complete complete = loaded.getSecond();
            candidate = create(server, folder, access, worldData, complete);
            install(server, candidate);
            mounts(server).put(folder, candidate);
            ResourceLocation synthetic = candidate.syntheticByOriginal.get(selectedDimension);
            return synthetic == null ? MountResult.failure("dimension") : MountResult.success(synthetic);
        } catch (Exception exception) {
            RickTechnologyBeyondTheCurve.LOGGER.error("Unable to mount external save {}", folder, exception);
            if (candidate != null) candidate.closeWithoutSaving(server);
            else if (access != null) try { access.close(); } catch (IOException ignored) { }
            return MountResult.failure("unreadable");
        }
    }

    private static Mount create(MinecraftServer server, String folder,
                                LevelStorageSource.LevelStorageAccess access, WorldData data,
                                WorldDimensions.Complete complete) {
        Mount mount = new Mount(folder, access, data);
        ServerLevelData overworldData = data.overworldData();
        long seed = data.worldGenOptions().seed();
        Map<ResourceKey<LevelStem>, LevelStem> stems = new HashMap<>();
        for (var entry : complete.dimensions().entrySet()) {
            ResourceLocation originalId = entry.getKey().location();
            ResourceKey<Level> original = ResourceKey.create(Registries.DIMENSION, originalId);
            ResourceLocation syntheticId = ExternalDimensionId.create(folder, originalId);
            ResourceKey<Level> synthetic = ResourceKey.create(Registries.DIMENSION, syntheticId);
            mount.syntheticByOriginal.put(originalId, syntheticId);
            mount.originalBySynthetic.put(synthetic, original);
            stems.put(entry.getKey(), entry.getValue());
        }
        // ServerLevel resolves all persistent storage paths inside its constructor.
        // Install the remapping before constructing even the first level.
        synchronized (PATHS) { PATHS.put(access, Map.copyOf(mount.originalBySynthetic)); }
        for (var entry : stems.entrySet()) {
            ResourceLocation originalId = entry.getKey().location();
            ResourceLocation syntheticId = mount.syntheticByOriginal.get(originalId);
            ResourceKey<Level> synthetic = ResourceKey.create(Registries.DIMENSION, syntheticId);
            ServerLevelData levelData = originalId.equals(Level.OVERWORLD.location())
                    ? overworldData : new DerivedLevelData(data, overworldData);
            final ServerLevel[] created = new ServerLevel[1];
            ExternalWorldContext.run(data, () -> created[0] = new ServerLevel(server, Util.backgroundExecutor(),
                    access, levelData, synthetic, entry.getValue(), NO_PROGRESS, data.isDebugWorld(),
                    BiomeManager.obfuscateSeed(seed), List.of(), originalId.equals(Level.OVERWORLD.location()), null));
            mount.levels.put(synthetic, created[0]);
        }
        return mount;
    }

    @SuppressWarnings("deprecation")
    private static void install(MinecraftServer server, Mount mount) {
        server.forgeGetWorldMap().putAll(mount.levels);
        server.markWorldsDirty();
        mount.levels.values().forEach(level -> MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level)));
    }

    public static synchronized void shutdown(MinecraftServer server) {
        Map<String, CompletableFuture<Boolean>> preparations = PREPARATIONS.remove(server);
        if (preparations != null) preparations.values().forEach(future -> future.complete(false));
        for (Mount mount : new ArrayList<>(mounts(server).values())) {
            unmount(server, mount);
        }
        mounts(server).clear();
    }

    public static synchronized void onLevelSave(ServerLevel level) {
        Mount mount = mountForLevel(level);
        if (mount == null) return;
        try {
            mount.access.saveDataTag(level.registryAccess(), mount.worldData);
        } catch (Exception exception) {
            RickTechnologyBeyondTheCurve.LOGGER.error(
                    "Unable to save external level metadata for {}", mount.folder, exception);
        }
    }

    /**
     * Called on the server thread. Releases external saves that are neither occupied
     * by any player nor referenced by any active portal pair. A save referenced by
     * the portal pair the player just created stays mounted until that pair closes;
     * the save the player is standing in stays mounted as long as the player remains.
     */
    public static synchronized void tickMounts(MinecraftServer server) {
        Map<String, Mount> mounts = mounts(server);
        if (mounts.isEmpty()) return;
        for (Mount mount : new ArrayList<>(mounts.values())) {
            if (isReferenced(server, mount)) continue;
            if (unmount(server, mount)) mounts.remove(mount.folder);
        }
    }

    private static boolean isReferenced(MinecraftServer server, Mount mount) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (mount.levels.containsKey(player.level().dimension())) return true;
        }
        for (ServerLevel level : mount.levels.values()) {
            if (PortalPairService.hasLoadedPortals(level)) return true;
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    private static boolean unmount(MinecraftServer server, Mount mount) {
        try {
            // Never release a world that still contains a player. The tick guard
            // normally prevents this; this check protects the shutdown/unmount path.
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (mount.levels.containsKey(player.level().dimension())) return false;
            }
            for (ServerLevel level : mount.levels.values()) level.save(null, true, false);
            mount.access.saveDataTag(server.registryAccess(), mount.worldData);
            mount.levels.values().forEach(level -> MinecraftForge.EVENT_BUS.post(new LevelEvent.Unload(level)));
            mount.levels.keySet().forEach(server.forgeGetWorldMap()::remove);
            server.markWorldsDirty();
            for (ServerLevel level : mount.levels.values()) level.close();
            synchronized (PATHS) { PATHS.remove(mount.access); }
            mount.access.close();
            return true;
        } catch (Exception exception) {
            RickTechnologyBeyondTheCurve.LOGGER.error("Unable to safely unmount external save {}", mount.folder, exception);
            return false;
        }
    }

    public static Path redirectDimensionPath(LevelStorageSource.LevelStorageAccess access,
                                             ResourceKey<Level> requested, Path vanilla) {
        ResourceKey<Level> original;
        synchronized (PATHS) { original = PATHS.getOrDefault(access, Map.of()).get(requested); }
        return original == null ? vanilla : DimensionType.getStorageFolder(
                original, access.getLevelPath(LevelResource.ROOT));
    }

    public static synchronized Long externalSeed(ServerLevel level) {
        Mount mount = mountForLevel(level);
        return mount == null ? null : mount.worldData.worldGenOptions().seed();
    }

    public static synchronized boolean hasMount(MinecraftServer server) {
        return server != null && !mounts(server).isEmpty();
    }

    /**
     * All folders currently mounted by this server. The scanner must exempt every
     * mounted save from its session-lock check: with the multi-mount architecture
     * several external saves can hold locks at the same time and only one of them
     * is the player's current folder.
     */
    public static synchronized Set<String> mountedFolders(MinecraftServer server) {
        return Set.copyOf(mounts(server).keySet());
    }

    /**
     * Folder of the external save the player is currently inside, or the most
     * recently mounted save when the player is in the main save, or "" when
     * nothing is mounted. Used by the gun GUI to restore its save selection.
     */
    public static synchronized String mountedFolder(MinecraftServer server) {
        if (server == null) return "";
        Map<String, Mount> mounts = mounts(server);
        if (mounts.isEmpty()) return "";
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Mount inside = mountForLevel((ServerLevel) player.level());
            if (inside != null) return inside.folder;
        }
        return mounts.values().stream().reduce((first, second) -> second).map(mount -> mount.folder).orElse("");
    }

    /**
     * Async variant used by the portal pipeline: the entrance portal opens
     * immediately while the save metadata, dimension registry and storage access
     * are read on a background executor. Only the ServerLevel construction and
     * world-map installation run back on the server thread. Concurrent requests
     * for the same save share one preparation task, and a 30 second timeout or a
     * late result releases the session lock so the server never stalls.
     */
    public static synchronized CompletableFuture<Boolean> prepareDimensionAsync(
            MinecraftServer server, ResourceLocation dimension) {
        if (server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension)) != null) {
            return CompletableFuture.completedFuture(true);
        }
        ExternalDimensionId.Parsed parsed = ExternalDimensionId.parse(dimension).orElse(null);
        if (parsed == null || server.isDedicatedServer()
                || !cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcAllowCrossSaves()) return null;
        Map<String, CompletableFuture<Boolean>> bySave = PREPARATIONS.computeIfAbsent(
                server, ignored -> new HashMap<>());
        CompletableFuture<Boolean> existing = bySave.get(parsed.saveId());
        if (existing != null) return existing;

        CompletableFuture<Boolean> result = new CompletableFuture<>();
        AtomicReference<PreparedSave> unreadInstalled = new AtomicReference<>();
        AtomicBoolean terminalClaimed = new AtomicBoolean();
        bySave.put(parsed.saveId(), result);

        CompletableFuture.supplyAsync(() -> readSaveData(server, parsed), Util.backgroundExecutor())
                .whenComplete((prepared, readError) -> {
                    if (readError != null) {
                        result.completeExceptionally(readError);
                        return;
                    }
                    if (prepared == null) {
                        result.complete(false);
                        return;
                    }
                    unreadInstalled.set(prepared);
                    if (result.isDone()) {
                        PreparedSave abandoned = unreadInstalled.getAndSet(null);
                        if (abandoned != null) abandoned.closeWithoutSaving(server);
                        return;
                    }
                    server.execute(() -> {
                        PreparedSave ready = unreadInstalled.getAndSet(null);
                        if (ready == null) return;
                        if (!terminalClaimed.compareAndSet(false, true) || result.isDone()) {
                            ready.closeWithoutSaving(server);
                            return;
                        }
                        try {
                            if (server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension)) == null) {
                                installPrepared(server, ready);
                            } else {
                                ready.closeWithoutSaving(server);
                            }
                            result.complete(true);
                        } catch (Exception exception) {
                            RickTechnologyBeyondTheCurve.LOGGER.error(
                                    "Unable to install external save {} after reading", ready.folder(), exception);
                            ready.closeWithoutSaving(server);
                            result.complete(false);
                        }
                    });
                });

        CompletableFuture.delayedExecutor(30, TimeUnit.SECONDS).execute(() -> {
            if (terminalClaimed.compareAndSet(false, true)) {
                result.completeExceptionally(new TimeoutException(
                        "Timed out preparing external save " + parsed.saveId()));
            }
        });
        result.whenComplete((success, error) -> {
            PreparedSave abandoned = unreadInstalled.getAndSet(null);
            if (abandoned != null) abandoned.closeWithoutSaving(server);
            synchronized (ExternalWorldManager.class) {
                Map<String, CompletableFuture<Boolean>> current = PREPARATIONS.get(server);
                if (current != null) {
                    current.remove(parsed.saveId(), result);
                    if (current.isEmpty()) PREPARATIONS.remove(server);
                }
            }
        });
        return result;
    }

    /** Pure I/O + NBT parsing, safe to run off the server thread. */
    private static PreparedSave readSaveData(MinecraftServer server, ExternalDimensionId.Parsed parsed) {
        LevelStorageSource.LevelStorageAccess access = null;
        try {
            ExternalSaveSummary summary = ExternalSaveScanner.scan(server).stream()
                    .filter(ExternalSaveSummary::compatible)
                    .filter(save -> ExternalDimensionId.saveId(save.folder()).equals(parsed.saveId()))
                    .filter(save -> save.dimensions().contains(parsed.original()))
                    .findFirst().orElse(null);
            if (summary == null) return null;
            Path current = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            Path saves = current.getParent();
            if (saves == null) return null;
            LevelStorageSource source = LevelStorageSource.createDefault(saves);
            access = source.validateAndCreateAccess(summary.folder());
            Registry<LevelStem> stems = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM);
            // Vanilla world loading decodes WorldGenSettings (dimension generators) through
            // RegistryOps so ChunkGenerator codecs can resolve the registry; plain NbtOps
            // fails every dimension with "Not a registry ops" and WorldDimensions then throws
            // "Overworld settings missing".
            net.minecraft.resources.RegistryOps<Tag> registryOps =
                    net.minecraft.resources.RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
            Pair<WorldData, WorldDimensions.Complete> loaded = access.getDataTag(
                    registryOps, access.getDataConfiguration(), stems, Lifecycle.stable());
            return new PreparedSave(summary.folder(), access, loaded.getFirst(), loaded.getSecond());
        } catch (Exception exception) {
            RickTechnologyBeyondTheCurve.LOGGER.error(
                    "Unable to read external save {} for mounting", parsed.saveId(), exception);
            if (access != null) try { access.close(); } catch (IOException ignored) { }
            return null;
        }
    }

    /** Server thread only: construct ServerLevels and register them in the world map. */
    private static void installPrepared(MinecraftServer server, PreparedSave prepared) {
        if (mounts(server).containsKey(prepared.folder())) {
            prepared.closeWithoutSaving(server);
            return;
        }
        Mount mount = create(server, prepared.folder(), prepared.access(),
                prepared.worldData(), prepared.complete());
        install(server, mount);
        mounts(server).put(prepared.folder(), mount);
    }

    public static synchronized boolean ensureDimensionAvailable(MinecraftServer server, ResourceLocation dimension) {
        if (server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension)) != null) return true;
        ExternalDimensionId.Parsed parsed = ExternalDimensionId.parse(dimension).orElse(null);
        if (parsed == null || server.isDedicatedServer()
                || !cn.zzydd.mcmod.rick_technology.config.ServerConfig.btcAllowCrossSaves()) return false;
        ExternalSaveSummary summary = ExternalSaveScanner.scan(server).stream()
                .filter(ExternalSaveSummary::compatible)
                .filter(save -> ExternalDimensionId.saveId(save.folder()).equals(parsed.saveId()))
                .filter(save -> save.dimensions().contains(parsed.original()))
                .findFirst().orElse(null);
        if (summary == null) return false;
        MountResult result = mount(server, summary.folder(), parsed.original());
        return result.success() && dimension.equals(result.dimension());
    }

    /** The mount whose synthetic levels contain this level, if any. */
    private static Mount mountForLevel(ServerLevel level) {
        Map<String, Mount> mounts = mounts(level.getServer());
        for (Mount mount : mounts.values()) {
            if (mount.levels.containsValue(level)) return mount;
        }
        return null;
    }

    /** The mount of the external save the player is inside, or the last mounted one. */
    private static Mount mountForPlayer(ServerPlayer player) {
        Map<String, Mount> mounts = mounts(player.server);
        if (mounts.isEmpty()) return null;
        Mount inside = mountForLevel((ServerLevel) player.level());
        if (inside != null) return inside;
        return mounts.values().stream().reduce((first, second) -> second).orElse(null);
    }

    private static Map<String, Mount> mounts(MinecraftServer server) {
        return MOUNTS.computeIfAbsent(server, ignored -> new java.util.LinkedHashMap<>());
    }

    public static synchronized SimpleContainer loadExternalInventory(ServerPlayer player) {
        SimpleContainer container = new SimpleContainer(36);
        Mount mount = mountForPlayer(player);
        if (mount == null) return container;
        try {
            CompoundTag root = matchingSingleplayerPlayer(mount, player.getUUID());
            if (root == null) {
                Path file = playerFile(mount, player.getUUID());
                if (!Files.isRegularFile(file)) return container;
                root = NbtIo.readCompressed(file.toFile());
            }
            ListTag items = root.getList("Inventory", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < items.size(); i++) {
                CompoundTag entry = items.getCompound(i);
                int slot = entry.getByte("Slot") & 255;
                if (slot < 36) container.setItem(slot, ItemStack.of(entry));
            }
        } catch (Exception exception) {
            RickTechnologyBeyondTheCurve.LOGGER.error("Unable to read external inventory for {}", player.getUUID(), exception);
        }
        return container;
    }

    public static synchronized void saveExternalInventory(ServerPlayer player, Container container) {
        Mount mount = mountForPlayer(player);
        if (mount == null) return;
        Path file = playerFile(mount, player.getUUID());
        try {
            Files.createDirectories(file.getParent());
            CompoundTag singleplayerPlayer = matchingSingleplayerPlayer(mount, player.getUUID());
            CompoundTag root = singleplayerPlayer != null ? singleplayerPlayer.copy()
                    : Files.isRegularFile(file)
                    ? NbtIo.readCompressed(file.toFile()) : new CompoundTag();
            ListTag old = root.getList("Inventory", net.minecraft.nbt.Tag.TAG_COMPOUND);
            ListTag replacement = new ListTag();
            for (int i = 0; i < old.size(); i++) {
                CompoundTag entry = old.getCompound(i);
                if ((entry.getByte("Slot") & 255) >= 36) replacement.add(entry.copy());
            }
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = container.getItem(slot);
                if (!stack.isEmpty()) {
                    CompoundTag entry = new CompoundTag();
                    stack.save(entry);
                    entry.putByte("Slot", (byte)slot); replacement.add(entry);
                }
            }
            root.put("Inventory", replacement);
            NbtUtils.addCurrentDataVersion(root);
            Path temp = Files.createTempFile(file.getParent(), player.getStringUUID() + "-", ".dat");
            NbtIo.writeCompressed(root, temp.toFile());
            Util.safeReplaceFile(file, temp, file.resolveSibling(file.getFileName() + "_old"));

            if (singleplayerPlayer != null) {
                singleplayerPlayer.put("Inventory", replacement.copy());
                mount.access.saveDataTag(player.server.registryAccess(), mount.worldData);
            }
        } catch (Exception exception) {
            RickTechnologyBeyondTheCurve.LOGGER.error("Unable to write external inventory for {}", player.getUUID(), exception);
        }
    }

    private static Path playerFile(Mount mount, UUID player) {
        return mount.access.getLevelPath(LevelResource.PLAYER_DATA_DIR)
                .resolve(player + ".dat");
    }

    private static CompoundTag matchingSingleplayerPlayer(Mount mount, UUID player) {
        CompoundTag tag = mount.worldData.getLoadedPlayerTag();
        return tag != null && tag.hasUUID("UUID") && tag.getUUID("UUID").equals(player) ? tag : null;
    }

    public record MountResult(boolean success, ResourceLocation dimension, String error) {
        static MountResult success(ResourceLocation dimension) { return new MountResult(true, dimension, ""); }
        static MountResult failure(String error) { return new MountResult(false, null, error); }
    }

    /** Metadata read off the server thread; the actual ServerLevels are constructed later on the server thread. */
    private record PreparedSave(String folder, LevelStorageSource.LevelStorageAccess access,
                                WorldData worldData, WorldDimensions.Complete complete) {
        void closeWithoutSaving(MinecraftServer server) {
            try {
                synchronized (PATHS) { PATHS.remove(access); }
                access.close();
            } catch (Exception ignored) { }
        }
    }

    private static final class Mount {
        final String folder;
        final LevelStorageSource.LevelStorageAccess access;
        final WorldData worldData;
        final Map<ResourceKey<Level>, ServerLevel> levels = new HashMap<>();
        final Map<ResourceLocation, ResourceLocation> syntheticByOriginal = new HashMap<>();
        final Map<ResourceKey<Level>, ResourceKey<Level>> originalBySynthetic = new HashMap<>();
        Mount(String folder, LevelStorageSource.LevelStorageAccess access, WorldData worldData) {
            this.folder = folder; this.access = access; this.worldData = worldData;
        }
        void closeWithoutSaving(MinecraftServer server) {
            try {
                for (ServerLevel level : levels.values()) level.close();
                synchronized (PATHS) { PATHS.remove(access); }
                access.close();
            } catch (Exception ignored) { }
        }
    }

    private ExternalWorldManager() { }
}
