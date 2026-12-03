# 构建、启动与产物

先进入目标工作树。总目录只管理文档和 Git 结构。版本根目录同时包含 `settings.gradle`、Wrapper、主模组 `src/` 和子项目 `RickTechnology-BeyondTheCurve/`。

## 环境

| 项目 | 1.21.1 NeoForge | 1.20.1 Forge |
|---|---|---|
| 从总目录进入 | `cd .\1.21.1-NeoForge` | `cd .\1.20.1-Forge` |
| 工具链 | JDK 21，Gradle 9.2.1，ModDevGradle 2.0.143 | JDK 17，Gradle 8.8，ForgeGradle [6.0,6.2) |
| 开发依赖 | NeoForge 21.1.244 | Forge 47.4.22 |
| Windows | 将本进程 `JAVA_HOME` 指向本机 JDK 21 | 将 JDK 17 放在本树 `.tools\jdk-17`，应存在 `bin\java.exe` |
| 缓存 | 使用该设备为 NeoForge 配置的 Gradle 用户目录 | 默认使用本树 `.gradle-home`。已设置 `GRADLE_USER_HOME` 时，先确认它指向正确位置 |

Windows 在所选版本根目录运行 `.\gradlew.bat --version` 查看实际 Java 和 Gradle。Forge 批处理根据自身路径选择 JDK，不依赖固定盘符。新工作树不带忽略的 JDK 和缓存。非 Windows 使用本树 `sh ./gradlew`，按版本选择 `JAVA_HOME`，Forge 同时在本进程指定独立的 `GRADLE_USER_HOME`。首次解析依赖可能需要访问构建仓库。

## 常用任务

以下参数放在 `.\gradlew.bat` 后面。任务前的冒号有含义。`:build` 仅指定根项目，`build` 从版本根目录选择同名任务。为避免多个同名游戏进程，运行客户端和服务端时写完整路径。

| 需求 | Gradle 参数 |
|---|---|
| 同时构建本版主模组与 BTC | `build :RickTechnology-BeyondTheCurve:build` |
| 仅指定主模组的构建任务 | `:build` |
| 只指定 BTC 的构建任务，自动处理所需主模组依赖 | `:RickTechnology-BeyondTheCurve:build` |
| 编译两边 Java | `:compileJava :RickTechnology-BeyondTheCurve:compileJava` |
| 主模组客户端 / 专服 | `:runClient` / `:runServer` |
| 加载主模组和 BTC 的客户端 / 专服 | `:RickTechnology-BeyondTheCurve:runClient` / `:RickTechnology-BeyondTheCurve:runServer` |
| 主模组数据生成 | `:runData`。运行后检查生成资源的差异 |
| 查看当前工程实际提供的任务 | `tasks --all` |

两套开发运行配置都从当前版本的源码输出加载主模组。BTC 编译依赖 `compileOnly project(':')`，避免运行中重建主 JAR 后出现延迟加载错误。只在选定的版本根目录调用 Wrapper。

| 环境 | 主模组运行目录 | BTC 运行目录 |
|---|---|---|
| NeoForge | `run/` | `RickTechnology-BeyondTheCurve/run/client/` 或 `RickTechnology-BeyondTheCurve/run/server/` |
| Forge | `run/` | `RickTechnology-BeyondTheCurve/run/`，客户端和服务端配置共用此目录 |

仅准备启动文件时，NeoForge 有 `:prepareClientRun` 和 `:prepareServerRun`，Forge 有 `:prepareRunClient` 和 `:prepareRunServer`。用 `:RickTechnology-BeyondTheCurve:` 前缀替换开头的 `:` 可指向 BTC。准备任务不启动游戏。实际运行出现问题时，从对应运行目录的 `logs/latest.log` 开始定位。

## 如何使用 IDEA

### 日常启动

打开检出 `main` 的总目录。右上角运行配置下拉框中，先看版本，再选模组组合和客户端或服务端。点击绿色三角启动。两个版本同时可用，无须切换 Git 分支。用 `主模组+BTC` 时，当前游戏进程同时加载两个模组。

| 选择前缀 | 该版本的四个选项 | Gradle 任务组 |
|---|---|---|
| `1.20.1 Forge` | 主模组 · 客户端、主模组 · 服务端、主模组+BTC · 客户端、主模组+BTC · 服务端 | `ForgeGradle runs` |
| `1.21.1 NeoForge` | 主模组 · 客户端、主模组 · 服务端、主模组+BTC · 客户端、主模组+BTC · 服务端 | `mod development` |

总目录 `.run/` 中的八份原生 Gradle 配置都绑定版本目录和完整任务路径。Forge 启动使用 `1.20.1-Forge/.gradle-home/`，NeoForge 启动使用用户目录的 `.gradle/`。这两个位置由各配置的 `--gradle-user-home` 指定。右侧面板直接双击原始任务、插件自动生成的 `Client` 和 `Server` 不继承这些参数。**想保留启动缓存隔离时，使用带版本号的八个入口。**

### 首次设置或更换设备

1. 按[工作树指南](WORKTREES.md)准备两个标准目录。总目录是 IDEA 工作区，构建由各树自己的 Gradle 根项目负责。在右侧 Gradle 面板用加号分别关联两版的根 `build.gradle`。仅关联一次，BTC 已由各自的 `settings.gradle` 注册。
2. 在 Gradle 设置里按工程选择 JVM。给 `RickTechnology-1.20.1-Forge` 指定工作树内的 JDK 17，给 `RickTechnology-1.21.1-NeoForge` 指定 JDK 21。IDEA 的导入不会执行 Windows Wrapper 的环境设置。可在 Forge 工作树的 `.gradle/config.properties` 将 `java.home` 设为本机 JDK 17 绝对路径（用正斜杠），并选择 `GRADLE_LOCAL_JAVA_HOME`。
3. 同一窗口的 Gradle 用户目录供两套模型同步共用。常规首选各自 Wrapper。若 Forge 导入时下载 Gradle 8.8 超时，可在版本目录先运行 `.\gradlew.bat --version`，将 IDEA 中该工程的分发方式指向本树 `.gradle-home/wrapper/dists/gradle-8.8-bin/<缓存目录>/gradle-8.8`。选择含 `bin` 与 `lib` 的目录。保持另一个工程使用 9.2.1。
4. 同步全部 Gradle 工程。右侧应出现两个带版本号的顶层项目，各含本版 `Tasks` 与 `RickTechnology-BeyondTheCurve`。需要查原始任务时，主模组选根节点的任务组，附属选 BTC 下的同名组。单独打开某一版本时，只能看到该版本的任务。

两版的 `rootProject.name` 用于区分工程。主模组和 BTC 的 Mod ID、包名和产物名保持独立定义。新设备会拿到 `.run/` 配置，具体 JDK、Gradle 安装路径、IDEA 关联和上次选中的运行项按本机设置。

## 到哪里找 JAR

主模组在 `build/libs/`，BTC 在 `RickTechnology-BeyondTheCurve/build/libs/`。本次迁移时两个版本的普通 JAR 同名。归档时在文件名或目录中明确版本与加载器，不能靠 `rick_technology_btc-0.0.1.jar` 判断它适用哪一版游戏。

- **NeoForge** 使用 `META-INF/neoforge.mods.toml`。BTC 的版本是字面值，更新 `btc_mod_version` 时同时核对元数据。
- **Forge** 使用 `META-INF/mods.toml`。打包需确认两边的 `reobfJar` 均执行，分发前核对各自 `build/reobfJar/output.jar` 和 BTC refmap。仅重建附属可能使主模块的 `build/libs` 回到未重混淆的开发包。结合[排错记录](TROUBLESHOOTING.md)核实。

常规构建不执行发布、签名或安装到游戏实例。实际验收按版本记录运行环境、提交、配置、复现步骤和结果。极远坐标与跨存档测试只使用可丢弃或自行备份的存档，挂载会直接写回源世界。
