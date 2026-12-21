# Rick Technology · 瑞克科技

![Rick Technology 瑞克科技封面](docs/%E5%B0%81%E9%9D%A2.png)

瑞克科技是一个受《瑞克与莫蒂》启发的 Minecraft Java 版模组。从蓝色的初代空间传送枪起步，采集以太矿石、合成传送液并给设备充电。升级到瑞克或邪莫的传送枪，就能在不同维度间开启双向传送门。

**[在 Modrinth 下载主模组](https://modrinth.com/mod/rick-technology/versions)** · [开发入口](#开发入口) · [English summary](#english-summary)

## 下载与安装

| Minecraft | 加载器 | Java |
| --- | --- | --- |
| 1.20.1 | Forge | 17 |
| 1.21.1 | NeoForge | 21 |

在 Modrinth 选择对应 Minecraft 版本和加载器的文件，将下载的 `.jar` 放入游戏实例的 `mods/` 目录。联机时，在服务端和每个客户端都安装匹配的模组版本。主模组可以独立安装。

## 主模组玩法

| 传送枪 | 门的颜色 | 用途 |
| --- | --- | --- |
| 初代空间传送枪 | 蓝色 | 同维度内的短距离传送 |
| 瑞克传送枪 | 绿色 | 同维度传送与跨维度旅行 |
| 邪莫传送枪 | 金色 | 跨维度旅行，搭配 BTC 可探索世界边界之外 |

- **FE 能量与传送液。** 开门同时消耗能量和对应的传送液。传送液在工作台合成，以太晶体发电机可以为设备供电。
- **双向传送门。** 两端可用后即可往返，远处的出口由游戏先准备目标区块。默认按 `X` 关闭自己的传送门。
- **以太矿物。** 在主世界深层寻找以太、亚以太和超以太矿石，作为制作传送设备和相关物品的原材料。
- **干扰与配置。** 亚以太和超以太发射器可以干扰传送枪。服务器可以调整能耗、距离和传送限制。

## 附属模组 · Beyond the Curve

**Beyond the Curve（BTC，`rick_technology_btc`）** 是依赖瑞克科技（`rick_technology`）的可选实验扩展。两条开发分支都可以单独构建 BTC。

- **越过世界边界。** 使用邪莫传送枪取得越界权限后，可以探索边境之墙、遥远之地等极远地形。
- **跨存档旅行。** 单人游戏中可以用邪莫传送枪前往同一游戏实例的其他兼容存档。扩展直接读写目标存档，体验前请先备份。
- **紧急返回。** 默认按 `F4` 发起返回，成功后清空主手传送枪的能量与传送液。

上方的 Modrinth 下载链接对应主模组。BTC 联机使用时，客户端与服务端都需要同时安装主模组和匹配的 BTC。

## 开发入口

`main` 是项目首页和公共文档。要查看源码、对应版本的实现状态或启动说明，在 GitHub 的分支选择器切换到目标维护线。

| Minecraft | 维护分支 | 本地工作树 |
| --- | --- | --- |
| 1.20.1 Forge | `mc/1.20.1-forge` | `1.20.1-Forge/` |
| 1.21.1 NeoForge | `mc/1.21.1-neoforge` | `1.21.1-NeoForge/` |

每条维护线的根工程是主模组，`RickTechnology-BeyondTheCurve/` 是 BTC。新设备按[工作树指南](docs/WORKTREES.md)检出目标版本，再按[构建与运行](docs/BUILD_AND_RUN.md)使用该版本的 Gradle Wrapper 或 IDEA 运行配置。

[文档地图](docs/README.md) · [版本差异与移植](docs/PORTING.md) · [贡献规则](CONTRIBUTING.md)

## English summary

Rick Technology is a Minecraft Java Edition fan mod inspired by *Rick and Morty*. Craft three portal guns, power them with FE and portal fluid, and travel through two-way portals. The optional *Beyond the Curve* add-on explores terrain beyond the world border and adds experimental travel between compatible local saves in singleplayer.

The base mod is available for **Forge 1.20.1** and **NeoForge 1.21.1**. Install the matching build on both the server and clients for multiplayer. [Download on Modrinth](https://modrinth.com/mod/rick-technology/versions)

## 授权

本项目是非官方的《瑞克与莫蒂》同人作品，采用 [瑞克科技非商业源码许可 1.1](LICENSE)。根据第 1.1 条，Anthropic, PBC 及其关联组织不得以任何目的直接或间接访问或使用项目代码。个案授权、私下漏洞报告和普通反馈可通过邮箱 `zzydd6699@qq.com`、QQ `1918735084` 或 [Bilibili 私信](https://space.bilibili.com/543085311) 联系。
