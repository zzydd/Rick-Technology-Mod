# 两条维护线的差异与移植

**2026-12-05 核对。** 本轮从 `mc/1.21.1-neoforge` 的 `5e81a0d` 移植到 Forge，Forge 从 `24238b4` 更新至 `3ec7e05`。两边主模组均为 `1.0.1`，BTC 均为 `0.0.1`。实际运行证据分别归对应版本。

| 事项 | 1.21.1 NeoForge | 1.20.1 Forge |
|---|---|---|
| 物品 / 实体状态 | Data Components / Data Attachments | ItemStack NBT、`NbtKeys` / `EntityPortalData` |
| 网络与跨维 | Custom Payload、`DimensionTransition` | `SimpleChannel`、`ITeleporter` 与 `PortalInfo` |
| 区块票据 | `TicketController` | 活动端点用 `ForgeChunkManager`，准备阶段用内存区块票据 |
| 目标区块准备 | 入口稳定后才申请票据，以 `getChunkNow` 观察 FULL | 相同的准备时序。通过 `ServerChunkCache.addRegionTicket` 避免 Forge `forceChunk` 同步加载 |
| 门碰撞 | 准备中从开启阶段起阻挡，实体刻结束时检测 | 相同的端点状态和碰撞判定。Forge 通过世界刻结束事件处理可更新的实体 |
| 外部存档 | 同源共享准备，可同时挂载多个源。跨存档仅 Evil Morty | 已有多挂载与相同的开门限制，Rick 源端检查见 `2678884` |
| BTC 边境之地 | 分段 64 位噪声坐标，开放生成阶段，提供 `/rtbtc probe` | 复用分段映射及探测逻辑，在 Forge 的 `ChunkStatus.generate` 调用点处理生成阶段。各版沿用自身的原版地形 |
| BTC 紧急返回 | 倍率用作启动门槛，成功后清空 FE 和传送液 | 同样的启动门槛和清空规则，重生位置使用 1.20.1 的原版解析 |
| 数据包与传送核心 | `recipe/`、`advancement/`、`loot_table/`，沉重核心 | `recipes/`、`advancements/`、`loot_tables/`，已确认的等价材料为回响碎片 |
| 生产映射 | NeoForge 运行时命名和本版 Mixin 配置 | SRG 重混淆、refmap、MixinConnector、Mixin class 60 |

核对位置包括各树的 `PortalPairService.ChunkPreparation`、`PortalEntity`、`ModNetworking`、`ServerConfig`、BTC 的 `ExternalWorldManager`、`world/`、`mixin/` 和资源元数据。上表记录差异，不自动把差异列作缺陷。

## 如何移植一个改动

1. 选定源提交、目标线及希望保持一致的行为。先查移植记录和目标源码，避免重复移植。只需要查看时用 `git show --stat 535bb87`，比较同路径用 `git diff mc/1.20.1-forge mc/1.21.1-neoforge -- <路径>`。两点比较可直接对比树，三点语法需要共同基点。
2. 从目标版本线开任务。独立的文本或纯逻辑改动可按提交移植。涉及映射、加载器、网络或生成阶段时，逐处核对注入点、注册时机和资源目录。保留目标版本专属内容，避免整文件覆盖。
3. 按同一行为用例验证目标版本，记录对应维护线、源提交、目标提交、变更位置、必要差异及测试范围。涉及生产映射需补实际游戏环境证据。
4. 更新目标树的状态与相应设计。跨版本事实变化时再更新这张表。不需要移植的原版本保持不动。

**历史示例**　`fd551c1` 把 1.21.1 的新区块请求改为临时票据，`2678884` 在 Forge 中首次实现准备机制。`80ad4c6` 后把申请时刻推迟至入口稳定。2026-12-05 这一轮移植对齐了该时序，并在 Forge 采用异步内存票据。
