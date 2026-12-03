# 扩展定位与最初阶段计划

> 历史原文 · 3f3a456 · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[BTC 架构入口](../ARCHITECTURE.md)标明现行结论。

---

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
