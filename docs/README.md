# 文档地图

总目录记录所有版本共同遵守的规则和跨版本事实。进入维护线后，再看该树的 `docs/README.md`。每份文档按其所指的版本和日期使用，历史中的“当前”指原记录的编写时点。

| 现在要做什么 | 从哪里开始 |
|---|---|
| 确认分支、提交归属、合并目标、发布标签 | [全项目 Git 规则](../CONTRIBUTING.md) |
| 新设备上检出两版，或给另一位开发者、AI 准备目录 | [工作树与离线交接](WORKTREES.md) |
| 启动主模组或携带 BTC 的客户端，查找正式构建产物 | [构建与运行](BUILD_AND_RUN.md) |
| 查共同的行为、术语和职责 | [共同设计](SHARED_DESIGN.md) |
| 查两个版本的实现差异、移植到哪一步 | [版本对照与移植](PORTING.md) |
| 定位导入、构建、运行或多人协作问题 | [共用排错记录](TROUBLESHOOTING.md) |
| 找旧仓库、分支和历史提交 | [2026-12-04 迁移档案](MIGRATION.md) |
| 查早期审查规范、视觉基线和最早的验收依据 | [共用历史资料](archive/README.md) |

## 版本内入口

| 内容 | 版本根目录中的位置 |
|---|---|
| 工程环境、启动命令与本版约束 | `README.md`、`AGENTS.md` |
| 实现状态、验证时间与待验事项 | `docs/PROJECT_STATUS.md` |
| 主模组架构和历史设计分册 | `docs/ARCHITECTURE.md`、`docs/architecture/` |
| 附属能力、注入与挂载 | `RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md`、同目录 `details/` |
| 配方、配置、进度、验收、审查 | `docs/README.md` 中的专题入口 |
| 踩坑、证据、被否决的方案、原始时间线 | `docs/TROUBLESHOOTING.md`、`docs/DEVELOPMENT_HISTORY.md` 和 `docs/history/` |

即使只展开总目录，也可以直接查询已有分支。

```powershell
git show mc/1.21.1-neoforge:docs/PROJECT_STATUS.md
git show mc/1.20.1-forge:docs/TROUBLESHOOTING.md
git show mc/1.21.1-neoforge:RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md
```

## 如何维护

- 对版本实现的说明写进该分支。共同约束和确实共用的资料写在 `main`。同一主题存在差异时保留两份版本记录，在对照表中标出差异。
- 现状记录行为、适用环境、证据和未验证范围。设计记录为什么这样做和约束放在哪里。排错按现象检索，时间线保留每次实践、修复、验证和否决过程。
- 已替代的方案标记来源和时间，保留正文、日期、提交、原始测试结果和有价值的失败尝试。拆分长文时在旧入口留下链接。历史文档中的个人授权、绝对路径和验收口径均按当时背景解释。
- 正式验收数据归对应版本。两份完整测试清单当前各有 22 组、321 项。清单元数据中的版本标签不能代替构建版本或通过记录。
