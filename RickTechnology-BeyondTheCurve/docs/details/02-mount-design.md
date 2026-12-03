# 跨存档界面、挂载与背包的演进

> 历史原文 · a9c9168 · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[BTC 架构入口](../ARCHITECTURE.md)标明现行结论。

---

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
