# Rick Technology 工作区入口

本文件随 `main` 分发，供开发者和自动化工具定位工程。项目 Git 规则以 [CONTRIBUTING.md](CONTRIBUTING.md) 为准，适用于所有身份、设备、本地与远程。个人工具偏好由各自的本机文件提供。

## 开始任务

1. 在当前目录执行 `git rev-parse --show-toplevel`、`git branch --show-current`、`git status -sb` 和 `git worktree list`。跨工作树时用 `git -C <目录>` 分别检查，根目录的状态不会列出其他树里的修改。
2. 读本文件、[项目贡献规则](CONTRIBUTING.md)和[文档索引](docs/README.md)。如总目录存在未跟踪的 `AGENTS.local.md`，只在该副本中读取。该文件不随仓库分发，也不得改变团队 Git 规则。
3. 先确定本次目标的版本和模组。进入目标工作树，读当地 `AGENTS.md`、`docs/README.md` 和涉及的权威设计。只检出了版本分支时，可通过 `git show main:CONTRIBUTING.md` 读取公共约定。只有远端跟踪分支时用 `git show origin/main:CONTRIBUTING.md`，命令只读本地已有对象。
4. 共用规则和共用资料在 `main` 改。Minecraft 代码、版本设计、运行结果和本版修复归对应维护线。跨线工作分别提交，给出来源提交和实际覆盖范围。

## 工程定位

| 位置 | 作用 |
|---|---|
| 总目录 `main` | 公共文档、贡献规则、迁移记录。这里没有 Gradle 工程 |
| `1.21.1-NeoForge/` | `mc/1.21.1-neoforge`。Java 21，使用此目录的 Wrapper |
| `1.20.1-Forge/` | `mc/1.20.1-forge`。Java 17，Windows 使用本树的 `.tools/jdk-17` 和 `.gradle-home` |
| 各树的 `src/` | 主模组。能够独立运行 |
| 各树的 `RickTechnology-BeyondTheCurve/` | BTC 子项目。运行时加载同一棵树的主模组 |

两条维护线独立演进。改动一次只作用于选定目标，除非任务明确要求移植。不同任务并行时用不同分支和工作目录，工作树命名、提交和收尾见[协作流程](docs/WORKTREES.md)。不要在总目录切换到源码分支，不要强制把子工作树加入父级索引。

## 交付

在目标树用 [Wrapper 任务表](docs/BUILD_AND_RUN.md)执行对应验证。提交前审阅暂存差异，保留现场的其他工作。交接时写明版本、分支、提交、影响的模块、实际执行的命令和结果。游戏内、专服、联机和持久化结论分别给出证据。
