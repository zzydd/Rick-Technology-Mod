# 两条维护线的差异与移植

**状态基线为 2026-12-04 迁移时的源码。** 1.21.1 起点 `a9c9168`，1.20.1 起点 `3f3a456`。两边主模组都是 `1.0.1`，BTC 都是 `0.0.1`。版本号相同仍可能包含不同功能。维护者按各自的测试与发布进度更新下表。

| 事项 | 1.21.1 NeoForge | 1.20.1 Forge |
|---|---|---|
| 物品 / 实体状态 | Data Components / Data Attachments | ItemStack NBT、`NbtKeys` / `EntityPortalData` |
| 网络与跨维 | Custom Payload、`DimensionTransition` | `SimpleChannel`、`ITeleporter` 与 `PortalInfo` |
| 区块票据 | `TicketController` | `ForgeChunkManager.forceChunk` |
| 目标区块准备 | `47f63fd` 后等入口稳定再申请临时票据 | `2155245` 在 `ChunkPreparation` 构造时申请。两版均以 `getChunkNow` 观察完成态 |
| 禁用门碰撞 | 准备中阻挡实体，覆盖开启阶段，和已确认设计一致 | 当前代码只在稳定阶段且未启用传送时阻挡。开启阶段的差异待处理 |
| 外部存档 | 同源共享准备，可同时挂载多个源。跨存档仅 Evil Morty | 已有多挂载与相同的开门限制，Rick 源端检查见 `2155245` |
| BTC 边境之地 | `a9c9168` 分段 64 位噪声坐标，开放生成阶段，新增 `/rtbtc probe` | 保留 32 倍晶格投影、阶段限制及本版 Mixin。未移植上述提交 |
| 数据包与传送核心 | `recipe/`、`advancement/`、`loot_table/`，沉重核心 | `recipes/`、`advancements/`、`loot_tables/`，回响碎片 |
| 生产映射 | NeoForge 运行时命名和本版 Mixin 配置 | SRG 重混淆、refmap、MixinConnector、Mixin class 60 |

核对位置包括各树的 `PortalPairService.ChunkPreparation`、`PortalEntity`、`ModNetworking`、`ServerConfig`、BTC 的 `ExternalWorldManager`、`world/`、`mixin/` 和资源元数据。上表记录差异，不自动把差异列作缺陷。

## 如何移植一个改动

1. 选定源提交、目标线及希望保持一致的行为。先查移植记录和目标源码，避免重复移植。只需要查看时用 `git show --stat a9c9168`，比较同路径用 `git diff mc/1.20.1-forge mc/1.21.1-neoforge -- <路径>`。两点比较可直接对比树，三点语法需要共同基点。
2. 从目标版本线开任务。独立的文本或纯逻辑改动可按提交移植。涉及映射、加载器、网络或生成阶段时，逐处核对注入点、注册时机和资源目录。保留目标版本专属内容，避免整文件覆盖。
3. 按同一行为用例验证目标版本，记录对应维护线、源提交、目标提交、变更位置、必要差异及测试范围。涉及生产映射需补实际游戏环境证据。
4. 更新目标树的状态与相应设计。跨版本事实变化时再更新这张表。不需要移植的原版本保持不动。

**历史示例**　`d9ee21b` 把 1.21.1 的新区块请求改为临时票据，`2155245` 在 Forge 中实现了对应准备机制。后续 `47f63fd` 调整了申请时机，不能把前一次移植记录当成后一次变更也已完成的依据。
