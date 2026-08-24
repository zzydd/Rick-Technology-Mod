# Rick Technology (Forge 1.20.1)

一个面向 Minecraft 1.20.1、Forge 47.4.22 和 Java 17 的非商用同人科技 Mod（瑞克科技）。

项目重点是三种独立传送枪、成对双向传送门、原创低多边形视觉、FE 能源兼容和科技树体验。
可选扩展 `RickTechnology-BeyondTheCurve`（BTC）提供黄色门越界、极端坐标与现代边境之地、跨存档挂载等实验性功能。

## 开发环境

- Minecraft 1.20.1
- Forge 47.4.22
- ForgeGradle `[6.0,6.2)`、Gradle 8.8
- Java 17（Temurin 17.0.20，位于项目内 `.tools/jdk-17`）

工具链全部位于项目文件夹内：`GRADLE_USER_HOME` 重定向到 `.gradle-home/`，`org.gradle.java.home` 指向 `.tools/jdk-17`。
**必须使用项目 `gradlew.bat` 运行/构建**；IDE 需手动把 Gradle home 指向 `.gradle-home`、JVM 指向 `.tools/jdk-17`。
切勿混用系统 Gradle/Java 21 与项目内工具链（两套 daemon 与缓存会互相冲突）。

## 常用任务

Windows：

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
.\gradlew.bat runServer
.\gradlew.bat runData
.\gradlew.bat :RickTechnology-BeyondTheCurve:build
```

## 版本协作约定

- 新功能开发先在 1.21.1 工程完成（`D:\MinecraftDev\RickPortalTechnology`，NeoForge，**只读**），再按 1.21.1 等价重构到本工程。
- 移植/重构只处理不兼容的用法，保持逻辑、架构、实现方式与 1.21.1 严格对齐；确实无等价 API 时才允许换等价实现，且须先与用户确认。
- 1.20.1 与 1.21.1 的差异与迁移要点见 [`AGENTS.md`](AGENTS.md)「Forge 1.20.1 迁移」及后续章节。

## 文档

- 当前权威事实、约束与状态：[`AGENTS.md`](AGENTS.md)（7 节编号结构：身份/产品约束/玩法基线/架构边界/BTC 边界/工具协作规则/构建测试状态）
- **文档统一入口**：[`docs/README.md`](docs/README.md)（含全部文档状态索引）
- 当前实现状态：[`docs/PROJECT_STATUS.md`](docs/PROJECT_STATUS.md) `[当前权威]`
- 配置系统（[已实现]）：[`docs/CONFIG_SYSTEM_DESIGN.md`](docs/CONFIG_SYSTEM_DESIGN.md)
- 配方与能源数值（部分过时，以配置系统为准）：[`docs/RECIPES_AND_ENERGY.md`](docs/RECIPES_AND_ENERGY.md)
- 进度树（[已实现]）：[`docs/ADVANCEMENTS.md`](docs/ADVANCEMENTS.md)
- 关键开发历史（[历史记录]）：[`docs/DEVELOPMENT_HISTORY.md`](docs/DEVELOPMENT_HISTORY.md)
- 双版本代码评审标准与报告：[`docs/CODE_REVIEW_STANDARDS.md`](docs/CODE_REVIEW_STANDARDS.md)、[`docs/code-review/`](docs/code-review/)
- BTC 扩展架构：[`RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md`](RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md)
- 功能验收：以 `测试任务/` 统一测试面板（22 组 321 项）+ 游戏内实测为准

## 许可证

All Rights Reserved。参见 [`LICENSE`](LICENSE)。
