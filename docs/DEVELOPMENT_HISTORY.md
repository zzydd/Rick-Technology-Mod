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

## 双版本代码审查修复（2026-08-22）

- 按 `docs/CODE_REVIEW_STANDARDS.md` 审查，修复：`ExternalWorldManager.mount` 用 RegistryOps；`setTarget` 服务端校验（维度黑名单 + y 范围）；黄门判定复用 `hasYellowBorderPass`；`cancelPendingPair` 清理 activePairByOwner；waypoint 名称 trim 校验；`WorldgenFailureTracker` 抽普通类（mixin 类不能有非私有 static）；`afterLevelTick` 按门 Y±16 查询；可见性方案 B（完整 int 坐标范围）；`ExtremeServerLoadGuard` 暂停误报（栈特征判断）。

## 配置系统（2026-08-22）

- 全面数值配置化，设计基准 `docs/CONFIG_SYSTEM_DESIGN.md`（1.21.1 先行、用户游戏内验证 27 项通过后移植）。
- `closingDamageMode` 默认改 `NORMAL`（用户拍板）；发射器能耗新公式 `standard×(r/16)²`；随机坐标 `maxRandomPortalDistance`；BTC 紧急返回/伤害/跨存档开关入配置。
- 1.20.1 特有：配置**按存档存放**于 `saves/<世界>/serverconfig/rick_technology-server.toml`。

## 对齐 1.21.1 完善（2026-08-24）

- 6 大方向 13 文件：传送历史分页（每页 100 条、滚动按需加载）；数值溢出/饱和防护（receiveEnergy 防负、发电机 `saturatedTicks/saturatedEnergy`、发射器 `isFinite` 饱和、BTC `saturatedScaledCost`）；随机坐标 long 采样；发射器 `maxRadius` 配置下限 8；`cancelPendingPair` 失败恢复旧活动门映射；BTC `ExternalWorldManager` 并发准备共享（PREPARATIONS 会话锁 + 30 秒超时 + 迟到释放）。

## 自动化代码测试设施（2026-08-24，当前临时断开）

- 独立目录 `自动化代码测试/`：JUnit 单测 9 类 + GameTest 集成 16 场景 + JaCoCo；一键脚本（UTF-8 + chcp 65001）两轮全绿（16/16）。
- 已临时断开：build.gradle 测试配置全部回滚、目录保留；`src/main/java` 测试时只读规范仍有效。1.21.1 未接入。

## 生产 jar 验证与修复（2026-08-25）

- **BTC 注入失败**：Mixin 0.8.5 注解处理器不为 @Shadow 字段/方法生成 refmap 条目 → 生产（srg 域）找不到；修复为 7 处 @Shadow 改 **@Accessor/@Invoker**（映射正常生成）。1.21.1 生产为 mojmap 域不受影响。
- **主模组崩溃**：`MapColor.DEEPSLATE`（1.21 新增字段，1.20.1 原版无；dev 47.4.22 patch 有、游戏 47.4.13 无）→ 改 `MapColor.COLOR_GRAY`。
- 教训：**1.20.1 产物 jar 必须用真实游戏 Forge 版本（47.4.13）验证**，dev 环境不能代表生产。

## 图标物品、成就图标与模组图标（2026-08-25）

- 对齐 1.21.1 新增 3 个内部图标物品 `blue/green/yellow_portal_icon`（不加入创造页签、无配方）；3 个成就图标改为对应颜色图标。
- 模组图标（logoFile）：主模组=绿色传送门、BTC=金色传送门（两版同步）。

## 对齐 1.21.1 区块准备重构与 Rick 源端守卫（2026-08-29）

- 区块准备从 `prepareChunksSequentially`（串行 getChunkFuture + orTimeout）改为**临时票据驱动 `ChunkPreparation`**（对齐 1.21.1 8-28 重构）：`ModChunkTickets` 补 `acquire/releasePreparationTickets`（ForgeChunkManager 非 ticking 票据，对应 1.21.1 `PORTAL_PREPARATION` TicketController）；`ChunkPreparation` 以临时票据启动目标区块生成，`tick()` 仅用 `getChunkNow` 观察已完成的 FULL 区块（不阻塞服务器线程），60 秒超时，`cancel/fail` 幂等释放票据。
- 准备生命周期接入会话：pending 准备按 pairId 登记 `chunkPreparationByPair`；`finishChunkPreparation`（whenComplete finally 幂等清理 + 释放票据）、`cancelChunkPreparation`（关闭/停服时取消并清 pending 所有者）；`beginClosing` 与 `beginServerShutdown` 先取消在途准备。
- 目标缺失区块探测改为 `getChunkSource().getChunkNow(...) == null`（对齐 1.21.1，替代 `hasChunk`）。
- **Rick 枪源端守卫**：`PortalPairService.open` 补 Rick 枪位于外部存档源维度时拒绝开火；`ModNetworking.fire` 补同一检查并显示 `rick_gun_external_disabled`（zh/en 补该语言键）；`setTarget` 的非黄枪拒绝外部目标校验 1.20.1 已有。
- 随机坐标尾部兜底 y 改 `randomInclusive`（对齐 1.21.1 的 long 采样上限语义）。
- `Endpoint` record 补 `entityId()`（1.21.1 源码对齐，无调用者）。
- 验证：`gradlew.bat build` 通过（主模组 + BTC）；jar 已装入 1.20.1-Forge_47.4.12 mods（旧版备份 `_old_before_fix/`）；git 提交 `2155245`。

## 被替代方案

- **实验性扩展设计**（`docs/experimental_features/`，2026-08-17 设计）已由实际移植的 BTC 子工程取代：边界突破、距离限制放宽、跨存档挂载均已实装为 BTC Mixin。
- **传送液 Potion/酿造方案**：改为普通物品合成 + 双持装填（副手持枪、主手持液右键）。
- **1.21.1 运行目录**（`测试客户端/`、`测试服务端/`、`成品/`）已弃用并加入 `.gitignore`。
