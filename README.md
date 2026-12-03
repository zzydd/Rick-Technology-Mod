# Rick Technology · 瑞克科技

一个仓库，两条独立的 Minecraft 维护线。打开对应版本的工作树就能开发主模组和可选扩展 **Beyond the Curve（BTC）**。总目录检出 `main`，用于项目导航、共同约定和跨版本记录。

| 开发对象 | 工作目录 | 长期分支 | 工具链 |
|---|---|---|---|
| 公共规则与共用文档 | 仓库总目录 | `main` | Git |
| Minecraft 1.21.1 | `1.21.1-NeoForge/` | `mc/1.21.1-neoforge` | NeoForge 21.1.244 · Java 21 · Gradle 9.2.1 |
| Minecraft 1.20.1 | `1.20.1-Forge/` | `mc/1.20.1-forge` | Forge 47.4.22 · Java 17 · Gradle 8.8 |

**新设备**先按[工作树指南](docs/WORKTREES.md)检出需要的版本。普通克隆只展开当前分支，网页上通过分支选择器查看各自的代码、提交和版本文档。版本目录由 Git 在本机构建，`main` 不收录子仓库或源码副本。

**在 IDEA 中切换版本**　打开总目录，在右上角选择带版本号的 Gradle 运行配置。每版都有主模组、主模组加 BTC 的客户端和服务端，共八个入口。两个版本同时检出，无须切换 Git 分支。首次关联、JDK 和缓存设置见[单窗口使用说明](docs/BUILD_AND_RUN.md#如何使用-idea)。

**已有工作区**可在总目录执行以下命令。示例使用 PowerShell。

```powershell
git worktree list
git -C 1.21.1-NeoForge status -sb
git -C 1.20.1-Forge status -sb
```

- [全项目 Git 规则](CONTRIBUTING.md)适用于所有贡献者、AI、设备和未来的远程协作。
- [构建与运行](docs/BUILD_AND_RUN.md)列出两个版本的环境、任务、输出和运行目录。
- [版本差异与移植](docs/PORTING.md)记录两条线已经对齐和仍有差异的功能。两边无须同步发布。
- [文档地图](docs/README.md)按问题定位设计、排错、旧版验收和迁移记录。
- [自动化协作入口](AGENTS.md)说明如何定位当前工作树和适用规则。

主模组 `rick_technology` 和附属 `rick_technology_btc` 独立编号，BTC 依赖同一 Minecraft 版本的主模组。项目是非商用《Rick and Morty》同人 Mod，授权范围见 [LICENSE](LICENSE)。
