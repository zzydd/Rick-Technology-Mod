# 自动化代码测试（1.20.1）

> **历史设施，当前断开**　2026-08-24 的独立测试代码和使用记录保留在本目录。原 Gradle 接入配置已回滚。常规构建的 NO-SOURCE 不能计为下面所列的测试通过。背景见[当时记录](../docs/history/02-config.md)。

代码级分支测试的自动化基础设施。与「测试任务/」目录的**人工功能测试**互补：
人工测试覆盖用户可观察行为，本目录的自动化测试执行并**证明**服务端代码分支。
**模组源代码（src/main/java）只读不动**——测试全部是新增文件，仅 build.gradle 追加了测试接入配置。

## 结构

```
自动化代码测试/
├── README.md                    ← 本文档
├── 一键测试.bat                 ← 一键运行全部自动化测试（UTF-8 + chcp 65001 + CRLF）
├── 测试报告说明.html            ← 中文报告说明页（脚本跑完自动打开）
├── 报告/                        ← 脚本每次跑完自动汇总的报告副本
├── unit/                        ← 层 1：纯逻辑单元测试（JUnit 5，无需启动游戏）
└── gametest/                    ← 层 2：GameTest 集成测试（真实 Minecraft 环境）
    └── src/main/resources/gameteststructures/  ← 测试结构 snbt（自动复制到 run/）
```

## 一键运行

**双击 `自动化代码测试\一键测试.bat`**，全自动完成：
1. 单元测试 + JaCoCo 覆盖率报告
2. 复制 GameTest 结构
3. GameTestServer 集成测试（16 个场景，约 1 分钟）
4. 中文汇总 + 报告副本汇总到 `自动化代码测试/报告/` + 自动打开中文说明页

## 当前测试清单

### 层 1 单元测试（9 类，纯逻辑，无游戏运行时）
- `EnergyFormatTest`：FE 格式化全档位（K/M/G、负数、边界）
- `PortalStyleTest`：枪型→门色映射、颜色值
- `EmitterCalculationModeTest`：能耗模式枚举
- `PortalHistoryEntryTest` / `PortalWaypointTest`：record 字段与相等性
- `WaypointSortModeTest`：排序枚举 + byId clamp
- `PortalClosingDamageModeTest`：OFF/MAX/NORMAL 的 null 边界（实体分支由 GameTest 覆盖）
- `SubAetherInterferenceTest`：干扰强度 blocks 逻辑（亚以太/超以太/普通枪/金枪绕过）
- `PayloadCodecTest`：8 个核心网络报文的 encode→decode 往返

### 层 2 GameTest 集成测试（16 个场景，独立 batch 串行）
| 场景 | 验证内容 |
|---|---|
| emitterEnergyCostFormula | 默认 EXPONENT 能耗公式数值（32@16/128@32/512@64/4096@128） |
| openPortalBlueDeductsResources | 蓝枪开门：成对注册 + 扣 1000 FE + 1 次液 |
| openPortalGreenDeductsResources | 绿枪开门：扣 500 FE + 1 次液 |
| openPortalGoldDeductsResources | 金枪开门：扣 1500 FE + 1 次液 |
| fireWithLowEnergyRejected | 能量不足拒绝，不扣费不开门 |
| fireWithEmptyFluidRejected | 传送液为空拒绝 |
| fireWithoutTargetRejected | 无目标拒绝（target_missing） |
| newPairReplacesOld | 新门替换旧门（最终只剩新对 2 个门） |
| historyRecordedOnOpen | 成功开门记录传送历史 |
| generatorGeneratesEnergy | 发电机烧晶体发电 |
| waypointCrud | 坐标点增删查往返 |
| registryPresence | 三枪/机器/门实体注册存在 |
| prototypeOverloadClearsResources | 蓝枪超距过载：清空资源、无门 |
| severanceKillsOnClose | 关门夹断：门面生物被 portal_severance 杀死 |
| portalTravelTeleportsEntity | 稳定门对把实体传送到另一端点 |
| subAetherInterferenceBlocksFire | 激活的亚以太发射器阻挡普通枪开门 |

## 关键技术点（踩坑记录，勿重复调查）

1. **Forge 1.20.1 不自动扫 @GameTest**：测试类需标 `@GameTestHolder("rick_technology")`。
2. **GameTestServer 需 `forge.gametest.enabled=true`**（run 配置已加；属性名是单数 enableGameTest，GameTestMain 自动设置）。
3. **测试结构**：Forge 把 template 前缀化为 `类名.模板名`，结构从工作目录
   `run/gameteststructures/<前缀>.snbt` 加载——Gradle 已在 runGameTestServer 前自动复制。
4. **测试玩家**：GameTestServer 无连接玩家，需自建 `ServerPlayer` 子类（`TestPlayer`）：
   `displayClientMessage`/`getAdvancements`/`getCooldowns`/`hurt` 全部覆写为无网络版本，
   否则 connection null NPE（真实链路是 ServerItemCooldowns.onCooldownStarted 发包）。
5. **玩家位置用世界出生点**（`getSharedSpawnPos`）：GameTest 结构区块生成时序不稳，
   出生点区块必然 FULL 稳定；所有开门测试都在出生点操作，测试间用 closeAllPortals 清理。
6. **区块生成必须阻塞到 FULL**：`getChunkSource().getChunkFuture(x,z,ChunkStatus.FULL,true).get(15s)`
   —— 普通 getChunk(status) 会返回未完成区块导致开门失败（open 走异步准备 60 秒超时）。
7. **测试隔离**：同 batch 并行、PortalPairService 全局——每个测试独立 batch 串行；
   干扰测试结束后必须移除发射器方块（否则残留干扰后续测试）。
8. **动态等待**：开门类测试用 `succeedWhen`（等条件满足即通过）替代固定 runAfterDelay，
   避免固定等待不足/超时；多阶段测试（sever/travel）保留固定等待 + 加大 timeoutTicks。
9. **Mockito 不可用**：Minecraft 实体类在纯 JVM 中无法 mock（静态初始化需要游戏运行时），
   实体相关分支由 GameTest 覆盖。
10. **jar 排除**：`jar` 任务 exclude `gametest/**` 与 `gameteststructures/**`，发布产物不含测试。

## 覆盖边界（诚实说明）

| 内容 | 自动化覆盖 |
|---|---|
| 纯逻辑类 | ✔ 100% 分支 |
| 服务端核心（开门/门/传送/发射器/发电机/历史/坐标点/干扰/过载/夹断） | ✔ 已覆盖 16 个场景 |
| 网络报文编解码 | ✔ 8 个核心报文往返 |
| 客户端 GUI/渲染/输入 | ✘ 不可自动化，靠人工测试 + 代码审查 |
| BTC 扩展（跨存档/紧急返回/极端坐标） | ✘ 未接入（BTC 子工程独立，待后续） |
| 竞态/超时/异常注入 | 少量可测，多数不可稳定复现 |

## 扩充指南

- 新增纯逻辑单测：放 `unit/src/java/...`，JUnit 5 断言即可（避免 mock Minecraft 实体类）。
- 新增 GameTest：在 `gametest/src/main/java/.../gametest/` 加 `@GameTest(template="empty", batch="<唯一>", setupTicks=100, timeoutTicks=600)`
  方法，复用 `makePlayer`（出生点 TestPlayer）/`fireGun`/`closeAllPortals`/`forceFullChunk`。
  单阶段断言用 `succeedWhen`；有状态副作用（方块/门/实体）必须在测试内清理。
- 覆盖率缺口：跑 `一键测试.bat` 看 JaCoCo HTML 报告（红色 = 未覆盖分支），
  对照「测试任务/Rick Technology 完整测试v1」人工清单补测。
