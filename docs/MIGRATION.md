# 2026-12-04 · 从两个独立仓库迁移到工作树

## 提交去向

| 原始状态 | 提交 | 当前归属 | 固定的历史位置 |
|---|---|---|---|
| 1.21.1 原 `main` | `47f63fd` | NeoForge 维护线中的前一提交 | `archive/20261204/1.21.1-main` |
| 1.21.1 原 `feat/far-lands-noise-offset` | `a9c9168` | `mc/1.21.1-neoforge` 迁移起点 | `archive/20261204/1.21.1-far-lands` |
| 1.20.1 原 `main` | `3f3a456` | `mc/1.20.1-forge` 迁移起点 | `archive/20261204/1.20.1-main` |

原 NeoForge 线从 `811b2fd` 起共 7 个提交。原 Forge 线从 `2063eaa` 起共 9 个提交。Forge 以原始源码快照启动移植，两个仓库没有共同 Git 祖先。NeoForge 的新功能直接接在原 main 后，保留最新提交便同时包含旧主线。2026-12-04 的工作树迁移保留了原始 Git 记录。

总目录继续使用原 NeoForge 仓库的对象库，以本地 Git bundle 导入 Forge 历史。`main` 新建独立的文档历史。两套代码在相应目录中单独检出，未把一边的代码覆盖到另一边。历史标签用于追溯，当前开发使用维护分支。

## 文件去向

- 原 `RickPortalTechnology` 的工程文件移入 `1.21.1-NeoForge/`。原同级 `RickPortalTechnology-1.20.1` 的内容移入 `1.20.1-Forge/`。BTC 留在各自的版本根目录下。
- 各版本的测试任务、成品、运行世界、工具和未提交工作保留各自归属。首次迁移时已分别保全两棵工作目录和原 Git 元数据。忽略的本地文件不会随正常克隆传递。
- 共同文档、审查口径和概念图集中到 [公共资料](archive/README.md)。存在实质差异的版本资料继续分别保存。各版本的架构、BTC 和详细历史按原章节顺序拆分，旧入口提供索引。原始项目记忆中的本机协作约定不再指导其他开发者。
- 工作树的批处理、开发启动参数和本地路径按新位置迁移。1.20.1 的 Windows Wrapper 从自身位置定位 JDK 17。更新本机 IDEA 启动文件及 1.21.1 Python 虚拟环境入口。详细验证见两棵树的 `docs/history/2026-12-04-worktree.md`。
- 两条维护线在 Git 中保留 Unix Wrapper 可执行位，并分别固定 `gradlew` 的 LF 与 `gradlew.bat` 的 CRLF。Windows 本地验证结果见版本记录，其他平台仍需实际构建。

## 查阅旧版，不打断当前开发

```powershell
git log --graph --decorate --oneline --branches --tags
git show archive/20261204/1.21.1-main:AGENTS.md
git show archive/20261204/1.21.1-far-lands:docs/DEVELOPMENT_HISTORY.md
git show archive/20261204/1.20.1-main:docs/ARCHITECTURE.md
git diff --stat archive/20261204/1.21.1-main archive/20261204/1.21.1-far-lands
```

需要完整的历史源码时，从总目录执行 `git worktree add --detach .worktrees/inspect-1201 archive/20261204/1.20.1-main`。它只检出当时的已跟踪文件。旧盘符、旧目录和已替代规则应按当时环境解读。若需要从该状态开发，先为任务创建分支。

## 2026-12-05 · 统一提交署名

三条开发分支按[项目 Git 规则](../CONTRIBUTING.md#ai-提交署名)统一了作者和提交者。原有提交的文件树、正文和时间保留，父提交按原顺序对应到新哈希。开发文档使用新哈希，表中的归档标签继续指向迁移前的原始记录。
