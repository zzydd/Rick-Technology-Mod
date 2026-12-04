# 服务边界、配置与验收设计

> 历史原文 · 25453df · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[架构入口](../ARCHITECTURE.md)标明现行结论。

---

## 10. 服务边界

避免把全部逻辑写进 `PortalGunItem` 或 `PortalEntity`：

| 服务 | 职责 |
|---|---|
| `PortalGunService` | GUI 与左键发射的统一入口 |
| `PortalValidationService` | 枪型、距离、维度、坐标、冷却、资源校验 |
| `PortalPlacementService` | 射线命中、表面朝向、生成位置和空间检查 |
| `PortalPairService` | 创建、查找、同步关闭和清理成对端点 |
| `PortalChunkService` | 申请、恢复校验和释放端点区块票据 |
| `PortalInterferenceService` | 亚以太发射器范围判断 |
| `PortalTeleportService` | 安全落点和同维度/跨维度移动 |
| `PortalResourceService` | 原子式扣除 FE 与燃料 |
| `PortalClosureService` | 关闭夹断检测和自定义致命伤害 |

“原子式扣除”意味着所有校验通过后才一起扣除；若实体创建失败，应回滚或不扣费。

## 11. 配置与数据生成

服务端配置保存可平衡数值：

- 三把枪的 FE 容量、接收速率、开门消耗、距离和冷却。
- 传送门允许保持的最长时间；门可以被玩家提前关闭，但不能超过此上限。
- 每位玩家与全服可同时存在的传送门对数量，以及是否允许准备未加载的目标区块。
- 传送液容量。
- 发射器半径上下限与每 tick FE 消耗公式。
- 是否允许传送非玩家实体。

注册 ID、组件结构和网络协议不做配置项。

配方、模型包装 JSON、语言键、伤害类型、标签和掉落表优先由 Data Generator 生成；Blockbench 导出的 OBJ / MTL、贴图和手工 GUI 纹理由美术源文件管理。

## 12. 开发阶段与验收门槛

### Phase 0 — 工程基线

- NeoForge 1.21.1 + Java 21 可运行开发客户端和专用服务端。
- 固定依赖版本，建立数据生成和基础测试任务。
- 注册空壳物品后无注册错误、无客户端类泄漏到服务端。

### Phase 1 — 视觉垂直切片

- 先完成 Prototype 枪从 Blockbench 到游戏的完整链路。
- 验收第一/第三人称、GUI、掉落显示、光影兼容和发光材质。
- 流程稳定后才制作另外两把独立模型。

### Phase 2 — Portal Entity

- 成对端点能同步生成、开关、渲染、播放粒子和声音，但暂不传送。
- 多人客户端看到一致的 pair、phase、Style 和朝向。
- 主动关闭按键、最长开放时间、区块票据释放和夹断伤害可独立验证。

### Phase 3 — 服务器传送

- 双向同维度/跨维度、安全落点、朝向与速度转换和防循环。
- 使用无能源/无燃料/非法坐标/卸载维度等失败测试矩阵。

### Phase 4 — 科技系统（基础闭环已提前完成）

- FE 能力兼容、双持装填、工作台合成、控制 GUI 和发射器已完成；服务端配置仍待迁移。
- 使用至少一种第三方 FE 设备做实际充电验证。

### Phase 5 — 发布准备

- 平衡、专用服务器、多人、重登、区块卸载、死亡掉落和模组兼容测试。
- 原创声音、双语文本、配方查看器体验、许可证与发布说明。

## 13. 已知风险与提前决策

- 左键发射会与挖掘/攻击冲突：持枪时明确禁用这两种原版行为。
- 跨维度传送不能由客户端直接执行：必须只在服务端处理。
- 物品菜单绑定的是玩家手中 ItemStack：物品移动后关闭菜单，防止写错堆栈。
- 枪的发光优先留在标准烘焙模型材质内；传送门使用必要的透明/叠加渲染，自定义 Shader 延后。
- 远距离目标区块可能触发新区块生成：使用受限票据和异步准备，并设置全服传送门对上限。
- 成对端点必须作为一个事务创建和销毁，任何一端失败都不能留下孤立实体或区块票据。
- 关闭夹断属于必杀机制：伤害判定只在关闭开始的单个服务器 tick 执行，避免关闭动画期间重复扩大伤害区。
- 传送液完全绕开原版 Potion/酿造系统，使用带玻璃瓶的工作台无序合成链。
- 不把三把枪拆成三套重复类；“独立模型”不等于“重复业务代码”。
- 不把目标维度列表硬编码成主世界/下界/末地，需允许数据包或其他模组维度。

## 14. Python 工具约定

本项目若需要 Python 生成辅助资源、转换模型或批处理贴图：

- 只使用项目内独立虚拟环境，例如 `.venv-tools/`。
- 不向全局 Python 安装包。
- 虚拟环境、缓存和生成中间文件加入 `.gitignore`。
- 固定工具依赖版本并保存 requirements 文件。
- 纯 Java / Gradle / Blockbench 能完成的工作不强行引入 Python。

当前阶段没有 Python 工作，因此不会创建虚拟环境或安装任何包。

## 15. 设计依据

- [NeoForge 1.21.1：Items 与 DeferredRegister](https://docs.neoforged.net/docs/1.21.1/items/)
- [NeoForge 1.21.1：Data Components](https://docs.neoforged.net/docs/1.21.1/items/datacomponents/)
- [NeoForge 1.21.1：Capabilities / IEnergyStorage](https://docs.neoforged.net/docs/1.21.1/inventories/capabilities/)
- [NeoForge 1.21.1：Menus](https://docs.neoforged.net/docs/1.21.1/gui/menus/)
- [NeoForge 1.21.1：Screens](https://docs.neoforged.net/docs/1.21.1/gui/screens/)
- [NeoForge 1.21.1：Custom Payloads](https://docs.neoforged.net/docs/1.21.1/networking/payload/)
- [NeoForge 1.21.1：Particles](https://docs.neoforged.net/docs/1.21.1/resources/client/particles/)
- [NeoForge 1.21.1：Custom Model Loaders / OBJ / Separate Transforms](https://docs.neoforged.net/docs/1.21.1/resources/client/models/modelloaders/)
- [NeoForge：TicketController 区块票据 API](https://nekoyue.github.io/ForgeJavaDocs-NG/javadoc/1.21.x-neoforge/net/neoforged/neoforge/common/world/chunk/TicketController.html)
