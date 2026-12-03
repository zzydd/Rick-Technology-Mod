# 共用排错记录

先记录 Minecraft 版本、加载器、当前分支和具体任务名，再判断是哪一棵树出了问题。版本专属案例在各树的 `docs/TROUBLESHOOTING.md`。

## IDEA 提示找不到 prepareKotlinBuildScriptModel

**现场**　2026-12-04，IDEA 2026.1.1 单独导入 BTC 子目录。IDEA 日志显示失败发生在项目解析，Gradle 守护进程的当前目录落在 BTC。16 秒后提示该子项目找不到任务。

**原因与处理**　两个版本都由根 `settings.gradle` 引入 BTC。IDEA 在错误的项目层级请求同步任务，尚未进入 Java 编译。打开含 `settings.gradle` 的版本根目录，用根项目同步，在 Gradle 面板中选择 `:RickTechnology-BeyondTheCurve:build`。总目录现在只承载公共文档，也不作为 Gradle 构建根。

**证据**　迁移前 1.21.1 的实际 IDEA 同步和附属构建通过。迁移后两版的 `:prepareKotlinBuildScriptModel`、构建和运行文件准备任务都通过。旧日志中的 Gradle 10 弃用提示来自根构建脚本的 Groovy 属性写法，与缺少任务分开处理。没有为子项目添加空任务。

## 版本目录里有改动，总目录却显示干净

**原因**　各树独立维护 HEAD、索引和工作文件。总目录主动忽略两棵嵌套工作树。普通克隆也不会自动把三个分支都检出。

**处理**　运行 `git worktree list`，随后用 `git -C 1.21.1-NeoForge status -sb` 与 `git -C 1.20.1-Forge status -sb`。在真正修改的目录里提交。若 Git 报某分支已被占用，先检查哪一棵树正在使用它，需要并行写入时另建任务分支。不要对版本目录执行强制添加。

## 同一窗口只看到 NeoForge 主模组与 BTC

**现场**　2026-12-04，总目录已经关联两版，但右侧只有一组 `mod development` 任务。IDEA 的 Forge 导入在 Wrapper 下载阶段报 `Connect timed out`。共享目录只有尚未下完的 8.8 分发包，Forge 工作树的专用目录已有完整副本。两个工程还都选中了 Java 21，且当时根项目同名。

**解决**　给两版 Gradle 根项目分别附上版本与加载器。Forge 导入选用本树已解压的 Gradle 8.8 和 JDK 17，NeoForge 使用 9.2.1 和 JDK 21。模型同步共用 IDEA 的缓存，启动通过[八个带版本号的运行配置](BUILD_AND_RUN.md#如何使用-idea)指定各版缓存。

**验证范围**　从 Gradle Tooling API 加载两个 IDEA 模型，核对各自的主模组和 BTC 任务。逐项解析配置并执行对应的启动准备，核对 Java 和实际 Gradle 用户目录。两版主模组与 BTC 构建均通过。窗口重开后的显示和游戏内行为需分别确认。

## 移动目录后还能编译，启动却找不到类

**现场**　旧的 IDEA 配置、NeoForge 参数文件、Forge classpath 和 Python 启动器均可能保存绝对路径。一次成功的 `build` 不保证这些文件全部重写。

**处理**　先核对运行目标与版本，在对应工程重新生成启动参数。NeoForge 使用 `prepareClientRun`、`prepareServerRun` 等。Forge 在本机迁移中还需运行 `:genIntellijRuns :RickTechnology-BeyondTheCurve:genIntellijRuns` 才重写 IDEA 的 classpath，情况见 Forge 版本记录。检查实际文件内的路径，避免把一个版本的配置原样套到另一个版本。

## 同名成品装错游戏

普通构建可能在不同工作树产出同名 JAR。把“游戏版本、加载器、模组、模组版本、提交”一起记在交付记录中。根据包内 `META-INF/mods.toml` 或 `META-INF/neoforge.mods.toml` 确认平台，再核对 BTC 与主模组的依赖。Forge 还需核对重混淆和 refmap。已生成的历史成品不会被普通开发构建自动更新。

## Git 在 Windows 提示 both revision and filename

2026-12-04 首次离线交接演练中，原拟分支名 `1.21.1-neoforge` 与工作树目录 `1.21.1-NeoForge` 仅大小写不同。Windows 文件系统把二者识别成同一路径，在总目录执行 `git log` 或 `git bundle create` 时报歧义。版本分支因此统一加 `mc/` 前缀，目录名保持简短。

脚本打包时传 `refs/heads/mc/1.21.1-neoforge` 这样的完整引用。比较版本时写成 `git diff mc/1.20.1-forge mc/1.21.1-neoforge -- settings.gradle`，用 `--` 隔开修订与文件路径。

## 新案例的记录方式

保留触发环境和复现操作、实际症状、第一条有意义的日志、根因证据、处理方法、验证覆盖与剩余问题。失败尝试如果改变了判断也应记录。只影响某一版时在该树记录，共用入口只保留指引。
