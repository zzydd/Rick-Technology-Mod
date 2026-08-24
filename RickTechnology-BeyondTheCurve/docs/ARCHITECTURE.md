# Rick Technology: Beyond the Curve — Architecture

> **1.20.1 移植说明（2026-08-22 更新）**：本工程已迁移为 **Forge 1.20.1**（Forge 47.4.22、ForgeGradle 6、Gradle 8.8、Java 17），下文正文保留 1.21.1/NeoForge 设计基线措辞；凡与移植冲突之处，以 1.20.1 工程根目录 `AGENTS.md` 的迁移记录为准。与 1.21.1 的关键差异：mixin 配置经 `MixinConnector`（manifest 属性）在 modlauncher inject 阶段注册；`ChunkStatusMixin`（1.20.1）对应 1.21.1 的 `ChunkStepMixin`，`NoiseChunkMixin`（构造内 @Redirect 调用点）对应 `AquiferMixin`，客户端满亮逻辑并入 `LevelRendererMixin.getLightColor` 两个重载（对应 1.21.1 的 `BlockAndTintGetterMixin`）；mixin 类编译为 Java 16（class 60），dev 运行依赖 refmap 回映射（`mixin.env.remapRefMap=true` + `createSrgToMcp/output.srg`）。紧急返回默认键实际为 **F4**（见下文章节，与代码一致）。1.21.1 参考工程：`D:\MinecraftDev\RickPortalTechnology`（NeoForge，只读，做移植/格式对照时以它为准）。

## Identity

- Display name: Rick Technology: Beyond the Curve / 瑞克科技：曲线之外
- Mod ID: `rick_technology_btc`
- Java package: `cn.zzydd.mcmod.rick_technology_btc`
- Required parent mod: `rick_technology`
- Minecraft 1.21.1, NeoForge 21.1.244, Java 21

This is an optional client-and-server expansion. The parent mod must remain fully usable without it and never directly loads expansion classes.

## Confirmed scope

1. Outside a configured world border, an entity that legitimately arrived through an Evil Morty yellow portal may place, break and interact with blocks. Spawn protection and ordinary permission checks remain active.
2. Replace the vanilla red world-border vignette with a small translucent HUD whose language-file-formatted text distinguishes the runtime world border, the 30,000,000 absolute border, the Far Lands warning strip, the modern Far Lands and the signed-int code-limit warning strip.
3. A later phase removes the hard coordinate guards up to the signed `int` range. Borderland rendering, precision and terrain faults are accepted; crashes, hangs and save corruption are not promised to be recoverable.
4. A later single-player-only feature directly mounts dimensions from another save in the current game instance. It does not copy the save: loaded chunks and entities use the source save's storage and normal server saves write changes back to that source in real time. The external save must be compatible and no automatic backup is created. Exactly one external save may be mounted at a time. Selecting or confirming a different target only edits the gun; the authoritative mount occurs when the player actually opens a portal. If the player is still physically inside the currently mounted external save, mounting a different source is refused until the player returns to the main save. The active external save otherwise remains mounted until a safe switch or the current main world is left.
5. External save selection is restricted to the current instance's saves directory. Unreadable metadata, unresolved generators, version/mod/content mismatch, active locks and ambiguous dimension data cause refusal.
6. External player data is opened through a dedicated inventory key. Missing matching UUID data opens an empty upper inventory. Writes go back to the selected save.
7. Emergency return defaults to `F4`, only works while a portal gun is in the main hand, returns the player to their respawn point and clears all FE and portal uses from that gun. It is registered through Minecraft's normal key-mapping system and remains user-configurable.
8. The external-player inventory screen defaults to `O` and is also a normal configurable key mapping. Its upper inventory edits the matching UUID player data in the currently mounted source save; missing data opens empty and is only created when changes are written.

## Phase plan

- Phase 1 (verified): independent module, Mixin foundation, stable parent API, border interaction, vignette replacement and HUD.
- Phase 2 (current): hard-coordinate bypass, experimental modern Far Lands worldgen, emergency return and recovery guards.
- Phase 3: external-save compatibility scanner and read-only inventory prototype, then explicit write-back.
- Phase 4: live external dimension mounting, lifecycle save/unload, and Evil Morty save/dimension target UI.

## External-save implementation status (2026-08-20)

The first live implementation now spans both former phases. The Evil Morty screen uses a parent-owned client extension
hook, so the parent never resolves an expansion class. It exposes two inline cycling buttons for save and dimension
only when BTC is installed; selecting a save never opens a separate screen. Opening the gun GUI performs one metadata
scan that returns every compatible save together with its complete dimension list. Cycling the save button immediately
replaces the dimension button's candidates from that pre-scanned list, but performs no mount, unmount or dimension
transition. Confirming the gun screen also only stores the selected target. The server revalidates metadata and mounts
the source only when a portal is actually fired. Synthetic dimension IDs remain the internal target keys, but the button renders only each
source save's original dimension ID, avoiding the long BTC prefix and save UUID. Reopening the GUI restores the
currently mounted save instead of resetting its label. The
server enumerates sibling directories under the active instance's `saves` directory, excludes the
current world and symlinks, rejects active session locks, and compares Minecraft data version plus the exact loaded
world-content mod/version set before returning selectable dimensions. Newly installed client-only utility mods that
register no server/world content are ignored by this comparison, so an F3/HUD optimization does not invalidate older
saves; added content mods, removed recorded mods and content-mod version mismatches remain hard failures. Client save
and dimension caches are cleared when leaving a world and rebuilt from the next integrated server.

Selecting a save opens a real `LevelStorageAccess` lock and decodes that save's `WorldData` and `LevelStem` registry.
Each source dimension is installed under a synthetic `rick_technology_btc:external/...` key, while a storage-path
Mixin redirects chunk, entity and dimension-data paths back to the source dimension directory before `ServerLevel`
construction. Chunk/entity autosaves therefore write directly to the source. External `level.dat` metadata is saved
on external level saves and during synchronous unmount. Switching closes the player's active portal pair, flushes
levels, removes them from the server world map and releases the old session lock before installing the new mount. A
switch to a different source is rejected while any player is physically inside the old mount; the world is never
unloaded from underneath a player. This avoids an unsolicited loading-terrain transition followed by a synchronous
main-thread flush that can stall the integrated server.

The configurable `O` mapping opens a 36-slot external main inventory above the current player's inventory. It reads
the matching UUID player data from the mounted source. For the single-player owner, `level.dat/Data/Player` is the
authoritative source and is synchronized together with `playerdata/<UUID>.dat`; this prevents the embedded player tag
from restoring an old inventory next time that save is opened normally. Missing data shows an empty inventory. Writes
preserve armor/offhand and all unrelated player NBT and occur only if the displayed main inventory actually changed.
The configurable emergency return mapping defaults to `F4`.

## Boundary authorization

The parent mod owns the persistent yellow-border pass and configuration. This expansion calls `RickTechnologyApi.hasYellowBorderPass` and never duplicates or fabricates authorization. The server mixin redirects only `WorldBorder.isWithinBounds` inside `ServerLevel.mayInteract`, preserving spawn protection. Client interaction guards are relaxed only so packets reach the authoritative server.

## Extreme-coordinate authorization

The parent API exposes an opt-in capability flag and a narrowly scoped transition context. Installing this expansion enables the flag; only yellow-portal validation uses it to bypass `Level.isInSpawnableBounds`. During the actual yellow transition, the context permits `Entity.absMoveTo` to retain signed-`int` X/Z values instead of clamping to ±30,000,000. After arrival, the persistent yellow-border pass authorizes subsequent server movement packets. Client entity positions accept the authoritative server packet without applying the vanilla clamp again.

`ServerGamePacketListenerImpl.teleport` contains an additional authoritative position application immediately before sending `ClientboundPlayerPositionPacket`. For an authorized extreme transition only, the expansion redirects that `ServerPlayer.absMoveTo` call to `moveTo`, preserving the same position/rotation reset while avoiding the hidden ±30,000,000 clamp. Without this redirect the client briefly receives the extreme target while the server player remains clamped, causing the next synchronization to pull the player back.

Vanilla also enforces the hard limit independently after arrival: `Player.tick` clamps X/Z to ±29,999,999 every tick, and entity collision collection inserts the configured `WorldBorder` as a rigid collision shape. The expansion bypasses both only for an authorized yellow-border entity (and the authoritative extreme-position client path). These are separate from teleport placement and movement-packet clamps; all four paths must remain covered or the player will be pulled or pushed back immediately after apparently arriving.

The expansion intentionally does not repair far-coordinate rendering, precision, lighting, collision or terrain anomalies. Coordinates remain limited only by signed `int` X/Z. Beginning at block coordinate `33,554,432` on either X or Z axis, BTC marks the affected chunks as the experimental **modern Far Lands** region. While those chunks execute biome and base-terrain sampling, BTC disables vanilla `PerlinNoise`'s `33,554,432` coordinate wrapping and lets the current Minecraft 1.21.1 noise algorithm consume large coordinates. Precision loss, sharp walls, seams, broken lighting and dimension-specific distance phenomena are desired output rather than defects to normalize. This applies to every dimension and every noise-based generator that reaches the vanilla sampler; BTC does not promise that every custom generator will produce terrain.

Because the historical deeper noise failures lie beyond signed-int world coordinates, BTC simulates increasing horizontal precision loss across the reachable range. An implementation that translated every Perlin input near `2^52` collapsed modern multi-frequency density signals into constants and produced an endless ocean. A later experiment rounded each frequency-scaled `ImprovedNoise` octave through single precision (`double -> float -> double`), but its in-game terrain was less satisfactory and was rolled back. The active implementation keeps the real horizontal sampling position, progressively quantizes each affected X or Z input from a `0.5` to `12.0` step, then applies sign-preserving square-root shaping with a `3.0` to `8.0` output gain. X and Z degrade independently, Y remains untouched, and the effect begins at `33,554,432`. This is an artistic simulation using the current 1.21.1 density router rather than a byte-for-byte recreation of the historical generator.

Only terrain-oriented stages remain active there: biomes, noise, surface, carvers and light. Structure starts/references, decoration features and mob spawning are permanently skipped in modern Far Lands chunks. This also intentionally removes ores, trees, vegetation, lakes and other placed features; the goal is the raw terrain surface, not a fully playable distant world. The stage wrapper catches ordinary synchronous and asynchronous terrain-generation failures and records a rate-limited `[BTC_FARLANDS]` warning. Non-light terrain stages may still advance with a partial chunk so an isolated density/surface fault degrades to broken or empty terrain. `INITIALIZE_LIGHT` and `LIGHT` are deliberately different: failure remains exceptional and aborts the requesting portal transaction, because marking a chunk lit after a missing `DataLayer` can poison later random ticks and world saving. `VirtualMachineError` (including an actual JVM out-of-memory condition) is deliberately not swallowed because continuing the same process after VM integrity failure is unsafe. Existing already-generated chunks are never rewritten.

Vanilla aquifers and structure placement sample beyond their owning chunk. Therefore the exception guard and structure/feature suppression begin one chunk earlier, at `33,554,416`, while unwrapped modern-Far-Lands noise still begins exactly at `33,554,432`. The guard chunk keeps ordinary wrapped terrain noise; the earlier protection exists only to prevent a neighbour structure such as buried treasure from querying an unrepresentable aquifer position and terminating the chunk executor.

The normal `NoiseBasedAquifer` cannot represent modern Far Lands coordinates: its location/cache index calculation depends on the packed 26-bit block-coordinate domain and produces negative indices before density terrain can be written. Throughout both the one-chunk safety guard and unwrapped large-coordinate region, BTC replaces only this aquifer instance with vanilla's cache-free disabled/global-fluid implementation. The guard chunk keeps wrapped base density noise, while modern Far Lands density and surface noise remain unwrapped; complex local underground water/lava bodies are not promised. This is an intentional subsystem fallback rather than a correction of the distance terrain.

This protection is a containment policy, not a compatibility promise. Vanilla `BlockPos` still encodes X/Z in 26 signed bits, entity sections have their own packed-key limits, and third-party generators may retain additional coordinate assumptions. BTC attempts to keep the server future and save pipeline convergent by skipping the failing stage; it does not alter the anomalous coordinates or substitute a corrected terrain algorithm. These dangerous changes exist only in the optional Beyond the Curve module.

The client light engine also aliases section keys at this coordinate domain, producing incoherent black patches even when the LIGHT stage completes. As a deliberate visual fallback, all block and sky light queries at absolute X or Z `>= 33,554,432` return level 15, and direct packed-light render queries return `FULL_BRIGHT`. This does not modify server light data or terrain and does not attempt physically correct skylight: exposed surfaces, walls and caves in modern Far Lands are all rendered at maximum light for visual consistency.

Entity collision sections have a separate packed-key boundary and internally expand each query by two blocks. The final positive section is already unsafe before a query crosses the packing seam: its last ordered key is `Long.MAX_VALUE`, and vanilla adds one to form the exclusive subset end, wrapping it to `Long.MIN_VALUE`. Merely protecting portal exit validation is insufficient because the next ordinary `Entity.move` tick, Jade ray trace, pickup, attack or push query enters the same index. For AABBs outside the safe packed range, the expansion avoids constructing that overflowing key interval and instead linearly inspects already loaded section objects. Normal-coordinate queries retain vanilla's indexed path.

2026-08-21 correction: extreme entity-section queries no longer return an unconditional empty result. They linearly inspect the already loaded section objects rather than constructing the overflowing packed-key sub-range, preserving visibility and interaction for loaded entities without changing vanilla's packed storage format. An attempted companion rule that forced every extreme section to report `TICKING` was removed: chunk status transitions could call `startTracking` twice for the same entity and crash the server with `Entity is already tracked!`. Tracking lifecycle remains owned by vanilla.

Persisted entity positions are restored under a narrowly scoped NBT-load authorization when the saved `Pos` lies beyond ±30,000,000. Both vanilla `Entity.absMoveTo` overloads—three-argument and position-plus-rotation—must route horizontal clamping through this authorization; NBT loading uses the latter path. Covering only the three-argument overload leaves players and ordinary entities clamped on world reload even though live yellow-portal transitions work.

Intentionally skipped stages and non-light failed stages advance the `ProtoChunk` status needed by the rest of the pipeline. Successful light initialization installs the server light-engine reference and initializes light sources before advancing; failed light stages never advance. Because the FEATURES stage is never run inside modern Far Lands, there is no BTC feature task writing trees or ores outward from those chunks; writes from the final ordinary neighbour remain vanilla behaviour at the transition seam.

The last signed-int chunks remain intrinsically dangerous because vanilla `FULL` generation can request neighbour holders beyond representable block coordinates. By explicit project policy, BTC nevertheless exposes the complete `Integer.MIN_VALUE..Integer.MAX_VALUE` horizontal range to authorized yellow-portal entities. Portal footprint validation now rejects only geometry that actually crosses the signed-int hard limit; authorized absolute movement, movement packets, per-tick player clamping and persisted extreme-position restoration use those exact hard bounds rather than a terminal safety strip. The `2,147,483,000+` band is a red HUD warning only. Remote portal preparation retains its 60-second transaction timeout, and timeout or an exceptional light/generation result still closes the waiting entrance and releases the owner's pending-open state without consuming resources. `INITIALIZE_LIGHT` and `LIGHT` failures remain exceptional instead of being persisted as completed chunks. These safeguards reduce hangs and save pollution but do not promise stable vanilla generation at the final coordinates.

Yellow-border authorization is installed for the destination dimension before the position transition and finalized immediately afterward. This prevents a same-tick player clamp, border collision or interaction check from seeing the newly arrived entity without its valid pass and producing a one-frame rollback or rejected block edit.

Vanilla client chunk tracking has a separate packed-position alias. `ChunkMap.move` normally compares `SectionPos.asLong()` values to decide whether a player changed tracked section; at extreme coordinates distinct sections can pack to the same long value (notably around block `536,870,912`), leaving terrain present server-side while the client receives neither a new chunk center nor normal entity tracking updates. BTC replaces only that decision with an equality comparison of the complete X/Y/Z `SectionPos`. It does not expand the vanilla packet coordinate formats, but it prevents the false “player did not move” result for representable signed-int sections.

## Emergency return

The emergency return key is registered as a normal configurable Minecraft key mapping and defaults to `F4`. The server accepts the request only while the main hand contains a Rick Technology portal gun that is not cooling down and has at least ten portal-fluid uses plus fifty times that tier's normal opening FE cost. It resolves the player's actual respawn transition (falling back to the overworld spawn under vanilla rules), performs the transition without consuming a respawn-anchor charge, then deducts those exact costs and applies a five-minute vanilla item cooldown. Configuration GUI access remains available during cooldown, while normal firing and repeated emergency return are rejected. Portal-travel and vanilla explosion sounds are broadcast at both ends after success. Invalid or failed requests consume nothing.

## External-save mount lifecycle

External saves are mounted directly; no temporary world copy is created. The mounted `ServerLevel`, chunk storage, entity storage and scheduled data all read from and save to the selected source save. Ordinary autosaves therefore persist changes to the source while it is mounted, and switching or leaving the main world performs a final synchronous save before closing the external storage session.

Only one source save is mounted at once, while all selected dimensions from that source may be exposed under synthetic keys such as `rick_technology_btc:external/<save-uuid>/<original-dimension>`. Selecting another source in the GUI is always a local target-editing operation and never changes the active mount. Actual portal creation may switch sources only when no player remains inside the old mounted levels. Before that safe switch, all portals and chunk tickets referencing the old mount are closed, pending saves are flushed, and the old session lock is released. If a player remains inside, or any pre-unmount/mount step fails, the request is rejected and the previous mount stays active; it must never unload a world beneath a player or leave two writable sessions aimed at the same source.

## Development runtime layout

Child development runs register both the parent `rootProject.sourceSets.main` and the expansion source set as Mod sources. The Gradle project dependency is compile-only. Do not change it back to a runtime `implementation` dependency: that makes ModDev load the parent from `build/libs`, and rebuilding can replace the JAR while SecureJarHandler still holds its old class index.
