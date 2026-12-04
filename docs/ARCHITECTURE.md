# 1.20.1 Forge 主模组架构

本页记录当前代码路径。下方按主题保存原始设计，旧文档中的项目名称、提议目录、接口和阶段描述按当时理解。数值见 [ServerConfig 对照入口](PROJECT_STATUS.md)，BTC 的引擎改动见[扩展架构](../RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md)。

## 状态与所有权

| 位置 | 负责的状态与入口 |
|---|---|
| `RickPortalTechnology` 与注册层 | 加载本版配置、注册表、网络与事件。主类不直接依赖扩展类 |
| `PortalGunItem`、`ModNetworking` | 处理请求。服务端再次校验玩家、持有物、当前菜单、坐标、维度和权限 |
| `PortalPlacementService` | 六向入口定位和附着。终端取已保存的目标与方向 |
| `PortalPairService` | 接受请求、准备目标、绑定门对与所有者、扣费、关闭和清理 |
| `PortalEntity`、`PortalTeleportService` | 端点阶段、碰撞、夹断，扫掠穿越、出口安全和离面防回传 |
| `ModChunkTickets`、`PortalTicketLedger` | 临时准备票据、活动端点最小区块集合与持久台账 |
| `SubAetherInterference` | 按维度维护已加载设备索引，开门和设备启用时核对受影响端点 |

本版使用 NbtKeys 读写 ItemStack NBT，EntityPortalData 维护实体持久 NBT。SimpleChannel 在构造期初始化，按方向注册报文。`NetworkHooks.openScreen` 随菜单创建发送初始参数。跨维使用 ITeleporter 与 PortalInfo，同维非玩家在原实体上 moveTo。活动端点以 ForgeChunkManager 持久化票据，准备阶段使用内存区块票据。物品能力通过 ForgeCapabilities 公开。

## 从开门到关闭

1. 服务端验证起点、目标、屏蔽、资源与越界授权。进入异步阶段时绑定受理的物品、门对和服务器会话。单纯切换手槽不等同于丢弃或替换原物品。
2. 需要准备目标区块时先建立入口，等开启动画完成后申请临时票据。准备中的门从开启阶段起阻挡实体。每 tick 用 `getChunkNow` 查询 FULL，60 秒超时。Forge 的 `forceChunk` 会同步取得区块，因此准备阶段直接提交内存区块票据。
3. 目标达到 FULL 后复核状态，完成双端点创建和一次扣费，按 `pairId` 记一条历史。替换时保留旧门标识，失败时释放临时票据并恢复仍存活的旧映射。主动关闭、失败、超时和停服都要收束。
4. 两端稳定且有安全出口时允许穿越。Forge 在世界刻结束后遍历本刻可更新的实体，沿用同一套扫掠、出口和离面判定。主动关门后晚到的准备回调静默清理。关闭瞬间判定夹断并释放票据，端点按关闭动画结束。旧服务器会话的回调不得进入新会话。

## 数据、资源与扩展

- 历史、坐标点按玩家和服务器或存档隔离。历史可配置至 10,000 条，网络每页 100 条。FE 和燃料等大整数拆成高低两个 16 位菜单槽。
- [矿物与合成](RECIPES_AND_ENERGY.md)记录配方。传送液是工作台有序合成的普通物品。匹配液体在主手、对应设备在副手，余量不超过 10% 时整瓶补满。数值按本版 `ServerConfig` 与 `EmitterTier`。
- 客户端处理输入、Screen、动画和展示。三种设备的模型和材质独立，三色传送门共享正圆几何与纹理。采用标准烘焙管线和专用端点渲染，不引入 GeckoLib。内部进度图标和触发见[进度系统](ADVANCEMENTS.md)。
- 主模组以 `cn.zzydd.mcmod.rick_technology.api` 和客户端扩展钩子提供能力。BTC 可以不安装。开发运行直接引用主模组源码集。

## 原始架构分册

以下依次对应 `3f3a456:docs/ARCHITECTURE.md` 全文。分册中的“当前”和“未来”指编写时点。原架构从 1.21.1 设计演进而来。NeoForge 专有接口保留为移植来源，实际采用本页的 Forge 实现。

- [1–4 · 工程身份、目录、注册](architecture/01-structure.md)
- [5–7 · 物品、数据、GUI 与网络](architecture/02-items-and-ui.md)
- [8 · 端点状态、伤害和屏蔽设备](architecture/03-portals.md)
- [9 · 渲染与资源规范](architecture/04-rendering.md)
- [10–15 · 服务、配置、开发阶段和设计依据](architecture/05-services.md)
- [16 · 空间索引、持久化与性能修复](architecture/06-performance.md)
