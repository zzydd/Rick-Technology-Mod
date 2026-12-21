# Rick Technology · 1.21.1 · NeoForge

非商用《Rick and Morty》同人科技 Mod。主模组包含三种独立传送枪、双向传送门、原创低多边形视觉、FE 能源和科技树。Beyond the Curve（BTC）提供黄色门越界、极远坐标和跨存档等实验功能。

本分支 `mc/1.21.1-neoforge` 是一个完整的 Gradle 工程。使用 NeoForge 21.1.244、ModDevGradle 2.0.143、Gradle 9.2.1、Java 21。当前测试版本为主模组 `1.0.1` 和 BTC `0.0.1`。两者独立更新，加载 BTC 时客户端和服务端都需要同版本主模组。

## 从这里运行

在本进程选择 JDK 21。 在本目录打开 IDEA，BTC 已由 `settings.gradle` 引入。用 PowerShell 按需选择一条命令。

```powershell
.\gradlew.bat --version
.\gradlew.bat build :RickTechnology-BeyondTheCurve:build
.\gradlew.bat :build
.\gradlew.bat :RickTechnology-BeyondTheCurve:build
.\gradlew.bat :runClient
.\gradlew.bat :RickTechnology-BeyondTheCurve:runClient
.\gradlew.bat :runServer
.\gradlew.bat :RickTechnology-BeyondTheCurve:runServer
.\gradlew.bat :runData
```

从上到下依次为环境、构建两个模组、只指定主模组、只指定附属、两种客户端、两种专服、主模组数据生成。带 BTC 前缀的游戏任务同时加载主模组。生成数据后审阅资源差异。主模组 JAR 位于 `build/libs/`，BTC JAR 位于 `RickTechnology-BeyondTheCurve/build/libs/`。

BTC 的客户端和专服使用子工程下的 `run/client` 和 `run/server`。安装前核对 `META-INF/neoforge.mods.toml`、游戏版本与依赖。

## 开发与文档

- [协作入口](AGENTS.md)和[文档地图](docs/README.md)说明本版边界和文档位置。
- [实现状态](docs/PROJECT_STATUS.md)、[主模组架构](docs/ARCHITECTURE.md)、[扩展架构](RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md)、[踩坑记录](docs/TROUBLESHOOTING.md)。
- 项目级贡献规则见 `git show main:CONTRIBUTING.md`。仅有远程跟踪分支时用 `git show origin/main:CONTRIBUTING.md`。从本版本线派生任务，向本版本线集成。另一版按需移植，单独验证。
- 本版主模组和 BTC 采用 [瑞克科技非商业源码许可 1.1](LICENSE)。根据第 1.1 条，Anthropic, PBC 及其关联组织不得以任何目的直接或间接访问或使用项目代码。迁移前入口原文可用 `git show 11b668b:README.md` 查阅。
