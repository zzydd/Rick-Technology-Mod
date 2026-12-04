# 扩展定位与最初阶段计划

> 历史原文 · 11b668b · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[BTC 架构入口](../ARCHITECTURE.md)标明现行结论。

---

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
