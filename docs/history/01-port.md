# 2026-08-17 至 21 · Forge 移植与 BTC 接入

> 历史原文 · 25453df · DEVELOPMENT_HISTORY.md。日期、路径、规则和验证范围按记录当时理解。[历史索引](../DEVELOPMENT_HISTORY.md)标明现行结论。

---

# Rick Technology 关键开发历史（Forge 1.20.1）

> 状态：`[历史记录]`
> 当前行为以 `PROJECT_STATUS.md`、架构文档和代码为准。

本文件记录本工程（1.20.1 兼容版）的关键演进、移植差异、修复记录与被替代方案。功能上游为 1.21.1 工程（GPT 主导，只读）；本工程为等价重构与生产环境适配。

## 迁移到 Forge 1.20.1（2026-08-17）

- 从 NeoForge 1.21.1 完整迁移：Forge 47.4.22、ForgeGradle `[6.0,6.2)`、Gradle 8.8、Java 17；工具链项目内化（`.gradle-home/` + `.tools/jdk-17`），**必须用 `gradlew.bat`**。
- 关键适配：Data Components→ItemStack NBT（`util/NbtKeys`）；Data Attachments→实体持久 NBT（`util/EntityPortalData`）；Custom Payload→SimpleChannel；`TicketController`→`ForgeChunkManager.forceChunk`+`PortalTicketLedger`；`DimensionTransition`→ITeleporter+PortalInfo；实体交互改 `LevelTickEvent` 区块扫描；数据包目录复数（`recipes/`、`advancements/`、`loot_tables/`）；Tooltip 颜色改 § 参数内嵌。
- 修复：SimpleChannel 必须主类构造期初始化；同维度非玩家实体传送用原地 `moveTo`（原版同维度重建实体 UUID 冲突）；矿石标签目录复数（`tags/blocks`、`tags/items`）。

## 二轮移植：1.21.1 最新代码 + Beyond the Curve（2026-08-21）

- 移植主模组：传送历史、随机坐标、坐标点排序、Enter 确认、维度名、客户端扩展 API、`RickTechnologyApi` 服务端扩展点（外部维度异步准备/极端坐标开关/门户足迹校验）、`preparePending` 异步半门。
- 首次移植 BTC 子工程（17 个 Mixin）：MixinConnector manifest 注册；mixin 编译 class 60；dev 运行 refmap 回映射；接口目标改普通类注入点（`NoiseChunk` 构造 @Redirect、`LevelRenderer` 满亮合并）；`ChunkStatus.generate` 签名适配。
- 运行时修复：外部存档 `readSaveData` 必须用 `RegistryOps`（否则 "Not a registry ops"）；网络层按方向注册 + S2C handler 收口；极端坐标门可见性修复（`EntitySectionStorageMixin`/`PersistentEntitySectionManagerMixin`）。
