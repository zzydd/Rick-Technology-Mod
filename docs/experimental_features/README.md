# 实验性功能扩展 — 设计总览

> **设计存档**　以下为早期方案的原始记录。后来由 BTC 独立子项目实现，部分挂载时机和 API 决策已经变化。现行说明见 [BTC 架构](../../RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md)。

> 状态：**仅设计存档，未实现**。本目录记录三个"史无前例"功能的完整设计，供后续实施参考。
> 适用版本：Forge 1.20.1（47.4.22）+ Rick Technology 主模组。

## 背景

用户希望让邪莫（Evil Morty）黄色传送枪获得三个超出原版引擎能力的功能：

1. **突破边界后可破坏/放置方块**，并删除边界红屏警示；
2. **突破 ±3000 万格距离限制**，允许玩家访问 int 允许的全部坐标范围（含"边境之地"）；
3. **跨存档传送**：玩家从当前存档传送到另一个存档（存档 B）的世界。

三个功能均已逐字节码核实可行性（详见各分文档），全部可行，但全部需要 Mixin 修改 Minecraft 引擎类，属于大改动。

## 已确认的决策记录（用户拍板）

| 议题 | 决策 |
|---|---|
| 架构 | 主模组保持**零 Mixin**；三个功能统一做成**独立扩展模组**（选装） |
| 功能1 红屏 | **完全删除**（黄枪授权时完全不渲染边界警示） |
| 功能2 上限 | **不限制**：clamp 到 `Integer.MAX_VALUE`，完整访问 int 全部范围；配**淡色 HUD 提示** |
| 功能3 写入语义 | 玩家在存档 B 的活动**可写回 B 的存档文件**（junction 直写） |
| 功能3 世界数据 | 存档 B 的**规则/时间/天气用当前存档的**（不迁移 B 的）；地形/种子用 B 的 |
| 功能3 挂载范围 | **选哪个挂哪个**：玩家选择目标存档时才动态挂载，不预挂全部 |
| 功能3 UI | 邪莫枪界面从"单一维度选择按钮"改为**两个按钮：存档选择 + 维度选择** |
| 实施 | **暂不实现**，先完成本目录设计文档 |

## 架构结论：为什么全部放进扩展模组

主模组当前**完全没有使用 Mixin**（build.gradle、resources、Java 源码均已核实为零引用），是纯 Forge 事件/API 实现。三个功能全部需要 Mixin，且性质相同（都是引擎级"放宽限制"），不存在"安全稳定 vs 有风险"的天然分界——引入 Mixin 本身就是主模组从无到有的架构变化（refmap、注解处理器、mixin 配置、与其它 mod 的兼容面）。

因此：

- **主模组零改动**（纯事件/API 不变，发布面保持不变，对服务器管理员友好）；
- **扩展模组统一承担全部 Mixin 基建与风险**；未来更多同类功能也收进扩展模组；
- 扩展模组运行时**依赖主模组**（mods.toml 声明），通过 mixin 自己的类（如 `PortalGunScreen`）与调用主模组已有的公开能力（`EntityPortalData` 等）集成，主模组**不需要新增 API**。

详细架构见 [04_addon_architecture.md](04_addon_architecture.md)。

## 文档索引

| 文档 | 内容 |
|---|---|
| [01_boundary_break.md](01_boundary_break.md) | 功能1：边界外方块交互 + 红屏删除 |
| [02_unlimited_distance.md](02_unlimited_distance.md) | 功能2：int 全范围访问 + 淡 HUD |
| [03_cross_save_portal.md](03_cross_save_portal.md) | 功能3：跨存档维度挂载 + 双按钮 UI |
| [04_addon_architecture.md](04_addon_architecture.md) | 扩展模组工程结构、Mixin 配置、风险 |

## 与主模组现有能力的关系

- 主模组已有：黄枪边界豁免（`evilMortyBypassesWorldBorder` 伤害/传送判定豁免，`EntityPortalData` 持久 NBT）、跨维传送服务（`PortalTeleportService`）、坐标库、门对与区块票据系统、`PortalGunScreen` GUI。
- 扩展模组**复用**：黄枪授权状态判定、`Entity#changeDimension` 跨维原语、现有传送枪界面交互模式。
- 扩展模组**不侵入**：主模组的票据账本、坐标库、门对索引；跨存档维度的区块票据由扩展模组自行用 `ForgeChunkManager` 管理。
