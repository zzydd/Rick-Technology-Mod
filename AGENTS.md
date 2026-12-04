# Rick Technology · 1.20.1 · Forge

这是 `mc/1.20.1-forge` 的版本工程。主模组 `rick_technology` 在 `src/`，可选附属 `rick_technology_btc` 在 `RickTechnology-BeyondTheCurve/`。主模组能独立运行，BTC 必须依赖同版本主模组。工具链为 Forge 47.4.22、ForgeGradle [6.0,6.2)、Gradle 8.8、Java 17。

## 先定位，再修改

1. 运行 `git worktree list`、`git status -sb`、`git branch --show-current`。确认当前是本版本线或从它派生的任务分支。两个版本独立演进，只处理当前任务指定的版本。
2. 共享 Git 规则对所有人和 AI 生效。找到 `main` 所在总目录，读其 `AGENTS.md`、`CONTRIBUTING.md` 和 `docs/README.md`。没有本地 `main` 工作目录时，用 `git show main:CONTRIBUTING.md` 或 `git show origin/main:CONTRIBUTING.md` 查看已有引用。总目录或本树如有 `AGENTS.local.md`，仅在相应本地副本使用，禁止纳入 Git。
3. 读[本版文档地图](docs/README.md)、[实现状态](docs/PROJECT_STATUS.md)和本次相关的设计。保留他人修改，在本树审阅并暂存本次改动。公共文档另在 `main` 提交，代码变更合回 `mc/1.20.1-forge`。
4. 提交写明版本、模块、原因、实际验证和未覆盖范围。移植记录源提交及必要差异。运行世界、日志、发布目录、个人规则和开发缓存留在本地。

## 版本约束

- 服务端拥有坐标、配置、扣费、历史、设备和票据状态。客户端只提交意图和展示结果。跨维、跨存档、越界和异步回调须按当前服务器会话确认。见[主模组架构](docs/ARCHITECTURE.md)。
- 物品和实体状态使用本版 NBT，网络走 SimpleChannel。主模组保持零 Mixin。入口进入稳定态后再申请临时区块票据，准备中的门阻挡实体。
- BTC 使用分段 64 位噪声坐标，普通区域保留原版采样。生产环境需检查 MixinConnector、SRG、refmap 与 class 60，详见排错记录。
- [BTC 架构](RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md)涵盖越界、紧急返回和外部存档。极远坐标和跨存档只用可丢弃或已备份的存档。

## 运行和记录

Windows Wrapper 使用本树 `.tools/jdk-17` 和独立 `.gradle-home`，不要混用其他版本的缓存。 Java 改动至少编译相关模块，完整交付使用 `.\gradlew.bat build :RickTechnology-BeyondTheCurve:build`。单独运行主模组用 `:runClient`，同时加载 BTC 用 `:RickTechnology-BeyondTheCurve:runClient`。更多任务见 [README](README.md)。

当前状态写入 `docs/PROJECT_STATUS.md`。按主题更新设计、[排错记录](docs/TROUBLESHOOTING.md)与[详细历史](docs/DEVELOPMENT_HISTORY.md)，保留原有证据和被替代方案。编译、启动、游戏内验收分别记录。
