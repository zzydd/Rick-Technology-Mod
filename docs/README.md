# Rick Technology 文档索引（Forge 1.20.1）

> 状态：`[当前权威]`
> 2026-12-04 按 1.20.1 Forge 工作树整理

本文档是 `docs/` 的统一入口。开始重要工作前先读本版 [AGENTS.md](../AGENTS.md)，再按任务完整阅读相关文档。有实质冲突时列明来源、证据和行为影响，由相应维护者确认。

## 版本说明

本工程为 **Forge 1.20.1** 维护线（Forge 47.4.22、ForgeGradle 6、Gradle 8.8、Java 17，Windows 在项目内使用 `.tools/jdk-17` 与 `.gradle-home/`）。共通功能按需从 1.21.1 移植，两个版本独立演进。详见[运行入口](../README.md)和 `main:docs/PORTING.md`。原设计里 NeoForge 专有接口按历史来源理解。

## 当前文档

| 文档 | 状态 | 权威范围 |
|---|---|---|
| [TROUBLESHOOTING.md](TROUBLESHOOTING.md) | 当前排错 | SRG、Mixin、补丁差异、工作树路径与正式包 |
| [history/2026-12-04-worktree.md](history/2026-12-04-worktree.md) | 迁移验证 | 版本起点、便携工具链、产物和未验证范围 |
| [`PROJECT_STATUS.md`](PROJECT_STATUS.md) | `[当前权威]` | 当前版本、实现能力、默认行为、验证状态和风险 |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | 当前入口 | Forge 运行路径与按章节保留的早期架构分册 |
| [`CONFIG_SYSTEM_DESIGN.md`](CONFIG_SYSTEM_DESIGN.md) | `[已实现]` | 配置系统权威设计（键名/默认值/语义） |
| [`RECIPES_AND_ENERGY.md`](RECIPES_AND_ENERGY.md) | `[部分过时]` | 配方与能源；配置系统后的数值以 CONFIG_SYSTEM_DESIGN 与 ServerConfig 为准 |
| [`ADVANCEMENTS.md`](ADVANCEMENTS.md) | `[已实现]` | 进度 ID、父子关系、图标和服务端触发 |
| [`CONFIG_TEST_CHECKLIST.md`](CONFIG_TEST_CHECKLIST.md) | 专项核对 | 开头为配置位置与当前键，原 12 项旧清单保留用于追溯 |
| [`FINAL_ACCEPTANCE_TEST_CHECKLIST.md`](FINAL_ACCEPTANCE_TEST_CHECKLIST.md) | `[历史 · 被替代]` | 1.21.1 开发期验收清单；正式结果写入统一测试面板 |
| [`测试清单.md`](测试清单.md) | `[历史 · 被替代]` | 早期重复副本，不再记录新结果 |
| [`CODE_REVIEW_STANDARDS.md`](CODE_REVIEW_STANDARDS.md) | `[历史审查规范]` | 2026-08-22 双版本只读审查口径，不是当前开发授权 |
| [`code-review/`](code-review/) | `[历史审查报告]` | 当时审查证据和结论 |
| [`DEVELOPMENT_HISTORY.md`](DEVELOPMENT_HISTORY.md) | `[历史记录]` | 关键演进、移植差异、被替代方案和保留理由 |
| [`experimental_features/`](experimental_features/) | `[历史 · 已被 BTC 取代]` | 早期三个实验功能设计（边界/距离/跨存档） |

BTC 扩展：

| 文档 | 状态 | 权威范围 |
|---|---|---|
| [`../RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md`](../RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md) | `[当前权威]` | Mixin、越界、边境之地、紧急返回、外部存档（头部含 1.20.1 移植说明） |
| [`../RickTechnology-BeyondTheCurve/docs/PHASE_1_QA.md`](../RickTechnology-BeyondTheCurve/docs/PHASE_1_QA.md) | `[历史专项验收]` | 越界交互首轮测试 |
| [`../RickTechnology-BeyondTheCurve/docs/PHASE_2_QA.md`](../RickTechnology-BeyondTheCurve/docs/PHASE_2_QA.md) | `[历史专项验收]` | 极端坐标、边境之地、紧急返回 |
| [`../RickTechnology-BeyondTheCurve/docs/PHASE_3_EXTERNAL_SAVE_QA.md`](../RickTechnology-BeyondTheCurve/docs/PHASE_3_EXTERNAL_SAVE_QA.md) | `[历史专项验收]` | 外部存档和外部背包 |

## 旧记录与资料

两版相同的审查规范、早期 QA 和概念图见 `main:docs/archive/README.md`。本版差异保留在 [Prototype](PHASE_1_VISUAL_QA.md)、[Rick](PHASE_1_RICK_VISUAL_QA.md)、[实体与动画](PHASE_2_PORTAL_ENTITY_QA.md)。另见[原项目记忆](history/PRE_MIGRATION.md)、[概念图入口](concepts/README.md)、[审查草稿](code-review/2026-08-22_review_1201_main_draft.md)、[审查定稿](code-review/2026-08-22_review_1201.md)和[自动化测试原始说明](../自动化代码测试/README.md)。自动化代码测试当前断开。

## 正式验收位置

```text
测试任务/Rick Technology 完整测试v1/
```

通过该目录的统一测试面板（22 组 321 项）记录环境、步骤、结果、日志时间和证据。Markdown 清单只用于阅读与专项测试。

## 维护规则

- 当前行为变化：更新 `PROJECT_STATUS.md` 和对应权威设计。
- 配置系统变化：更新 `CONFIG_SYSTEM_DESIGN.md` 与 `ServerConfig.java`。
- 架构、协议、状态所有权或失败收束变化：更新主/BTC `ARCHITECTURE.md`。
- 配方与能源变化：更新 `RECIPES_AND_ENERGY.md`。
- 进度变化：更新 `ADVANCEMENTS.md`。
- 关键里程碑、否决方案或反复踩坑：摘要写入 `DEVELOPMENT_HISTORY.md`，不继续堆入 `AGENTS.md`。
- 临时命令、一次性观察和无长期价值的格式调整不进入长期文档。
- 维护线分别记录本版实现，跨版本同步状态交给总目录的版本对照表。项目 Git 规则见 `main:CONTRIBUTING.md`。
