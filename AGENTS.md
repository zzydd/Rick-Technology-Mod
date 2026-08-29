# Rick Technology — Agent 项目记忆（Forge 1.20.1）

> 状态：`[当前权威]`
> 最近同步：2026-08-25
> 文档入口：[`docs/README.md`](docs/README.md)

本文件只保留未来 Agent 开始工作前必须快速掌握的事实、约束和当前状态，不承担完整架构、测试步骤或编年日志职责（历史见 `docs/DEVELOPMENT_HISTORY.md`）。执行重要设计、编码、资源制作、构建、调试或审查前，必须完整阅读本文件、`docs/README.md` 以及入口标出的相关权威文档。

用户可直接修改本文件。用户最新且经过技术对齐的明确决定优先；若本文件、详细文档、代码、测试结果或当前请求冲突，必须说明影响并交由用户决定，不得静默选边。

## 1. 项目身份

| 项目 | 当前值 |
|---|---|
| 展示名称 | Rick Technology / 瑞克科技 |
| 主 Mod ID / 包名 | `rick_technology` / `cn.zzydd.mcmod.rick_technology` |
| Minecraft / Forge | `1.20.1` / `47.4.22` |
| ForgeGradle / Gradle / Java | `[6.0,6.2)` / `8.8` / `17`（项目内 `.tools/jdk-17`） |
| 主模组版本 | `mod_version=1.0.1`（`gradle.properties`） |
| 作者 / 许可证 | ZZYDD / All Rights Reserved |

可选扩展 Rick Technology: Beyond the Curve（BTC）位于 `RickTechnology-BeyondTheCurve/`，Mod ID `rick_technology_btc`，包名 `cn.zzydd.mcmod.rick_technology_btc`，独立版本 `btc_mod_version=0.0.1`。BTC 强依赖主模组，主模组不得反向依赖 BTC。

项目是非商用《Rick and Morty》同人 Mod。模型、贴图、声音和文案采用原创或自行制作的近似表达，不直接分发影视原始资产。

## 2. 长期产品约束

- 视觉体验是核心产品内容。Prototype、Rick、Evil Morty 三把枪使用独立几何、贴图、轮廓和视角参数，不能共用模型换色。
- 传送门按确认设计共用正圆几何、旋涡纹理和动画，仅改变蓝、绿、金三种运行时颜色。
- 枪械与科技组件使用项目自有低分辨率像素贴图；原版方块纹理不得作为正式枪械表面。
- 不使用 GeckoLib。枪使用 Blockbench 与 Forge 标准烘焙模型管线（`forge:obj`）；传送门使用 `PortalEntity` 和专用渲染器。
- 第一版不引入自定义 Shader；优先保证普通渲染、双面显示和光影兼容。
- 未经用户批准，不引入新 Mod、Java/Python 库或其他外部依赖。

## 3. 当前玩法基线

### 3.1 传送枪与门

- 三把枪为 Prototype（蓝）、Rick（绿）、Evil Morty（黄）。每次成功开启一对双向门；每位玩家默认一对活动门，新门原子替换旧门。
- 默认最长开放 30 秒；关闭键可修改，默认 `X`，不要求继续手持枪。
- 门有效直径 3 格，发光外缘约 3.3 格；门面是不透明双面正圆。开启约 14 tick，关闭约 9 tick，正式 OGG 音效已接入。
- 入口命中方块时贴附命中面；未命中时按枪内配置开门距离（默认 5、上限 128）凭空生成。方向吸附到六个标准方向。
- 终端方向保存为垂直或水平。Prototype 只能同维度，默认最大距离 2,000 格；Rick 与 Evil Morty 默认允许跨维度。
- 完全封死时门正常显示并成为刚性不可穿越状态；准备/离门防回传状态允许穿过但不传送。
- 目标新区块串行异步准备 `FULL`：入口先展示并提示区块生成中；目标就绪后创建终端、原子扣费并启用。失败/超时关闭半门且不扣费；**准备失败会恢复仍存活的旧活动门映射**。
- 门存活期间只强加载端点所需最小区块集合，通常 1 个、跨区块边界时最多 4 个；关闭后立即释放。
- Prototype 资源充足但超限时爆炸、清空资源并造成 40 点基础伤害；是否破坏方块由配置控制。

### 3.2 资源、设备和玩家数据

- 服务端是坐标、维度、FE、传送液、扣费、伤害、票据、坐标点、历史和设备状态的唯一权威。
- ItemStack 状态使用 1.20.1 NBT（键见 `util/NbtKeys`）；FE 使用标准 `IEnergyStorage`（ForgeCapabilities）。
- 传送液是普通合成物品，不使用 Potion/酿造。副手持枪、主手持匹配液体右键装填；剩余次数大于 10% 时拒绝，否则消耗整瓶补满。
- 亚以太发射器阻止 Prototype/Rick；超以太发射器阻止全部枪。设备只登记已加载的自身，不强加载整个屏蔽区域。
- 发射器默认最大半径为 1,000 / 5,000 格（配置下限 8）；能耗 `standardPerTickFE × (radius/16)²`（EXPONENT，默认）或线性（MULTIPLE）。
- 以太晶体发电机拥有燃料槽、枪充电槽、FE 缓冲和对外输出；燃料与缓冲随方块物品保存。
- 坐标点和历史按玩家、服务器/存档保存。坐标点支持搜索、颜色、名称/时间/自定义排序和升降；历史最多可配置 10,000 条，网络每页 100 条、客户端滚动按需加载。
- 历史在门对成功创建并扣费后按 `pairId` 记录一次，不因反复穿越重复记录。
- 三个开门进度使用内部隐藏物品 `blue_portal_icon`、`green_portal_icon`、`yellow_portal_icon`，不加入创造页签且无配方。

### 3.3 当前默认安全配置

- `closingDamageMode=NORMAL`（用户 2026-08-24 拍板，原 MAX）：普通生物与非创造玩家会被夹断；`OFF` 禁用，`MAX` 也能杀死创造玩家。
- 黄色枪 `allowBypassesWorldBorder=true`（键名 `evilMortyBypassesWorldBorder` 语义）；Prototype `overloadBreaksBlocks=true`。
- 绿/金枪 `allowCrossDimension=true`，维度黑名单为空；BTC `allowCrossSaves=true`。
- 配置是服务端权威。GUI 提交超限值后应立即显示服务端实际夹取值。
- **Forge 1.20.1 配置按存档存放**于 `saves/<世界>/serverconfig/rick_technology-server.toml`；改配置须改对应存档且游戏完全退出后。完整配置键以 `ServerConfig.java` 为准。

## 4. 架构边界

- 主类只装配注册、配置和事件。客户端只处理按键、Screen、渲染、动画和展示缓存；每个游戏状态 C2S 请求都由服务器重新校验。
- `PortalPairService` 管理门对事务、索引、异步准备与关闭；`PortalPlacementService` 管入口定位；`PortalTeleportService` 管穿越与安全出口；`PortalEntity` 管端点生命周期；`PortalTicketLedger` 管持久票据台账；`ModNetworking`（SimpleChannel，15 报文，按方向注册）管网络。
- 活动门、端点索引和 pending 请求按 `MinecraftServer` 会话隔离。停服先使会话失效，旧异步回调不得进入新会话。
- FE、燃料等大整数经菜单同步时拆为高低两个 16 位 `DataSlot`，禁止直接放入单个原版容器属性包。
- 运行时索引保存实时端点引用；极端坐标不能依赖 `ServerLevel.getEntity(UUID)` 重新进入不可靠的实体区段索引。
- 主模组仅通过 `cn.zzydd.mcmod.rick_technology.api` 和客户端扩展钩子服务 BTC；主模组保持零 Mixin。
- 被新方案完全取代且无兼容职责的代码应删除，不保留死分支、旧枚举或空实现。

详细架构见 `docs/ARCHITECTURE.md`（[历史设计基线]）；1.20.1 与 1.21.1 迁移差异要点见 `docs/DEVELOPMENT_HISTORY.md`；BTC 专属架构见 `RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md`。

## 5. BTC 当前边界

- BTC 必须客户端和服务端同时安装。只为得到主模组黄色越界授权的实体解除边界外交互、移动和碰撞限制。
- 黄色授权可使用完整有符号 `int` 水平坐标范围；`2,147,483,000+` 只有红色 HUD 警告，不是人为禁区。
- `33,554,432` 起是实验性现代边境之地（1.20.1 用 1.21.1 相同的 `ImprovedNoise` 旧式晶格投影）；不承诺可玩性、结构/装饰/生物、第三方生成器兼容或末端坐标稳定性。
- 极远实体区段、区块跟踪、持久坐标和客户端光照有定向保护；目标是防卡死/坏档，不是修复距离现象。
- **生产注入约束（1.20.1 特有）**：Mixin 0.8.5 注解处理器不生成 @Shadow 成员 refmap 映射，BTC mixin 一律用 **@Accessor/@Invoker**（生产 srg 域才能解析）；mixin 编译 class 60；dev 运行需 refmap 回映射；MixinConnector manifest 注册。
- 紧急返回默认 `F4`，仅主手持枪有效；默认消耗 10 倍传送液、50 倍开门 FE（饱和计算），造成配置伤害并施加 5 分钟物品冷却。
- 外部存档仅用于集成服务器。候选来自同一实例 `saves`，版本和内容 Mod 集合必须兼容且无外部锁；源存档直接实时读写，不复制、不自动备份。
- 多个外部存档可并发挂载；同源准备共享任务（30 秒超时释放）。有玩家或活动门引用时保持挂载，引用归零后保存释放。
- 外部同 UUID 背包默认键 `O`。单人主玩家同步 `level.dat/Data/Player` 与 `playerdata/<UUID>.dat`；无数据时打开空界面，未修改不写回。

BTC 是危险实验扩展。极远坐标和跨存档测试只能使用可丢弃或由用户自行备份的存档。

## 6. 工具、协作和文档规则

- 默认中文沟通；保留用户已有和无关修改。授权不扩展到顺手重构、依赖升级、发布或远程操作。
- 发现范围外缺陷时只报告证据、影响和建议，等待用户决定，不静默修复。
- **版本协作总则**：新功能先在 1.21.1 工程完成（`D:\MinecraftDev\RickPortalTechnology`，NeoForge，**只读**），再按 1.21.1 等价重构到本工程；本工程默认工作版本；移植/重构只改不兼容用法，保持逻辑/架构/实现严格对齐；确实无等价 API 时才允许换等价实现且须先经用户确认。
- **工具链**：必须使用项目 `gradlew.bat`（`GRADLE_USER_HOME` 重定向 `.gradle-home/`、`org.gradle.java.home` 指向 `.tools/jdk-17`）；IDE 需手动把 Gradle home 指向 `.gradle-home`、JVM 指向 `.tools/jdk-17`；**切勿混用系统 Gradle/Java21**（两套 daemon 与缓存互相冲突，曾导致类路径损坏）。
- **1.20.1 产物 jar 必须用真实游戏 Forge 版本验证**（用户环境 47.4.13，与 dev 47.4.22 存在 Forge patch 差异，如 `MapColor.DEEPSLATE`）。
- **GUI/输入操作与人在回路**：游戏 GUI 操作（点击按钮、选存档、进世界、打开界面等）一律由用户执行；代理无视觉能力，不写脚本模拟鼠标/键盘。能用命令完成的事优先用命令（quickPlay 启动参数、RCON）。
- **本项目必须使用本地 Git 记录授权修改**：工作前检查状态，验证后只提交本任务涉及的文件或 hunk，并在提交正文记录 Agent、模型、变更摘要和验证结果。不得把构建产物、运行世界、测试客户端/服务端或日志纳入版本库。不访问 Git 远端。
- 不安装全局 Python 包。Python 只能使用项目 `.venv-tools/`。
- 不擅自发布、上传、创建远程仓库、访问 Git 远端或修改机器级环境。
- **文档规则**：当前事实写入本文件或 `docs/PROJECT_STATUS.md`；详细设计写入对应架构/设计文档；关键历史写入 `docs/DEVELOPMENT_HISTORY.md`，不要继续在本文件堆编年日志。文档导航见 `docs/README.md`。
- **自动化代码测试规范（2026-08-24 用户要求）**：模组源代码（`src/main/java`）在测试时**只读**；自动化测试一律放在独立目录（`自动化代码测试/`），不得为测试修改生产代码；一键测试脚本 UTF-8 + `chcp 65001`；自动化测试通过**不等于**功能验收——功能验收以「测试任务/」人工清单 + 游戏内实测为准。

## 7. 构建、测试与当前状态

- 使用 Gradle Wrapper。Java 变更至少运行 `gradlew.bat compileJava`；完整功能或资源交付默认运行主模组与 BTC 的 `build`。
- 编译不等于运行验证。渲染、Mixin、GUI、多人、专服、持久化、声音和极端坐标必须取得对应证据（Mixin 变更必须真实启动 runClient/runServer 或游戏验证）。
- 正式人工验收使用 `测试任务/Rick Technology 完整测试v1/` 的统一测试面板（22 组 321 项）记录结果；旧 Phase Markdown 只作历史/专项参考。
- 当前处于发布前测试与修复阶段。主模组核心闭环、配置、坐标点、历史、进度、能源设备、矿物和世界生成均已实现；BTC 功能已实现但属于高风险实验。
- 2026-08-25：主模组与 BTC 完整构建通过；游戏 mods（Forge 47.4.13）可正常启动（@Accessor/@Invoker 注入修复 + MapColor 修复后）。新增 3 个内部图标物品、3 个成就图标、主/BTC 模组 logo（绿色/金色传送门）。
- 2026-08-29：对齐 1.21.1 区块准备重构——临时票据驱动 `ChunkPreparation`（ModChunkTickets 补 acquire/releasePreparationTickets、60s 超时、关闭/停服幂等取消）替代 `prepareChunksSequentially`；目标缺失区块改用 `getChunkNow` 探测；补 Rick 枪外部源维度守卫（`PortalPairService.open` + `ModNetworking.fire` + zh/en 键）；随机 y 对齐 `randomInclusive`。`gradlew.bat build` 通过，jar 已装入游戏 mods（git `2155245`，详见 DEVELOPMENT_HISTORY）。
- 下一优先级：用统一测试面板完成主模组 1.0.1 与 BTC 0.0.1 的单人、专服、双客户端、保存重载和高风险回归（重点：历史分页、发射器/发电机极端配置、随机坐标极端范围、BTC 跨存档并发、F4、外部背包），再按证据修复发布阻断问题。
