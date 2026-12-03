# Beyond the Curve · 1.20.1 Forge

BTC 是依赖 `rick_technology` 的可选扩展，客户端和服务端同时安装。扩展自己的 Mod ID 为 `rick_technology_btc`。从本版[根工程](../../README.md)启动 BTC 任务，主模组从源码集加载。

## 授权、世界生成和恢复

只有主模组授予黄色越界权限的实体才能进入对应移动和交互路径。HUD 警告不等于坐标禁区。完整有符号 int 的最末区块仍可能触及引擎打包和邻域边界。极远测试使用可丢弃世界。

本版保留 `ImprovedNoiseMixin` 与 `ExtremeWorldgenContext` 的 32 倍旧式晶格投影。`ChunkStatusMixin` 对边境区的结构起点、结构引用、装饰与生成刷怪阶段有限制。不要套用另一版本的 64 位噪声坐标、探测命令或分层验收值。

生产环境以 MixinConnector 注册，Mixin 注入类使用 class 60，运行环境仍为 Java 17。通过 @Accessor/@Invoker 保留生产 SRG 映射。开发时需要 refmap 回映射和 `createSrgToMcp/output.srg`。`NoiseChunkMixin` 与 `LevelRendererMixin` 的注入点按本版代码核对。

## 紧急返回与外部存档

- 默认键 `F4`，主手持可用设备并满足资源条件。成功后按配置扣 10 倍次数、50 倍基础 FE，默认造成 10 点伤害并进入 300 秒冷却。早期 F2 或清空资源的记录只作历史。
- 外部挂载只在集成服务器开放。扫描同实例兼容存档，排除已锁定或不兼容目标。选择和确认只编辑目标，真正发射时服务端才准备挂载。跨存档和从外部源开门仅允许 Evil Morty。
- `ExternalWorldManager` 按服务器管理 `MOUNTS` 与 `PREPARATIONS`。多源可并存，同源准备共享任务。持有玩家或活动门引用的世界继续挂载，引用归零后保存释放。旧文的单挂载和选择即切换方案已被替代。
- 外部源实时读写，无自动副本。默认 `O` 打开同 UUID 外部背包，单人主玩家同时处理 `level.dat/Data/Player` 和 `playerdata/<UUID>.dat`。无数据时打开空界面，未修改不写回。

## 设计原文与验收

下列四份按顺序保留 `3f3a456` 的扩展设计全文。早期设想与实现以其日期区分，现行说明在本页和[版本状态](../../docs/PROJECT_STATUS.md)。

1. [定位和阶段计划](details/01-scope.md)
2. [外部存档界面与早期挂载过程](details/02-mount-design.md)
3. [边界、极远坐标和地形技术细节](details/03-worldgen.md)
4. [返回、生命周期与开发运行](details/04-lifecycle.md)

[边界交互](PHASE_1_QA.md) · [极远坐标](PHASE_2_QA.md) · [跨存档](PHASE_3_EXTERNAL_SAVE_QA.md)。旧步骤与现状冲突时，保留旧证据并在对应版本记录补测结果。
