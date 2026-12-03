# Rick Technology: Beyond the Curve — Architecture

> Status: `[current authority]`; synchronized with the 2026-08-25 implementation. Historical experiments are explicitly identified as such.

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
4. A single-player/integrated-server-only feature directly mounts dimensions from other saves in the current game instance. It does not copy a save: loaded chunks and entities use the source save's storage and normal server saves write changes back to that source in real time. Compatible saves may be mounted concurrently. A mount remains active while a player is inside it or an active portal pair references it, then is saved and released automatically. Selecting or confirming a target only edits the gun; the authoritative mount occurs when the player actually opens a portal.
5. External save selection is restricted to the current instance's saves directory. Unreadable metadata, unresolved generators, version/mod/content mismatch, active locks and ambiguous dimension data cause refusal.
6. External player data is opened through a dedicated inventory key. Missing matching UUID data opens an empty upper inventory. Writes go back to the selected save.
7. Emergency return defaults to `F4`, only works while a portal gun is in the main hand, returns the player to their respawn point, consumes configurable multiples of FE and portal uses, applies configurable damage and starts a configurable item cooldown. It is registered through Minecraft's normal key-mapping system and remains user-configurable.
8. The external-player inventory screen defaults to `O` and is also a normal configurable key mapping. Its upper inventory edits the matching UUID player data in the currently mounted source save; missing data opens empty and is only created when changes are written.

## Phase plan

- Phase 1 (verified): independent module, Mixin foundation, stable parent API, border interaction, vignette replacement and HUD.
- Phase 2 (implemented, experimental): hard-coordinate bypass, modern Far Lands worldgen, emergency return and recovery guards.
- Phase 3 (implemented): external-save compatibility scanner and external inventory read/write.
- Phase 4 (implemented, testing): live multi-save dimension mounting, lifecycle save/unload, and Evil Morty save/dimension target UI.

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

Actual portal preparation opens a real `LevelStorageAccess` lock and decodes that save's `WorldData` and `LevelStem` registry.
Each source dimension is installed under a synthetic `rick_technology_btc:external/...` key, while a storage-path
Mixin redirects chunk, entity and dimension-data paths back to the source dimension directory before `ServerLevel`
construction. Chunk/entity autosaves therefore write directly to the source. External `level.dat` metadata is saved
on external level saves and during synchronous unmount. Multiple compatible saves may be mounted at once. Each mount
is retained while any player is physically inside one of its levels or an active portal pair references it. A periodic
server-thread lifecycle pass saves, removes and releases only mounts with neither kind of reference, so opening a
portal from one external save to another never unloads the world beneath a player. Concurrent requests for dimensions
in the same save share one preparation future; timeouts and late results release their `LevelStorageAccess` instead of
leaking a session lock.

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

The expansion intentionally does not repair far-coordinate rendering, precision, lighting, collision or terrain anomalies. Coordinates remain limited only by signed `int` X/Z. Beginning at block coordinate `33,554,432` on either X or Z axis, a column belongs to the experimental **modern Far Lands**. Inside `±33,554,432` world generation is untouched vanilla.

### 64-bit noise coordinates (2026-12-03)

Vanilla terrain is a pure function of the block coordinate after `(double)blockX`. The classic Far Lands mechanism is still present in 1.21.1: `old_blended_noise` (the retained Beta terrain noise, `684.412 × xz_scale 0.25 = 171.103` per block) feeds `ImprovedNoise`, whose `Mth.floor` saturates at the int limit and leaves an enormous fractional remainder. Only `PerlinNoise.wrap`, which folds every octave input into `±33,554,432`, hides it. BTC therefore changes no noise mathematics. In a modern Far Lands column it (1) removes the wrap and (2) substitutes a 64-bit *noise coordinate* for the block coordinate, so the unchanged vanilla density functions return what vanilla computes at that 64-bit position. There is no projection, output clamp or NaN filtering; Infinity/NaN reach the router exactly as vanilla produces them.

The substitution is position-based, not chunk-scoped. `FarLandsNoiseCoordinates.map` is a pure function of the real block coordinate and is applied wherever vanilla reads block X/Z for noise: `minecraft:noise`, `shift`, `shift_a`, `shift_b`, `shifted_noise`, `weird_scaled_sampler`, `old_blended_noise`, surface depth/secondary noise, clay bands and surface-rule noise thresholds. The wrap bypass is a thread-local scope opened only around those samples. Biome climate sampling, preliminary surface level, aquifer noises, ore veins and carver/structure height queries all go through the same density functions and therefore agree with each other. Not mapped (real coordinates, detail-level differences only): badlands/iceberg pillar noises, End island noise and position-seeded random sources.

The mapping is split into fixed 1:1 bands of the real absolute coordinate (mirrored by sign, per axis). Band offsets are multiples of 16 so the 4-block cell grid and chunk grid match a genuine 64-bit world. Each anchor places the reported layer about 1,024 blocks inside its band:

| Real absolute X/Z | Noise coordinate at band start | Purpose |
|---|---|---|
| `33,554,432` | identical | native, already inside the wall layer |
| `100,000,000` | ≈ `12,550,822` | classic Far Lands wall face |
| `200,000,000` | ≈ `1,004,065,918` | selector-noise overflow (no visible change) |
| `300,000,000` | ≈ `4,218,498,602` | walls become stretched caves |
| `400,000,000` | ≈ `5,399,678,345` | reported second change (pillars) |
| `500,000,000` | ≈ `16,874,452,464` | fading layer: density becomes NaN, only fluids remain |
| `600,000,000` | ≈ `53,996,783,454` | deep inside the fading layer |
| `700,000,000` | identical | native again up to the signed-int limit |

Layer coordinates come from the community investigation published by SysWOWBrO3 with material from INF32768 (bilibili BV1VymqYsExv). Probe evidence (dedicated server, fresh world): the wall appears between noise `12,549,992` and `12,551,792`; walls become caves between `4,218,497,768` and `4,218,499,568`; terrain disappears between `16,874,551,440` and `16,874,851,440`. Already-generated chunks are never rewritten, so changing the band table only affects new chunks. The HUD shows the noise coordinate in modern Far Lands columns.

Superseded: the 32× legacy-lattice projection in `ImprovedNoise`, its `[-8, 8]` output clamp and the chunk-scoped noise context were removed. They changed the noise function itself, compressed terrain horizontally and erased the native Infinity/NaN fading layer.

### Generation stages

All vanilla stages run near and inside the modern Far Lands, including structure starts/references, features and spawning. The stage wrapper catches ordinary synchronous and asynchronous failures of non-light stages, records a rate-limited `[BTC_FARLANDS]` warning and advances with the partial chunk. `INITIALIZE_LIGHT` and `LIGHT` remain exceptional and abort the requesting portal transaction, because marking a chunk lit after a missing `DataLayer` can poison later random ticks and world saving. `VirtualMachineError` is never swallowed. Errors found in testing are fixed at their cause rather than suppressed:

- `MineshaftPieces$MineShaftPiece.isInInvalidLocation` computes its biome probe centre as `(min + max) / 2` in `int`, which overflows beyond `2^30` and queries a chunk outside the generation region. BTC computes the same truncating midpoint in 64-bit arithmetic.
- `Aquifer$NoiseBasedAquifer` caches aquifer centres as packed `BlockPos` longs (26-bit X/Z), which wrap beyond `33,554,432` and produce negative cache indices. From the one-chunk guard at `33,554,416` outward, BTC packs X/Z relative to the aquifer's own grid origin and adds it back on unpack, so every centre is exact; elsewhere the origin is zero and behaviour is byte-identical. The former disabled/global-fluid aquifer fallback was removed.

The guard still starts one chunk early at `33,554,416` because aquifers and structures sample neighbour chunks; that chunk keeps wrapped vanilla terrain noise.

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

Cross-save travel is exclusively an Evil Morty portal-gun capability. The parent validates both directions: Prototype and Rick guns cannot target a synthetic external-save dimension, and the Rick gun cannot fire while its owner is physically inside an external-save dimension. Configuration access and ordinary target editing remain available there because neither performs a transition. The firing service repeats the authoritative checks so persisted targets, history entries and crafted packets cannot bypass the restriction. Closing an existing portal remains available as a safety operation.

Multiple source saves may be mounted concurrently, while all selected dimensions from each source are exposed under synthetic keys such as `rick_technology_btc:external/<save-uuid>/<original-dimension>`. Selecting another source in the GUI is always a local target-editing operation and never changes active mounts. Actual portal creation prepares the requested source; simultaneous players requesting the same source share one preparation and one writable session. A source is unmounted only after no player remains inside it and no active portal references any of its dimensions. Failures preserve other mounts and must release any newly acquired session lock.

## Development runtime layout

Child development runs register both the parent `rootProject.sourceSets.main` and the expansion source set as Mod sources. The Gradle project dependency is compile-only. Do not change it back to a runtime `implementation` dependency: that makes ModDev load the parent from `build/libs`, and rebuilding can replace the JAR while SecureJarHandler still holds its old class index.
