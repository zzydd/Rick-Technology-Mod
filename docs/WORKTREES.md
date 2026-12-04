# 工作树与多设备协作

开工前先看[全项目规则](../CONTRIBUTING.md)。下面的命令以 PowerShell 为例，除明确写出 `cd` 或 `git -C` 的地方，起点都是检出 `main` 的总目录。

## 在已有设备上找对目录

```powershell
git worktree list
git status -sb
git -C 1.21.1-NeoForge status -sb
git -C 1.20.1-Forge status -sb
```

`git worktree list` 包括常驻目录和临时任务。`git status` 只报告当前树。核实两棵树是否属于同一仓库，可以分别执行 `git rev-parse --path-format=absolute --git-common-dir`，结果应指向总目录的 `.git`。每个版本目录里的 `.git` 是 Git 管理的链接文件。

## 在另一台设备上搭建

使用项目授权的完整克隆或包含三条线的离线 Git 包。目录名可以变化。下面的 `$source` 代表实际仓库地址或本机包路径，远端接入前不需要配置网络服务。

```powershell
git clone --branch main $source RickPortalTechnology
cd RickPortalTechnology
git branch -a
git worktree add --track -b mc/1.21.1-neoforge 1.21.1-NeoForge origin/mc/1.21.1-neoforge
git worktree add --track -b mc/1.20.1-forge 1.20.1-Forge origin/mc/1.20.1-forge
git worktree list
```

首次克隆后通常只有 `main` 是本地分支。上面两条 `--track -b` 命令各执行一次，可只选择其中一个版本。若 `git branch` 已有本地分支且它尚未被检出，使用 `git worktree add 1.21.1-NeoForge mc/1.21.1-neoforge` 或 `git worktree add 1.20.1-Forge mc/1.20.1-forge`。如果目录已经列在工作树清单里，直接使用。单分支或浅克隆缺少目标引用时，需要先从获准的来源取得对应历史。

离线设备在总目录可用下列命令生成仅含项目分支和项目归档标签的包。示例将包写到仓库外。传递前核对接收人、历史内容和授权。工作文件、未跟踪脚本、JDK、世界和缓存需按需单独准备。

```powershell
git bundle create ../RickTechnology.bundle refs/heads/main refs/heads/mc/1.21.1-neoforge refs/heads/mc/1.20.1-forge refs/tags/archive/20261204/1.21.1-main refs/tags/archive/20261204/1.21.1-far-lands refs/tags/archive/20261204/1.20.1-main
git bundle verify ../RickTechnology.bundle
```

在接收设备把 `$source` 设为包文件的绝对路径后使用克隆步骤。由包克隆的 `origin` 指向本地包，无法用它发布更新。构建环境按[构建指南](BUILD_AND_RUN.md)配置，尤其是 Forge 工作树的本地 JDK。

## 同版本并行开发

两名开发者或两个 AI 要同时修改 1.21.1 时，可从同一条基线开两个任务。不同工作树各自有文件、索引和当前分支。分支名、标签、对象、远端及 stash 在同一仓库内共享。

```powershell
git worktree add -b feat/1.21.1-neoforge/hud .worktrees/hud mc/1.21.1-neoforge
git worktree add -b fix/1.21.1-neoforge/history .worktrees/history mc/1.21.1-neoforge
git -C .worktrees/hud status -sb
git -C .worktrees/hud log -1 --oneline
```

每个任务独占自己的目录。使用新工作树时重新指定运行目录和工具链，避免共用某个正在打开的存档。公共文档的并行任务从 `main` 派生。只读对照可直接用 `git show <分支>:<路径>`，无需新工作树。

## 提交和合入

下面以 HUD 任务为例。示例中的路径代表实际改动文件，先完成针对该任务的编译或运行验证。

```powershell
git -C .worktrees/hud diff
git -C .worktrees/hud add -p
git -C .worktrees/hud diff --cached
git -C .worktrees/hud commit
git -C 1.21.1-NeoForge status -sb
git -C 1.21.1-NeoForge log --oneline HEAD..feat/1.21.1-neoforge/hud
```

`add -p` 不会加入新建的未跟踪文件。新文件用明确路径单独 `add`。确认集成目录检出正确分支、没有会受影响的其他修改且预期为快进时，执行以下命令。

```powershell
git -C 1.21.1-NeoForge merge --ff-only feat/1.21.1-neoforge/hud
git -C .worktrees/hud status -sb
git -C .worktrees/hud status --ignored --short
```

快进失败表示需要先协调分叉。远程协作可直接把任务提交交给目标分支的 PR。确认合入、没有未交接修改且无需保留忽略文件后，用 `git worktree remove .worktrees/hud` 收尾。删除工作树和移除分支是两个动作。

## 接入远端和恢复位置

- 第一次接入远端时由维护者把 `main` 设为默认分支，同时发布两条版本分支。逐条指定目标引用与跟踪关系，先确认远端是否已有同名历史。归档标签按需传递。项目历史之间保持独立。
- 在新设备分别更新三条线。可按授权获取远端引用后，在每一棵干净的树中检查 `git status -sb` 和 `git log --oneline HEAD..@{upstream}`。PowerShell 中将最后一个参数写成 `'HEAD..@{upstream}'`。按目标线快进，避免把文档更新拉入游戏分支。
- 移动单一工作树使用 `git worktree move`。整体移动过总目录后，先在新的总目录运行 `git worktree repair <版本目录> …`，再检查清单和每棵树的状态。若路径失效，先确认磁盘和存档可用，勿先清理注册信息。
- 恢复旧状态优先从[迁移归档](MIGRATION.md)指定的标签开独立的只读对照工作树。已有修改保留在原目录。

## 记录 AI 模型

需要追溯具体模型时，在任务交接或对应的验证记录中写明工具、已知模型和它参与的工作。模型名称以实际可核实的信息为准。

参考 [Git Worktree](https://git-scm.com/docs/git-worktree) 和 [Git Bundle](https://git-scm.com/docs/git-bundle)。
