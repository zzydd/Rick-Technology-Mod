# 2026-08-22 至 24 · 审查、配置和独立测试

> 历史原文 · 3f3a456 · DEVELOPMENT_HISTORY.md。日期、路径、规则和验证范围按记录当时理解。[历史索引](../DEVELOPMENT_HISTORY.md)标明现行结论。

---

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
