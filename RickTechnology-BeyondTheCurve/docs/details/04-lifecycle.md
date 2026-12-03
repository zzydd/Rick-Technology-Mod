# 紧急返回、挂载生命周期与开发运行

> 历史原文 · 3f3a456 · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[BTC 架构入口](../ARCHITECTURE.md)标明现行结论。

---

## Emergency return

The emergency return key is registered as a normal configurable Minecraft key mapping and defaults to `F4`. The server accepts the request only while the main hand contains a Rick Technology portal gun that is not cooling down and has at least ten portal-fluid uses plus fifty times that tier's normal opening FE cost. It resolves the player's actual respawn transition (falling back to the overworld spawn under vanilla rules), performs the transition without consuming a respawn-anchor charge, then deducts those exact costs and applies a five-minute vanilla item cooldown. Configuration GUI access remains available during cooldown, while normal firing and repeated emergency return are rejected. Portal-travel and vanilla explosion sounds are broadcast at both ends after success. Invalid or failed requests consume nothing.

## External-save mount lifecycle

External saves are mounted directly; no temporary world copy is created. The mounted `ServerLevel`, chunk storage, entity storage and scheduled data all read from and save to the selected source save. Ordinary autosaves therefore persist changes to the source while it is mounted, and switching or leaving the main world performs a final synchronous save before closing the external storage session.

Only one source save is mounted at once, while all selected dimensions from that source may be exposed under synthetic keys such as `rick_technology_btc:external/<save-uuid>/<original-dimension>`. Selecting another source in the GUI is always a local target-editing operation and never changes the active mount. Actual portal creation may switch sources only when no player remains inside the old mounted levels. Before that safe switch, all portals and chunk tickets referencing the old mount are closed, pending saves are flushed, and the old session lock is released. If a player remains inside, or any pre-unmount/mount step fails, the request is rejected and the previous mount stays active; it must never unload a world beneath a player or leave two writable sessions aimed at the same source.

## Development runtime layout

Child development runs register both the parent `rootProject.sourceSets.main` and the expansion source set as Mod sources. The Gradle project dependency is compile-only. Do not change it back to a runtime `implementation` dependency: that makes ModDev load the parent from `build/libs`, and rebuilding can replace the JAR while SecureJarHandler still holds its old class index.
