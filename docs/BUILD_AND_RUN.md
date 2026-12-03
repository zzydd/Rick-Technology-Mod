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

1. 导入版本根目录。BTC 已在该版 `settings.gradle` 注册，无需把它单独导入。遇到 `prepareKotlinBuildScriptModel` 缺失，先核对导入路径。
2. 每版使用本树 Wrapper、匹配的 Gradle JVM 和配置目录。IDEA 的 Gradle 同步不一定调用 Windows 批处理，Forge 需要单独确认 Gradle 用户目录与本地 JDK 17。
3. 同一个窗口浏览时，清楚标注版本和运行目标，如 `1.20.1 Forge · BTC 客户端`。两个 Gradle 根项目同名。在共享窗口中若不能分别指定缓存，请从各自工作树使用 Wrapper 或独立导入。Git 工作树不会为 IDEA 自动设置 JVM 或缓存。

## 到哪里找 JAR

主模组在 `build/libs/`，BTC 在 `RickTechnology-BeyondTheCurve/build/libs/`。本次迁移时两个版本的普通 JAR 同名。归档时在文件名或目录中明确版本与加载器，不能靠 `rick_technology_btc-0.0.1.jar` 判断它适用哪一版游戏。

- **NeoForge** 使用 `META-INF/neoforge.mods.toml`。BTC 的版本是字面值，更新 `btc_mod_version` 时同时核对元数据。
- **Forge** 使用 `META-INF/mods.toml`。打包需确认两边的 `reobfJar` 均执行，分发前核对各自 `build/reobfJar/output.jar` 和 BTC refmap。仅重建附属可能使主模块的 `build/libs` 回到未重混淆的开发包。结合[排错记录](TROUBLESHOOTING.md)核实。

常规构建不执行发布、签名或安装到游戏实例。实际验收按版本记录运行环境、提交、配置、复现步骤和结果。极远坐标与跨存档测试只使用可丢弃或自行备份的存档，挂载会直接写回源世界。
