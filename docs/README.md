# Rick Technology 文档索引

> 状态：`[当前权威]`  
> 2026-12-04 按 1.21.1 NeoForge 工作树整理

本版开发从 [AGENTS.md](../AGENTS.md) 和 [README.md](../README.md) 开始。公共规则在总目录，单独检出时可读 `git show main:CONTRIBUTING.md`。旧文档的“当前”按记录日期理解，现行说明见本版架构与实现状态。

开始重要工作前按任务完整阅读相关文档。有实质冲突时列明来源、证据和行为影响，由相应维护者确认。

## 当前文档

| 文档 | 状态 | 权威范围 |
|---|---|---|
| [TROUBLESHOOTING.md](TROUBLESHOOTING.md) | 当前排错 | 动画与区块等待、极远地形、区段追踪、菜单同步和 IDEA 导入 |
| [history/2026-12-04-worktree.md](history/2026-12-04-worktree.md) | 迁移验证 | 原分支、构建任务、JAR 和未验证范围 |
| [`PROJECT_STATUS.md`](PROJECT_STATUS.md) | `[当前权威]` | 当前版本、实现能力、默认行为、验证状态和风险 |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | `[当前权威]` | 主模组架构、状态机、服务端权威、持久化和渲染边界 |
| [`RECIPES_AND_ENERGY.md`](RECIPES_AND_ENERGY.md) | `[当前权威]` | 命名、矿物加工、配方、传送液与能源设计 |
| [`ADVANCEMENTS.md`](ADVANCEMENTS.md) | `[当前权威]` | 进度 ID、父子关系、图标和服务端触发 |
| [`CONFIG_TEST_CHECKLIST.md`](CONFIG_TEST_CHECKLIST.md) | `[当前专项验收]` | 服务器配置测试 |
| [`FINAL_ACCEPTANCE_TEST_CHECKLIST.md`](FINAL_ACCEPTANCE_TEST_CHECKLIST.md) | `[参考清单]` | 发布前覆盖范围；正式结果仍写入统一测试面板 |
| [`CODE_REVIEW_STANDARDS.md`](CODE_REVIEW_STANDARDS.md) | `[历史审查规范]` | 2026-08-22 双版本只读审查口径，不是当前开发授权 |
| [`code-review/2026-08-22_review_1211.md`](code-review/2026-08-22_review_1211.md) | `[历史审查报告]` | 当时审查证据和结论 |
| [`DEVELOPMENT_HISTORY.md`](DEVELOPMENT_HISTORY.md) | `[历史记录]` | 关键演进、被替代方案和保留理由 |

BTC 扩展：

| 文档 | 状态 | 权威范围 |
|---|---|---|
| [`../RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md`](../RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md) | `[当前权威]` | Mixin、越界、边境之地、紧急返回、外部存档 |
| [`../RickTechnology-BeyondTheCurve/docs/PHASE_1_QA.md`](../RickTechnology-BeyondTheCurve/docs/PHASE_1_QA.md) | `[历史专项验收]` | 越界交互首轮测试 |
| [`../RickTechnology-BeyondTheCurve/docs/PHASE_2_QA.md`](../RickTechnology-BeyondTheCurve/docs/PHASE_2_QA.md) | `[需按当前规则回归]` | 极端坐标、边境之地、紧急返回 |
| [`../RickTechnology-BeyondTheCurve/docs/PHASE_3_EXTERNAL_SAVE_QA.md`](../RickTechnology-BeyondTheCurve/docs/PHASE_3_EXTERNAL_SAVE_QA.md) | `[需按当前规则回归]` | 外部存档和外部背包 |

## 历史 Phase 文档

早期视觉与功能验收中的“尚未实现”、旧按键、旧版本号、临时声音和 Potion 方案仅代表当时。两版相同的正文、9 张概念图与审查规范汇入 `main:docs/archive/README.md`。本树保留原路径索引和不同的记录。

- [Prototype](PHASE_1_VISUAL_QA.md)、[Rick](PHASE_1_RICK_VISUAL_QA.md)、[Evil Morty](PHASE_1_EVIL_MORTY_VISUAL_QA.md)、[材料](PHASE_1_MATERIALS_VISUAL_QA.md)、[概念图入口](concepts/README.md)
- [合成旧方案](PHASE_1_CRAFTING_BREWING_QA.md)、[UI 与能源](PHASE_2_UI_ENERGY_QA.md)、[实体与动画](PHASE_2_PORTAL_ENTITY_QA.md)、[旧总清单](测试清单.md)
- [迁移前产品和验收快照](history/PRE_MIGRATION.md)、[专项结果原文](../测试任务/Rick%20Technology%20稳定性与历史分页专项回归v1/result/result.md)

`测试清单.md` 是早期重复副本，已由 `FINAL_ACCEPTANCE_TEST_CHECKLIST.md` 和统一测试面板取代，不再记录新结果。

## 正式验收位置

```text
测试任务/Rick Technology 完整测试v1/
```

通过该目录的统一测试面板记录环境、步骤、结果、日志时间和证据。Markdown 清单只用于阅读与专项测试。

## 维护规则

- 当前行为变化：更新 `PROJECT_STATUS.md` 和对应权威设计。
- 架构、协议、状态所有权或失败收束变化：更新主/BTC `ARCHITECTURE.md`。
- 配方与能源变化：更新 `RECIPES_AND_ENERGY.md`。
- 进度变化：更新 `ADVANCEMENTS.md`。
- 关键里程碑、否决方案或反复踩坑：摘要写入 `DEVELOPMENT_HISTORY.md`，不继续堆入 `AGENTS.md`。
- 临时命令、一次性观察和无长期价值的格式调整不进入长期文档。

