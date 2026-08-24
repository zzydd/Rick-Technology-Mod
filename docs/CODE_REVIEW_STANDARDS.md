# Rick Technology 双版本代码审查标准（Code Review Standards）

> 状态：`[历史审查规范]`。本文用于解释 2026-08-22 审查报告的口径，不代表当前任务授权、当前版本状态或待执行计划。

| 项目 | 内容 |
|---|---|
| 文档版本 | 1.0 |
| 日期 | 2026-08-22 |
| 状态 | **待用户确认**（确认后复制一份到 1.21.1 工程 `docs/`，再对齐颗粒度后开工） |
| 适用范围 | 1.21.1 与 1.20.1 两个版本 × 主模组（`rick_technology`）+ 扩展模组（`RickTechnology-BeyondTheCurve`）共四个代码库 |

---

## 1. 目的与范围

### 1.1 目的
对四个代码库做一次**完整、只读**的代码审查，按本文档分级标准记录问题、输出分级报告并提出修复方案。审查不修改任何文件；所有修复动作必须经用户批准后另行执行。

### 1.2 审查对象

| 版本 | 工具链 | 路径 | 模组 |
|---|---|---|---|
| 1.21.1 | NeoForge 21.1.244 + ModDevGradle 2.0.143 + JDK 21 | `D:\MinecraftDev\RickPortalTechnology` | 主模组（`src/main/java`）+ BTC 子工程（`RickTechnology-BeyondTheCurve`） |
| 1.20.1 | Forge 47.4.22 + ForgeGradle 6 + JDK 17 | `D:\MinecraftDev\RickPortalTechnology-1.20.1` | 主模组（`src/main/java`）+ BTC 子工程（`RickTechnology-BeyondTheCurve`） |

### 1.3 审查范围（默认）
- Java 源码：全部（含 mixin、事件、网络、渲染、数据、资源注册）。
- 资源文件：语言文件、配方/进度/战利品/标签、模型/贴图引用、`mods.toml`/`neoforge.mods.toml`、`pack.mcmeta`、`mixins.json`、MANIFEST。
- 构建脚本：`build.gradle`、`settings.gradle`、`gradle.properties`、`gradlew(.bat)` 配置（工具链一致性、依赖版本）。
- **不审查**：`run/`、`build/`、`.gradle-home/`、`.tools/`、`Release/` 等产物/工具目录；文档性文件（`docs/`、`README`）只作参考。
- 待确认项见 §7。

### 1.4 只读原则
- 审查过程中**不修改任何文件**（包括不添加临时日志）。
- 需要运行验证的问题：先按代码/字节码/日志推断，确需运行验证的，在报告中标注"需运行验证"，由用户决定是否执行。
- 1.21.1 工程为只读参考基线：任何针对它的修改（即使只是建议落地）都需用户单独批准。

---

## 2. 权威信源

审查判定以以下权威信源为准（版本对应：1.20.1 ↔ Forge 官方 1.20.x 文档 / JDK 17；1.21.1 ↔ NeoForge 官方文档 / JDK 21）。

| 信源 | URL | 用途 |
|---|---|---|
| NeoForge 官方文档 | https://docs.neoforged.net/ | 1.21.1 注册/事件/网络/能力/Data Attachment/渲染等权威用法 |
| Minecraft Forge 官方文档（1.20.x） | https://docs.minecraftforge.net/en/1.20.1/ | 1.20.1 注册/事件/SimpleChannel/能力/ForgeGradle 等权威用法 |
| ForgeGradle | https://github.com/MinecraftForge/ForgeGradle | 构建脚本、run 配置、映射 |
| Minecraft Wiki（Java Edition） | https://minecraft.wiki/ | 原版机制（区块状态、实体跟踪、标签/进度/配方/战利品格式、数据包） |
| Minecraft Wiki：数据包 | https://minecraft.wiki/w/Data_pack | 数据资源格式校验 |
| SpongePowered Mixin Wiki | https://github.com/SpongePowered/Mixin/wiki | Mixin 注入类型、refmap、混入语义 |
| Mixin 社区文档 | https://mixin-wiki.readthedocs.io/ | @Inject/@Redirect/@ModifyVariable 等细节 |
| Java 官方 API（17） | https://docs.oracle.com/en/java/javase/17/docs/api/ | 1.20.1 侧 API 正确性 |
| Java 官方 API（21） | https://docs.oracle.com/en/java/javase/21/docs/api/ | 1.21.1 侧 API 正确性（含 `Math.clamp` 等新 API） |
| Gradle 官方文档 | https://docs.gradle.org/ | 构建脚本正确性 |
| fastutil 官方 | https://fastutil.di.unimi.it/ | 集合/长整型容器语义（本项目大量使用 Long2Object/LongAVLTreeSet） |
| SLF4J 官方 | https://www.slf4j.org/ | 日志 API 正确性 |
| JCP/JSR 133（Java 内存模型） | https://jcp.org/en/jsr/detail?id=133 | 线程安全/可见性判定依据 |
| 语义化版本 | https://semver.org/ | 版本号判定 |

> 信源冲突时的裁定顺序：官方文档（NeoForge/Forge）> Minecraft Wiki > Mixin 官方 > 反编译字节码（以实际运行环境为准）> 社区经验。**若出现官方文档与反编译字节码不一致，以字节码/运行行为为准并在报告中注明。**

---

## 3. 问题分级定义

每个问题必须归入且仅归入一级（对齐问题可与其它级同时标记，见 §3.7）。报告格式见 §5。

### 3.1 T0 级别（系统级异常）
**定义**：可能导致运行环境异常的错误——JVM 崩溃、内存溢出（OOM）、栈溢出、GC 失控、显卡/驱动层错误、无限递归导致进程卡死、本地文件系统损坏等。
**判定要点**：
- 无限递归 / 无限循环（无退出条件或条件永真）。
- 大对象无界分配、每 tick 无界增长集合、`OutOfMemoryError` 风险路径。
- `StackOverflowError` 风险（深递归、循环调用、互相调用）。
- 原生层调用（GL/LWJGL）非法用法导致驱动崩溃。
- 对文件/IO 的无界写入（撑爆磁盘）。
**处理要求**：必须修复（需用户批准），报告中必须给出最小复现路径。

### 3.2 灾难级问题
**定义**：导致游戏/服务端无法启动、运行中崩溃、**坏档**（存档数据损坏/无法加载/实体丢失/区块损坏）等恶劣后果。
**判定要点**：
- 模组加载/注册阶段崩溃（注册表冻结后注册、`mods.toml` 错误、mixin 目标加载失败 `MixinTargetAlreadyLoadedException`、`MixinApplyError`）。
- 任意空指针在启动路径、世界加载路径、存档读写路径上未防护。
- 存档 NBT 读写不一致导致实体/数据丢失或损坏（含 §4.15 持久化检查项）。
- 区块生成管线崩溃、世界无法进入、维度加载失败。
- 死锁（两个以上锁交叉等待）导致服务端永久挂起。
**处理要求**：必须修复（需用户批准）。

### 3.3 严重问题
**定义**：语法错误、逻辑漏洞、可利用漏洞、状态不一致/非原子、空指针/野指针、找不到类/方法/字段、重要判断逻辑错误。
**判定要点（逐类）**：
- **语法/编译**：编译失败（若已能构建则此项通常为空，但需核对告警级别）。
- **刷物品/复制**：物品、FE、燃料、次数在任何路径上可复制（容器关闭、死亡、传送、断线、双击、时序竞争）。
- **幽灵实体/方块**：实体或方块状态在客户端/服务端残留、重复生成、删除后仍存在、双方不一致。
- **越权/漏洞**：服务端未校验的客户端输入（传送请求、目标坐标、半径、冷却、距离、维度）、命令/接口越权、可利用的崩溃点（客户端可触发服务端异常）。
- **状态不一致**：客户端与服务端同步状态（phase、transmission、FE、档位、半径、红石模式）在正常流程下出现分叉。
- **非原子性**：多步操作（扣费+开门、创建成对端点、票据获取+实体加入、存档写入）无事务性/回滚，中途失败留下脏状态。
- **空指针/野指针**：可空返回值未判空、`level` 跨维度/卸载后使用、实体 `isRemoved` 后访问、map 缺键。
- **找不到类/方法/字段**：反射、mixin 描述符、混淆/重映射错误。
- **判断逻辑**：边界条件（`>=`/`>`）、`&&`/`||` 短路、取反、`equals` vs `==`、UUID/ID 比较、浮点比较、`Mth.clamp` 参数顺序。
**处理要求**：必须修复或给出明确的缓解方案（需用户批准）。

### 3.4 性能问题
**定义**：可能导致卡顿、TPS 下降、内存占用上升的问题，含瞬时与持续两类。
**判定要点**：
- 每 tick 高开销：大集合全量遍历、AABB 全量扫描、`getEntities` 大范围查询、`level.getBlockState` 热点、字符串拼接/日志高频。
- 空间索引缺失或失效（区块桶、距离查询无索引）。
- 分配热点：每 tick 创建对象/集合/流（GC 压力）。
- 网络：高频发包、大包、无节流。
- 异步：Future 未复用、线程池滥用、阻塞主线程。
- NBT/IO：全量序列化、磁盘同步频繁。
- 缓存缺失：`getCapability`/注册表查找热点、`ResourceLocation` 重复构造。
**判定要点附加**：需结合运行日志（卡顿时间点栈、TPS）或明确算法复杂度（如 O(n²) 遍历）论证；不能仅凭直觉。报告中需给出"影响面+量级估算"。

### 3.5 普通问题
**定义**：过时语法/API、弃用警告、命名/格式不规范、魔法数、可读性、冗余代码。
**判定要点**：
- 使用已弃用 API（`new ResourceLocation`、旧 `VertexConsumer` 用法、已移除构造器）——若 1.20.1 无等价替代则不算问题。
- 与官方推荐写法不符（如 1.20.1 用 `DeferredRegister` 而不用裸注册）。
- 硬编码字符串/数字可提取为常量。
- 死代码、未使用字段/导入、注释与实现不符。
**处理要求**：记录，建议性修复。

### 3.6 对齐问题（1.21.1 ↔ 1.20.1 差异）
**定义**：1.20.1 相对 1.21.1 在**逻辑、架构、代码格式、实现方式**上的非必要差异——即违反用户规则"重构只应该重构不兼容的用法，改成兼容、相同、等价、或者相似的用法"。
**判定基准**：以 1.21.1 为基准，逐一核对 1.20.1 对应文件；发现差异后判断其是否属于：
1. **必要的不兼容适配**（API/格式等价转换，如 Data Components→NBT、Data Attachment→实体 NBT、Custom Payload→SimpleChannel、DimensionTransition→ITeleporter、ForgeChunkManager 等）——**不算问题**（A 类）。
2. **必要的换实现**（用户已接受的 B 类：Mixin 改写 Inject/Redirect+ThreadLocal、注入点移动、LevelTickEvent 区块扫描、服务端驱动生命周期 `tickPortals`、同维度非玩家 moveTo 等）——**不算问题**，但须在报告中列入"已知差异备查"。
3. **用户拍板的差异**（见 §3.7 豁免清单）——**不算问题**。
4. 其余任何逻辑/架构/格式/实现上的偏离——**记为对齐问题**，报告中必须说明：1.21.1 怎么做、1.20.1 怎么做、为什么该偏离不是必要适配、等价替代方案是什么。
**格式差异范围**：命名风格、包结构、方法拆分、注释、日志文案、常量组织等（除非 1.20.1 侧因 API 差异必须不同）。

### 3.7 用户已确认豁免清单（对齐审查时不算问题，仅备查）
| 编号 | 差异 | 用户确认 |
|---|---|---|
| E1 | 超以太矿石 `minecraft:ore` + size=3 + rarity 12（1.20.1 保持；1.21.1 的 size=2 在 1.20.1 实测不生成） | 2026-08-22 拍板 |
| E2 | 传送核心配方 F 材料 `minecraft:echo_shard`（1.20.1 无 heavy_core） | 2026-08-22 拍板 |
| E3 | BTC 满亮从 1.21.1 接口层（BlockAndTintGetter）并入 1.20.1 渲染层（LevelRenderer.getLightColor） | 2026-08-22 拍板 |
| E4 | 1.20.1 主模组零 Mixin（扩展模组负责 mixin）——架构性 | 2026-08-17 拍板 |
| E5 | 极端坐标门面动画冻结/抽搐不修复 | 2026-08-22 拍板 |
| E6 | 1.20.1 服务端驱动门生命周期（tickPortals，因极端区块实体不 tick） | 必要适配（B 类，备查） |
| E7 | 同维度非玩家实体传送走 moveTo 不重建 | 必要修复（B 类，备查） |
| E8 | A/B 类必要适配整体（注册层、网络、能力、票据、跨维传送、Mixin 改写等） | 2026-08-22 拍板 |

> 新增任何"必要差异"判定前，若边界模糊，记录为"待用户核对"项，不擅自豁免。

---

## 4. 审查维度与检查清单

以下每项检查点给出：**检查内容 / 判定依据（信源）/ 命中后的默认级别**。级别可因上下文升降，但必须注明理由。

### 4.1 构建与工程配置
- 工具链一致性：1.20.1 必须用项目内 `.tools/jdk-17` + `.gradle-home/`（`gradlew.bat`）；1.21.1 用 JDK 21。检查 `gradle.properties`（`org.gradle.java.home`、`GRADLE_USER_HOME` 重定向）、`gradlew.bat`。
- 依赖版本：Forge/NeoForge 版本、ForgeGradle/ModDevGradle 版本、Mixin 版本与 `minVersion` 匹配。
- 映射配置：1.20.1 dev 运行需要 `mixin.env.remapRefMap=true` + `refMapRemappingFile`；1.21.1 对应 ModDevGradle 配置。
- mixin 编译目标：1.20.1 必须 class 60（Java 16）；检查 `options.compilerArgs` 的 `-source/-target`（不能用 `release=16` 导致子工程 JVM 推断问题）。
- 产物打包：MANIFEST `MixinConnector` 属性、`jar.manifest`、refmap 打包、`pack.mcmeta`（pack_format 15）。
- 级别：缺失/错误配置 → 灾难级；弃用配置 → 普通。

### 4.2 模组生命周期与注册
- `@Mod` 主类构造时机：SimpleChannel 必须在通道锁定前初始化（1.20.1）；`MixinConnector` 必须在 modlauncher inject 阶段（不能放 `@Mod` 构造）。
- `DeferredRegister` 使用：1.20.1 基础 `DeferredRegister` + `RegistryObject`（无 `Items/Blocks` 便捷类）；注册表冻结后禁止注册。
- 注册项一致性：方块/物品/实体/音效/维度/配方序列化器注册 ID 唯一、`ResourceLocation` 命名空间正确。
- 实体类型：`clientTrackingRange`/`updateInterval`/`trackDeltas` 是否设置合理（影响跟踪与网络带宽）。
- 事件总线：`@EventBusSubscriber` 的 `Dist` 是否正确（CLIENT/DEDICATED_SERVER）、`modid` 正确；Forge 事件 vs Mod 事件（`FMLCommonSetupEvent` 等）挂载正确。
- 生命周期钩子：`onAddedToWorld`/`onRemovedFromWorld`/`setRemoved` 配对、`serverStopped` 清理静态状态。
- 级别：注册崩溃 → 灾难；ID 冲突/事件挂错 → 严重；命名 → 普通。

### 4.3 事件
- 事件类型选择：1.20.1 用 `TickEvent.LevelTickEvent`/`ServerTickEvent`、`PlayerEvent`、`LivingAttackEvent` 等；1.21.1 用 NeoForge 对应事件（`ServerTickEvent` 等），核对事件类路径与相位（`Phase.END`）。
- 事件处理器线程：必须在 Server 线程执行服务端逻辑；WorldGen 相关在异步线程需自带上下文（ThreadLocal）。
- 事件取消语义：`cancel` 后原逻辑是否仍执行（如 1.20.1 `LivingHurtEvent` 与 `actuallyHurt` 的关系——已知踩坑点，核对处理是否完整）。
- 监听器注册泄漏：静态监听器重复注册、未注销。
- 级别：相位/线程错误 → 严重；泄漏 → 性能/严重。

### 4.4 网络
- 通道注册：1.20.1 SimpleChannel 在构造期注册；1.21.1 `NetworkRegistry`/payload 注册；两侧 ID/方向（C2S/S2C）一致。
- 报文：编码/解码对称、`getMaxMessageSize`、包内数据校验（客户端传入的坐标/半径/档位/次数必须在服务端重新校验）。
- 处理线程：`NetworkEvent.Context` 的 `enqueueWork`/`setPacketHandled` 使用正确；服务端逻辑在 Server 线程执行。
- 频率/节流：玩家移动包、随机坐标请求、历史/坐标库包无滥用。
- 版本：通道版本号一致性（1.20.1 SimpleChannel 版本；1.21.1 payload 版本）。
- 级别：校验缺失（越权）→ 严重；编解码不对称 → 灾难；频率 → 性能。

### 4.5 实体
- 生命周期：`tick`/`tickServerLifecycle`（1.20.1）/`onAddedToWorld`/`onRemovedFromWorld` 配对；`discard`/`setRemoved` 后禁止访问 `level()`。
- 同步数据：`SynchedEntityData` 键定义一致、客户端/服务端初始值一致、只在需要时同步（`PHASE_TICKS` 稳定期不同步——核对 1.20.1/1.21.1 是否一致）。
- 跟踪链路：实体加入 → section 可见性 → startTracking → `ChunkMap.entityMap`；极端坐标（|区块|≥2^21）的 section 打包回绕问题（1.20.1 已修复，核对修复正确性；1.21.1 未修复，报告为对齐/严重问题并给出 1.20.1 修复方案）。
- 移动/传送：`moveTo` vs `changeDimension` 选择；同维度非玩家重建问题（1.20.1 已修复）；`xo/yo/zo` 同步；传送后冷却/出口锁设置；传送后位置包覆盖。
- 碰撞/刚性墙：`blocksBuilding`、`canBeCollidedWith`、`ServerPlayer.connection.teleport` 时机。
- NBT：`addAdditionalSaveData`/`readAdditionalSaveData` 对称（键一致、缺省值一致、UUID 字符串 vs int[] 一致）；跨维度/跨存档持久化。
- 乘客/骑乘：`getPassengersAndSelf`、骑乘时传送。
- 级别：跟踪失败/幽灵 → 严重；NBT 不对称 → 灾难（坏档）；性能热点 → 性能。

### 4.6 区块、世界与维度
- 区块票据：`ForgeChunkManager.forceChunk`（1.20.1）/`TicketController`（1.21.1）获取/释放配对；账本（PortalTicketLedger）孤儿清理；关闭/失败路径释放。
- 区块准备：异步准备完成前不扣费；失败回滚；`ChunkStatus` 推进正确（1.20.1 `ChunkStatusMixin` 失败降级 vs 1.21.1 `ChunkStepMixin`）。
- 世界边界：`WorldBorder` 检查、黄门绕过、`Level.MAX_LEVEL_SIZE` 硬限制、移动 clamp（1.20.1 `ServerGamePacketListenerImpl` mixin）。
- SectionPos 打包：22 位回绕（|坐标|≥33,554,432）；`getChunkKeyFromSectionKey`/`SectionPos.x/z` 符号扩展——核对两版本所有用到的地方（可见性、保存路径 `getAllChunksWithExistingSections`、AABB 查询、move 比较）。
- 维度挂载（外部存档）：`LevelStorageAccess` 数据读取、RegistryOps、维度资源键、写回。
- 级别：票据泄漏 → 性能/严重；坏档 → 灾难；边界绕过 → 严重。

### 4.7 方块与方块实体
- 方块实体注册与 tick、`getCapability`（1.20.1 ForgeCapabilities）/`getCapability`（1.21.1）、`BlockCapabilityCache` 使用。
- 菜单/DataSlot：FE 高低 16 位同步、客户端回显（`acceptServerSettings`）、菜单打开回填（1.20.1 `MenuOpenDataPayload`）。
- 方块破坏掉落：NBT 保留（发电机内部电量/燃料储备）、复制风险（掉落物 + 方块实体同时持有）。
- 红石模式、半径/能耗持久化。
- 级别：复制 → 严重；菜单同步不一致 → 严重；性能热点 → 性能。

### 4.8 物品、容器与配方
- 物品能力（FE/次数 NBT）、`AttachCapabilitiesEvent`（1.20.1）/Data Component（1.21.1 移植为 NBT——核对一致性）。
- 配方/进度/战利品：路径正确（1.20.1 复数目录）、JSON 格式（ItemPredicate 数组、NBT 成分）、产出数量、材料引用。
- 使用/交互路径：右键开界面、副手装填（10% 阈值服务端校验）、发射请求冷却。
- 工具提示：语言键/§ 参数内嵌颜色（1.20.1 的 `TranslatableContents` 拆分问题）。
- 级别：复制/未校验 → 严重；格式错误 → 灾难（资源加载失败）。

### 4.9 能力 / 附件
- 1.20.1：`IEnergyStorage` 实现线程、`getCapability` 非空、`AttachCapabilitiesEvent` 每栈挂接；1.21.1：Data Attachment（`EntityPortalData` 等）持久化与默认值。
- 客户端/服务端能力共享对象是否安全（能力实例跨线程）。
- 级别：共享可变对象跨线程 → 严重；缺省值不一致 → 严重。

### 4.10 渲染与客户端
- RenderType：1.20.1 旧式 `VertexConsumer`/`RenderStateShard` 子类访问；着色器/状态泄漏（开启状态未关闭）。
- 渲染线程：所有 GL 调用在 Render 线程；实体数据跨线程读取（`tickCount`、entityData）只读安全。
- 顶点缓冲：每帧分配（1536 容量 vs 96 三角形 × 3 顶点 = 288，核对容量）、`MultiBufferSource` 使用。
- 插值：`partialTick` 语义；极端坐标 `tickCount` 冻结导致的动画问题（已拍板不修，备查）。
- 屏幕：`init()` 回填、输入框校验、焦点管理。
- 级别：GL 线程错误 → T0/灾难；状态泄漏 → 严重；每帧分配 → 性能。

### 4.11 数据资源与本地化
- 语言文件 JSON 合法、键与代码引用一致（`lang.`/`format.`/`dimension.` 等）；`%s` 与 § 规则（1.20.1 动态值颜色内嵌参数）。
- 标签：1.20.1 `tags/blocks`、`tags/items` 复数目录；1.21.1 对应目录；`damage_type` 单数。
- 配方/进度/战利品加载自检（数量核对）。
- 级别：键缺失/格式错误 → 普通~严重（取决于是否静默失败）；标签错误 → 严重（挖不动类问题）。

### 4.12 线程与并发
- 静态可变状态：`PortalPairService.STATES` 等按服务器会话隔离、停服失效；跨线程访问（Server/WorldGen/Render）无同步。
- `ThreadLocal`（BTC 世界生成上下文）：进入/退出配对；异常路径残留（已知折中，备查）；异步线程（`CompletableFuture`）中正确使用。
- 集合：`ConcurrentHashMap`/`CopyOnWrite` 选择；迭代中修改（`removeIf`、`Set.copyOf` 快照）。
- Future：`exceptionally` 兜底、回调线程切换（`thenComposeAsync`）、主线程阻塞。
- 级别：竞态/可见性 → 严重；死锁 → 灾难；锁竞争 → 性能。

### 4.13 性能（专项）
- 空间索引：`portalIdsByChunk` 桶设计、`nearbyPortals` 只查扫掠盒覆盖桶；`indexedChunks` 的 AABB 规模（极端坐标 moveDelta clamp ±1024）。
- 每 tick 分配：`new ArrayList`/`LinkedHashSet` 热点、流创建、字符串拼接（`String.format` vs 拼接）。
- 实体查询：`getEntitiesOfClass` 范围、`forEachAccessibleNonEmptySection` 线性回退的触发频率（极端坐标）。
- 网络包节流：transmission 刷新每 5 tick 双方调用（核对是否重复发包）。
- 级别：按 §3.4。

### 4.14 安全与防作弊
- 服务端权威：发射/目标/关闭/坐标库/随机坐标/历史全部服务端校验；客户端仅请求。
- 距离/边界：Prototype 2000 格、发射器半径上限、世界边界、硬坐标限制；服务端重算。
- 冷却：开门 10 tick 冷却防连发；传送冷却。
- 校验遗漏（客户端可传任意值）：目标坐标、半径、档位、红石、次数、FE。
- 级别：越权 → 严重。

### 4.15 资源管理与持久化
- 票据/能力/流/`CompletableFuture` 释放；`close()` 配对；SavedData 台账。
- 存档 NBT：读/写对称；极端坐标保存路径（`getAllChunksWithExistingSections` 回绕问题——1.20.1/1.21.1 均存在，1.20.1 报告为遗留隐患，备查）。
- 掉落物 NBT 恢复（发电机）与复制。
- 级别：泄漏 → 性能；坏档 → 灾难。

### 4.16 Mixin 专项（BTC）
- 注入目标正确（方法名+描述符、混淆映射/refmap 覆盖）；`@Shadow` 字段/方法存在（编译期 AP 校验 + 运行期）。
- 注入语义等价：`@WrapMethod`→`@Inject` 改写是否等价（返回值处理、异常路径、ThreadLocal 残留）。
- 取消/短路正确性：`cancellable` + `ci.cancel()` 后原逻辑是否被跳过（`ChunkStatusMixin`/`ChunkStepMixin`/`PersistentEntitySectionManagerMixin`/`EntitySectionStorageMixin`/`MultiPlayerGameModeMixin` 等逐一核对）。
- 客户端/服务端共用 mixin 的 `Dist` 边界。
- 极端坐标修复（1.20.1 `EntitySectionStorageMixin#fixExtremeSectionVisibility`）：4 候选 key 算法正确性、与 1.21.1 缺失的差异（对齐问题，严重）。
- 级别：注入错误 → 灾难/严重；语义偏差 → 严重。

### 4.17 版本对齐专项（1.21.1 ↔ 1.20.1）
- 按模块逐文件 diff：portal/、network/、registry/、item/、block/、menu/、client/、history/、waypoint/、api/、util/、config/、BTC 全部 mixin 与 world/。
- 每处差异按 §3.6 判定（必要适配 / 豁免 / 对齐问题）。
- 1.20.1 独有逻辑（tickPortals、moveTo 修复、MenuOpenDataPayload 回填、RegistryOps、标签目录、语言 § 内嵌等）逐一确认必要性。
- 1.21.1 独有逻辑（若有）同样记录。
- 输出：对齐差异清单（含豁免与问题两类）。

---

## 5. 问题报告模板

每个问题按以下格式记录（输出为 Markdown 报告，按等级分节）：

```markdown
### [等级] 问题编号（如 [严重] S-012）
- **文件**：`相对路径:行号`（1.20.1 主模组 / 1.20.1 BTC / 1.21.1 主模组 / 1.21.1 BTC）
- **分类**：维度（见 §4.x）
- **描述**：现象 + 触发路径（何时、谁调用、什么条件下触发）
- **证据**：代码片段（含行号）/ 字节码 / 运行日志 / 权威信源引用
- **影响**：等级依据（对照 §3 判定要点）、影响面
- **修复方案**：具体到改哪个文件哪段代码；若涉及 1.21.1，注明"需用户批准后落地"
- **验证方式**：构建 / 运行 / 特定操作序列
- **状态**：待确认 / 待修复 / 已豁免
```

汇总表：`| 编号 | 等级 | 文件 | 一句话描述 | 修复难度 |`。

---

## 6. 审查流程

1. **准备**：确认本文件；复制到 1.21.1；与用户对齐 §7 颗粒度。
2. **逐库审查**：按 4.1→4.16 维度对 1.20.1 主模组、1.20.1 BTC、1.21.1 主模组、1.21.1 BTC 各走一遍。
3. **对齐审查**：4.17 逐文件 diff，产出差异清单（豁免 + 问题）。
4. **交叉核对**：同一逻辑在四库中行为是否一致；与 AGENTS.md 已知记录交叉（避免重复报告已解决项，但对"已记录未修"的遗留隐患仍报告并标注）。
5. **报告**：按 §5 输出分级报告（建议存 1.20.1 `docs/code-review/` 与 1.21.1 对应位置）。
6. **修复方案评审**：用户批准后按方案逐项修复（另行任务），修复后复审。

---

## 7. 待与用户对齐的颗粒度问题（开工前确认）

| # | 问题 | 选项（默认加粗） |
|---|---|---|
| Q1 | 审查范围是否含构建脚本与资源文件？ | **含**（Java 为主，构建/资源为辅）/ 仅 Java |
| Q2 | 对齐审查的 diff 深度？ | **逐文件人工核对**（以 1.21.1 为基准）/ 仅关键模块（portal/network/mixin） |
| Q3 | 报告存放位置与粒度？ | **1.20.1 与 1.21.1 各自 `docs/code-review/` 一份完整报告** / 四库四份 / 单份汇总 |
| Q4 | 已知未修隐患（保存路径回绕、步行跨边界 stopTracking、动画冻结 E5）如何处理？ | **报告为"已知遗留"并附修复方案，不重复展开** / 完整重新审查 |
| Q5 | 审查中发现的"疑似 1.21.1 独有 bug"是否也报告？ | **报告**（1.21.1 只读，修复需另行批准）/ 仅记录到 1.20.1 报告 |
| Q6 | 是否需要运行验证？ | **默认代码/字节码静态判定**；需运行验证的单独标注，由你决定 / 可启动游戏验证 |
| Q7 | 报告语言？ | **中文**（代码标识符保持原文） |
| Q8 | 1.20.1 修复方案是否可直接落地？ | **先报告，你逐项批准后再改** / 严重+灾难级可直接改（需你授权） |
