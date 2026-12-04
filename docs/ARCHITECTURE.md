# 1.21.1 NeoForge 主模组架构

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

物品状态使用 Data Components。服务器通过 Custom Payload 处理请求，实体附件保存临时防回传或持久授权，跨维移动使用 DimensionTransition。FE 通过 NeoForge 的 IEnergyStorage 对外提供。

## 从开门到关闭

确认坐标和实际开门都按 `PortalPlacementService.Placement.withinHeight` 校验门心。垂直终端的门心在输入 Y 上方 1.5 格，水平终端在上方 0.035 格。门心可以超过建造高度，上限为原版实体高度上界（不含），下限为目标维度最低建造高度减 63。外部存档未挂载时只核对实体高度范围，真正开门挂载后再查该维度下限。确认坐标不会触发挂载。

1. 服务端验证起点、目标、屏蔽、资源与越界授权。进入异步阶段时绑定受理的物品、门对和服务器会话。单纯切换手槽不等同于丢弃或替换原物品。
2. 需要准备目标区块时，入口先承担等待状态。当前实现等入口进入稳定态再申请缺失区块的临时票据。准备期间门面阻挡实体，目标未就绪不能穿越。 每 tick 以 `getChunkNow` 查询，60 秒超时，避免服务器线程同步等生成。
3. 目标达到 FULL 后复核状态，完成双端点创建和一次扣费，按 `pairId` 记一条历史。替换时保留旧门标识，失败时释放临时票据并恢复仍存活的旧映射。主动关闭、失败、超时和停服都要收束。
4. 两端稳定且有安全出口时允许穿越。实体离开目标门面后解除防回传。完全封死时阻挡通行。关闭瞬间判定夹断并释放票据，端点按关闭动画结束。旧服务器会话的回调不得进入新会话。

按住关门键开门时，客户端省略已开启和加载中的提示。服务端以门对 ID 判断异步结果是否仍属于活动请求。已撤回的请求只执行清理，仍有效的请求若准备失败则照常报错。准备中取消不扣费、不写历史，已经成功创建的门对立即关闭也只结算一次。

## 极远门的实体追踪

固定端点的水平区块号经过 `SectionPos` 打包和解包后若与真实区块不符，`PortalEntity.isAlwaysTicking()` 让该门独立于共享区段状态参与追踪和客户端更新。可见范围仍由原版玩家追踪与区块发送条件决定。客户端旋转和呼吸缩放使用实体计时，服务端门对生命周期仍由 `PortalPairService` 每刻推进一次。见[复现与画面测量](history/2026-12-05-portal-visibility.md)。

## 数据、资源与扩展

- 历史、坐标点按玩家和服务器或存档隔离。历史可配置至 10,000 条，网络每页 100 条。FE 和燃料等大整数拆成高低两个 16 位菜单槽。
- [矿物与合成](RECIPES_AND_ENERGY.md)记录配方。传送液是工作台有序合成的普通物品。匹配液体在主手、对应设备在副手，余量不超过 10% 时整瓶补满。数值按本版 `ServerConfig` 与 `EmitterTier`。
- 客户端处理输入、Screen、动画和展示。三种设备的模型和材质独立，三色传送门共享正圆几何与纹理。采用标准烘焙管线和专用端点渲染，不引入 GeckoLib。内部进度图标和触发见[进度系统](ADVANCEMENTS.md)。
- 主模组以 `cn.zzydd.mcmod.rick_technology.api` 和客户端扩展钩子提供能力。BTC 可以不安装。开发运行直接引用主模组源码集。

## 原始架构分册

以下依次对应 `11b668b:docs/ARCHITECTURE.md` 全文。分册中的“当前”和“未来”指编写时点。第 16 节记录后续性能与准备机制调整。

- [1–4 · 工程身份、目录、注册](architecture/01-structure.md)
- [5–7 · 物品、数据、GUI 与网络](architecture/02-items-and-ui.md)
- [8 · 端点状态、伤害和屏蔽设备](architecture/03-portals.md)
- [9 · 渲染与资源规范](architecture/04-rendering.md)
- [10–15 · 服务、配置、开发阶段和设计依据](architecture/05-services.md)
- [16–17 · 空间索引、持久化与性能修复](architecture/06-performance.md)
