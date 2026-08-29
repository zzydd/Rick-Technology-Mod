# Rick Technology — 当前架构说明

> 进度树的权威设计、内部 ID 与服务端触发规则见 `docs/ADVANCEMENTS.md`。

状态：`[当前权威]`；已按 2026-08-25 代码与项目决策同步  
目标：Minecraft 1.21.1、NeoForge 21.1.x、Java 21  
当前阶段：核心功能已实现，处于发布前回归、风险收束与文档同步阶段。

> BTC 极远地形稳定性：服务器始终尊重用户配置的视距与模拟距离，不在跨越边境阈值时主动卸载或重发区块。若服务端 tick 连续停顿超过 10 秒，BTC 看门狗会记录主线程调用栈供后续精确定位。

## 1. 已确定的项目身份

- 展示名称：`Rick Technology`
- Mod ID / 资源命名空间：`rick_technology`
- Java 版本：21
- Minecraft 版本：1.21.1
- NeoForge：21.1.244
- ModDevGradle：2.0.143
- Gradle Wrapper：9.2.1
- 当前测试版本：`1.0.1`；测试完成后的正式发布目标：`1.1.0`
- Java 基础包：`cn.zzydd.mcmod.rick_technology`
- 主类：`RickPortalTechnology`
- 许可证：`All Rights Reserved`

`rick_technology` 符合小写、无空格、稳定且容易识别的原则。资源 ID 一旦进入存档后不应随意修改。

Java 代码统一放在 `cn.zzydd.mcmod.rick_technology` 下。包名与资源命名空间彼此独立，因此 Java 包保留用户指定的下划线，而注册 ID 继续使用 `rick_technology`。

项目保持非商用同人 Mod 定位，并保留 Rick、Evil Morty 等名称。模型、贴图、声音和文案仍采用原创内容，不直接提取影视素材。

## 2. 总体架构

采用“注册层、领域层、表现层”分离：

```text
NeoForge 注册与事件
        ↓
物品 / 菜单 / 实体入口
        ↓
PortalGunService（统一业务入口）
        ↓
校验 → 目标区块准备 → 干扰检查 → 原子扣费 → 创建成对传送门
        ↓
PortalEntity + PortalRenderer
```

核心约束：

- 客户端只负责输入、界面、动画和渲染，不能决定是否成功传送或扣除资源。
- 服务器是坐标、维度、FE、燃料、屏蔽范围和传送结果的唯一权威。
- 三把枪共享稳定的业务逻辑，不复制三套传送代码。
- 三把枪的 Blockbench 模型、贴图、发光材质和第一人称调校完全独立。
- 传送门不是方块，不依赖方块状态；使用实体和专用渲染器。
- 第一版不编写自定义着色器，先用透明、叠加、发光层和粒子获得可靠的跨显卡表现。
- 每次成功开启的是一对双向端点；任一端关闭时，另一端同步关闭。
- 不依赖 GeckoLib；枪使用 NeoForge 标准烘焙模型管线，传送门动画由自定义实体渲染器完成。

## 3. 代码组织基线

下列结构表达职责分层。实际包结构已按实现规模合并为 `portal`、`block/entity`、`history`、`waypoint` 等目录；未来维护应遵循职责边界，而不是机械创建尚不存在的建议包。

```text
RickPortalTechnology/
├─ art/
│  └─ blockbench/                         # 可编辑源文件，不打进运行时资源
│     ├─ prototype_portal_gun.bbmodel
│     ├─ rick_portal_gun.bbmodel
│     └─ evil_morty_portal_gun.bbmodel
├─ docs/
│  └─ ARCHITECTURE.md
├─ src/
│  ├─ main/
│  │  ├─ java/cn/zzydd/mcmod/rick_technology/
│  │  │  ├─ RickPortalTechnology.java     # 只负责装配，不放业务逻辑
│  │  │  ├─ registry/
│  │  │  ├─ component/
│  │  │  ├─ item/
│  │  │  │  ├─ gun/
│  │  │  │  └─ energy/
│  │  │  ├─ block/
│  │  │  ├─ blockentity/
│  │  │  ├─ menu/
│  │  │  ├─ network/
│  │  │  │  ├─ payload/
│  │  │  │  └─ handler/
│  │  │  ├─ portal/
│  │  │  │  ├─ entity/
│  │  │  │  ├─ service/
│  │  │  │  └─ interference/
│  │  │  ├─ config/
│  │  │  ├─ event/
│  │  │  ├─ client/
│  │  │  │  ├─ input/
│  │  │  │  ├─ model/
│  │  │  │  ├─ renderer/
│  │  │  │  ├─ screen/
│  │  │  │  └─ particle/
│  │  │  └─ datagen/
│  │  └─ resources/
│  │     ├─ META-INF/neoforge.mods.toml
│  │     ├─ assets/rick_technology/
│  │     │  ├─ models/item/
│  │     │  ├─ particles/
│  │     │  ├─ sounds/
│  │     │  ├─ textures/gui/
│  │     │  ├─ textures/item/
│  │     │  ├─ textures/particle/
│  │     │  ├─ lang/en_us.json
│  │     │  ├─ lang/zh_cn.json
│  │     │  └─ sounds.json
│  │     └─ data/rick_technology/
│  │        ├─ advancement/
│  │        ├─ damage_type/
│  │        ├─ loot_table/
│  │        ├─ recipe/
│  │        └─ tags/
│  ├─ generated/resources/                 # 数据生成输出
│  └─ test/                                # 可测试的纯逻辑与编解码测试
└─ build.gradle / settings.gradle / gradle.properties
```

不要创建 `common`、`server`、`client` 三个 Gradle 子模块。本项目规模下保持单模块，在 Java 包层面隔离客户端代码更易维护。

## 4. 注册系统设计

主类只完成以下装配：

1. 获取 Mod Event Bus。
2. 调用各 `Mod*` 注册类的 `register`。
3. 注册公共事件和配置。
4. 不引用任何客户端类。

当前注册职责：

| 类 | 注册内容 |
|---|---|
| `ModItems` | 材料、瓶装传送液、三把枪 |
| `ModBlocks` | 亚以太发射器 |
| `ModBlockEntities` | 发射器方块实体 |
| `ModEntityTypes` | `portal` 实体 |
| `ModDataComponents` | 枪的能源、燃料和目标数据 |
| `ModAttachments` | 实体传送冷却等临时/持久数据 |
| `ModDamageTypes` | `portal_severance` 伤害类型的资源键与辅助方法 |
| `ModMenuTypes` | 传送枪控制界面、发射器界面 |
| `ModParticleTypes` | 门缘、电弧、火花等粒子 |
| `ModSoundEvents` | 充能、开门、关门、拒绝、GUI 声音 |
| `ModCreativeTabs` | 本 Mod 的创造模式页签 |

非注册表事件分开处理：

- `ModCapabilities`：在能力注册事件中为三把枪公开物品 FE 能力，为发射器公开方块 FE 能力。
- `ModPayloads`：注册 C2S / S2C 自定义载荷和编解码器。
- `ModChunkTickets`：注册传送门专用 `TicketController`，管理端点区块加载与释放。
- `CommonEvents`：服务器侧交互和生命周期事件。
- `ClientModEvents`：Screen、实体渲染器、物品渲染扩展、粒子 Provider。
- `ClientGameEvents`：左键发射、关闭传送门按键和客户端表现事件。

所有注册表对象使用 `DeferredRegister` / `DeferredHolder`，不在构造函数里访问尚未完成注册的对象。

## 5. 物品与数据架构

### 5.1 物品 ID

材料与组件：

- `aether`
- `sub_aether`
- `energy_converter`
- `quantum_locator_chip`
- `space_stabilizer`
- `portal_core`
- `blue_portal_reagent`
- `green_portal_reagent`
- `yellow_portal_reagent`

传送枪：

- `prototype_portal_gun`：空间传送枪 / 蓝色原型枪
- `rick_portal_gun`
- `evil_morty_portal_gun`

方块：

- `sub_aether_emitter`

实体：

- `portal`

### 5.2 共享逻辑、独立美术

三把枪都使用一个 `PortalGunItem` 类，构造时传入不可变的 `PortalGunTier`。Tier 只描述能力，不负责渲染：

| Tier | FE 容量 | 开门消耗 | 燃料容量 | 跨维度 | 最大距离 | 绕过屏蔽 |
|---|---:|---:|---:|---|---:|---|
| Prototype | 10,000 | 1,000 | 10 | 否 | 2,000 | 否 |
| Rick | 500,000 | 500 | 100 | 是 | 配置项 | 否 |
| Evil Morty | 1,000,000 | 1,500 | 150 | 是 | 配置项 | 是 |

数值最终由服务端配置提供，表中数值作为默认值。这样平衡调整不需要修改物品代码。

### 5.3 ItemStack 数据组件

Minecraft 1.21.1 应使用数据组件保存物品状态，不把所有数据塞进自定义 NBT：

- `energy`：非负整数，不超过该枪容量。
- `portal_fluid`：非负整数，不超过该枪可用次数容量。
- `target_x`、`target_y`、`target_z`、`target_dimension`：目标维度 ID 与方块坐标。

默认状态：

- `energy = 0`
- `portal_fluid = 0`
- 目标维度不存在时视为未设置

每个数据组件同时提供磁盘 `Codec` 和网络 `StreamCodec`，保证存档与物品同步一致。

### 5.4 FE 能力

为三把枪注册 `Capabilities.EnergyStorage.ITEM`：

- 能量实现直接读写 `energy` 数据组件。
- 对外允许充入 FE。
- 默认禁止对外抽取，避免传送枪被当作移动电池。
- 容量和接收速率来自 Tier / 服务端配置。
- 任何写入都进行 `0..capacity` 夹取。

这能让 Flux Networks、Mekanism、Thermal、Powah 等通过标准 FE 物品能力识别传送枪，不需要逐个模组写兼容代码。

### 5.5 传送液装填

装填不经过 GUI 槽位：玩家副手持枪、主手持对应颜色的传送液并右键传送液。

- 剩余次数大于容量 `10%` 时服务器拒绝。
- 剩余次数小于等于容量 `10%` 时，服务器消耗完整一瓶并直接补满。
- 非创造模式返还玻璃瓶。
- 型号匹配、阈值、扣除与返还全在逻辑服务器执行。

这是第一版最清晰的规则。以后如需允许部分补充，可以再把传送液改造成带剩余量的数据组件容器。

## 6. 传送液合成方案

完整的九宫格配方、瓶装传送液合成和传送枪能源数值见 [`RECIPES_AND_ENERGY.md`](RECIPES_AND_ENERGY.md)。该文档来自用户原始设计稿并包含后续确认；若与本节早期摘要冲突，以该文档为准。

不使用原版 Potion 与酿造系统。三种传送液直接作为普通物品通过无序合成获得，且每个配方都包含玻璃瓶；绿液以蓝液为材料，黄液以绿液为材料。精确材料见 [`RECIPES_AND_ENERGY.md`](RECIPES_AND_ENERGY.md)。

## 7. GUI 架构

### 7.1 类型

- 后端：`PortalGunMenu extends AbstractContainerMenu`
- 前端：`PortalGunScreen extends AbstractContainerScreen<PortalGunMenu>`
- 打开方式：主手或副手右键，在逻辑服务器调用 `openMenu`。

菜单打开数据包含：

- 打开时使用的 Hand / 物品栏位置。
- 当前目标坐标、维度和出口朝向。
- 服务器允许选择的维度 ID 列表。

菜单有效性检查：玩家仍持有同一类型的传送枪；物品被移走或替换后自动关闭，避免修改错误物品。

### 7.2 界面布局

第一版建议 220 × 180 像素，比原版箱子界面更宽：

- 顶部：`Portal Control System` 和枪型标识。
- 左侧：维度下拉框、X/Y/Z 数字输入、出口朝向、使用当前位置按钮。
- 右侧：FE 条、燃料条、状态灯和屏蔽状态。
- 底部：确认按钮；传送液通过双持右键方式装填。
- 错误在界面内显示，不只发聊天消息。

FE 和燃料通过 Menu 的整数同步槽持续更新。坐标和维度在打开时同步，并在保存后由服务器回传确认值。

### 7.3 网络载荷

只定义小而明确的消息：

- `SetPortalTargetPayload`（C2S）：保存维度和坐标。
- `OpenPortalPayload`（C2S）：从 GUI 请求开门。
- `FirePortalPayload`（C2S）：左键请求在准星命中点开门。
- `ClosePortalPayload`（C2S）：立即关闭玩家拥有的活动传送门对。
- `PortalActionResultPayload`（S2C）：成功或可本地化的失败原因。

处理顺序统一为：确认发送者 → 确认手中枪 → 校验输入 → 调用服务 → 回传结果。客户端发送的 FE、燃料、距离、权限判断一律不可信。

### 7.4 左键输入

Minecraft 没有简单的“物品左键使用”入口覆盖所有命中情况，因此由客户端输入路由统一处理空气、方块和实体左键：

- 只有手持传送枪时拦截攻击键。
- 每次按下只发送一次请求，避免按住时每 tick 发包。
- 服务器重新进行射线检测和全部资源校验。
- 持枪时左键不再挖掘或近战攻击，这是明确的物品交互规则。

### 7.5 主动关闭按键

- 注册可在控制设置中修改的关闭按键，默认使用 `X`。
- 按下后发送一次 `ClosePortalPayload`；服务器只关闭发送者拥有的活动传送门对。
- 不要求玩家仍手持传送枪，避免紧急情况下无法关门。
- 主动关闭和达到最长开放时间使用完全相同的 CLOSING 流程、声音和伤害判定。

### 7.6 坐标点排序、随机坐标与传送历史

- 坐标点内容、自定义顺序、当前排序模式与升降序偏好都保存在玩家服务端持久数据中，继续按当前服务器/存档隔离。支持自定义、名称和创建时间三种模式；名称/时间排序只改变展示，不覆盖自定义顺序。
- 新建坐标点插入自定义顺序顶部。只有处于自定义排序且搜索框为空时，上移/下移按钮才可用，移动请求由服务端按隐藏 UUID 校验并保存。
- 传送枪设置界面按 `R` 只向服务端请求一个候选坐标并回填输入框，不直接修改物品。服务端依据当前选中维度生成合法高度和世界边界内的位置；Prototype 额外限制为当前维度及玩家 2,000 格范围内。玩家仍须点击确认才写入枪的数据组件。
- 随机坐标与确认坐标均注册为正式客户端按键绑定，默认分别为 `R` 与 `Enter`，可在 Minecraft 控制设置中修改。传送枪界面按当前绑定匹配输入，随机坐标提示动态显示实际键位。
- 传送历史在门对完成创建、扣费成功之后记录，而不是在发射请求或穿越时记录。同一 pairId 仅有一条记录，保存两个端点、方向、样式和创建时间；服务端上限由 `maxPortalHistoryPerPlayer` 配置（1～10,000，默认 100）决定。历史与坐标点一样属于玩家私人服务端数据，死亡克隆时保留。
- 历史列表采用每页 100 条的按需传输：客户端滚动到已加载列表底部时请求下一页，服务端只返回对应切片及权威总数，避免把最多 10,000 条记录塞进单个网络包。
- 历史列表只显示门型色块和 `yyyy-MM-dd HH:mm:ss` 创建时间，避免在列表行中堆叠坐标与维度；只读详情页集中展示门型、创建时间及起点/终点的维度、XYZ 和方向。列表操作区整体靠左，依次提供详情、起点回填、终点回填和删除。
- 历史界面可分别把起点或终点回填到传送枪设置界面，回填后仍须点击主界面确认；同时提供单条删除和清空操作，所有写操作由服务端验证当前仍打开对应传送枪菜单。

## 8. Portal Entity 架构

只注册一个 `PortalEntity`，不是按颜色或入口/出口注册不同实体。每次开启创建两个通过 `pairId` 关联的端点：

- `style`：BLUE / GREEN / YELLOW。
- `phase`：OPENING / STABLE / CLOSING。
- `ownerUuid`。
- `pairId`、`endpoint`（A / B）及另一端的维度和实体 UUID。
- 表面朝向、开启进度、剩余寿命。
- 用于触碰检测的薄型包围盒。

生命周期：

1. 服务器校验枪、目标维度、坐标、距离和屏蔽范围。
2. 为目标端申请临时区块票据；优先异步准备目标区块，避免在服务器主线程同步生成远处新区块造成明显卡顿。
3. 入口使用服务端五格射线：命中方块时贴在命中面中心，否则在视线前方五格凭空生成；法线吸附到六个标准方向。终端位于 GUI 保存的目标坐标，方向由枪内“水平/垂直”设置决定，默认垂直。
4. 两端都准备成功后原子扣除 FE 与燃料，再同时创建 A / B 两个 Portal Entity。
5. 两端进入 OPENING，播放声音和粒子，暂不允许通过。
6. 两端到达 STABLE 后均可检测穿越，因此天然双向。
7. 穿越时把实体移动到配对端点前方，旋转视角和速度，并增加短暂 portal cooldown，防止立即弹回。
8. 主动关闭或达到服务端允许的最长开放时间时，两端以同一服务器时间进入 CLOSING。
9. 关闭动画结束后移除两端，并立即释放所有区块票据。

默认规则是每位玩家只能拥有一对活动传送门；开启新门会关闭旧门。默认最长开放时间为 30 秒，配置文件只能调整这个上限，玩家随时可以通过按键提前关闭。

`PortalTeleportService` 独立处理玩家和普通实体的同维度/跨维度移动；Renderer 不包含任何传送逻辑。两端都进入 STABLE 后，每 5 tick 检查两端门外是否至少存在一格无方块碰撞空间；两端条件均满足才同步设置 `transmissionEnabled=true`。完全封死时门体、区块票据和刚性墙继续存在。

实体完成服务器 tick 后，以其上一位置到当前位置的扫掠线段检测是否穿过门平面，并在有效圆形范围内才触发。源门和目标门各建立局部正交基，把实体的门面相对位置、视线方向和速度转换到出口坐标系。出口根据实体实际包围盒在圆面内搜索安全位置，并校验世界边界、构建高度与方块碰撞；找不到安全位置时该实体被刚性墙挡回。玩家、生物与掉落物支持同维度和跨维度，乘客/载具组合第一版暂不穿越。

实际移动统一使用 Minecraft 1.21.1 `DimensionTransition`，清除摔落距离并保持转换后的速度和视角。防回传由服务端追踪实体是否已离开目标门面：实体尚与门面重叠时可穿过但不再次传送，离开后恢复正常触发。正式音效由服务端在实际端点广播：开门和穿越各从两个 OGG 变体中随机选择，关门使用单一 OGG；跨维度穿越会分别在入口和出口播放，使两侧玩家都能听到对应反馈。

目标区块通过 NeoForge `TicketController` 在传送门存活期内强制加载。两个端点分别持有覆盖门面与出口缓冲区的最小区块集合（通常 1 个，跨区块边界时最多 4 个），因此玩家跨维度离开后仍可从另一端返回。门从存档恢复后的首次服务端 tick 会重新校验并修复票据；进入关闭动画时立即释放，不永久强加载，不在门关闭后保留票据。服务端配置还应限制每位玩家和全服可同时存在的传送门对数量，防止区块加载被滥用。

### 8.1 关闭夹断伤害

传送是瞬时的，游戏中不存在持续数秒的“半个身体已经到另一边”状态。因此“被夹在中间”定义为：关闭流程开始的服务器 tick 内，Living Entity 的包围盒与任一传送门平面相交。

- 对相交的玩家和生物施加自定义 `portal_severance` 致命伤害。
- 服务端配置 `portalClosingDamageMode` 默认为 `NORMAL`：`OFF` 禁用夹断伤害，`NORMAL` 只夹断普通生物与生存玩家，`MAX` 夹断所有门面相交的生物，包括创造玩家。关门动画与音效不受该配置影响。
- 服务端配置 `evilMortyBypassesWorldBorder` 默认为 `true`；关闭后 Evil Morty 黄色枪与其他型号一样遵守运行时世界边界，且不会获得边界外伤害豁免。
- `prototypeOverloadBreaksBlocks` 默认为 `true`，可单独禁止 Prototype 超限爆炸破坏方块而保留爆炸表现、资源清空和 40 点基础伤害。
- Rick 与 Evil Morty 枪各自的 `allowCrossDimension` 默认为 `true`；`portalDimensionBlacklist` 默认为空。关闭某枪型跨维开关时仍允许同维传送；黑名单维度禁止作为任一端点。
- 亚以太/超以太发射器的 `maxRadius` 默认分别为 `1000` / `5000`，配置允许范围分别为 `8..5000` / `8..10000`。
- 菜单中的 FE、燃料储量和瞬时能耗等完整整数必须拆分为高低两个 16 位 `DataSlot` 同步，客户端按无符号低位/高位重组；不得直接把超过 `32767` 的值交给单个原版容器属性包。
- 传送门活动门对、端点与异步准备请求按 `MinecraftServer` 实例隔离；服务器停止时先使会话失效并清空索引，旧会话异步回调不得进入新会话。
- 黄色门的世界边界伤害豁免绑定到实际抵达的目标维度。实体进入其他维度、回到边界内或服务器关闭越界功能时立即失效，不使用无上下文的永久布尔授权。
- 该伤害绕过护甲、抗性、附魔减伤和不死图腾，保证符合“被空间切断”的设定。
- 玩家使用专用死亡消息：`%1$s 被闭合的传送门切断了`；若可归因于关闭者，则使用 `%1$s 被 %2$s 关闭的传送门切断了`。英文提供对应本地化文本。
- 掉落物等非生物实体不触发死亡消息；第一版直接让它们留在原侧。
- 自动超时、按键关闭和新门替换旧门都执行同一判定，规则保持一致。

原型枪额外校验：目标维度必须等于当前维度，且源点到目标点不超过 2,000 格。

### 屏蔽设备

`SubAetherEmitterBlockEntity` 保存 FE、范围、启用状态和红石控制模式。`SubAetherInterference` 维护按维度隔离的已加载发射器索引，并参与开门校验：

- 普通枪命中任意启用范围时拒绝开门。
- Evil Morty Tier 直接绕过。
- 第一版可维护每个维度的已加载发射器索引，避免每次发射扫描整个世界。
- 范围变化时更新索引；区块卸载时移除索引项。
- 红石控制提供忽略红石、高电平启用、低电平启用三档；选择由 GUI 发往服务端，保存在方块实体 NBT 中，只有模式条件满足且 FE 足够时发射器才处于启用状态并消耗能量。
- 发射器处于启用状态时持续检查范围内已有端点；Prototype 或 Rick 的任一端点进入范围便关闭整对传送门。Evil Morty 仍绕过该检查。

## 9. 渲染与动画技术选择

### 9.1 传送枪：Blockbench + NeoForge 烘焙模型

不使用 GeckoLib，也不为枪实现骨骼动画。优先使用 Blockbench 制作低多边形模型，导出 OBJ / MTL，并通过 NeoForge 1.21.1 内置的 `neoforge:obj` 模型加载器进入标准 `BakedModel` 渲染管线：

- 无额外前置模组。
- OBJ 支持比原版方块 JSON 更自由的低多边形轮廓。
- 最终仍是标准烘焙模型，比完全自定义物品渲染器更容易与光影兼容。
- OBJ Loader 支持 emissive ambient；发光材质保持克制，并在常用光影环境中实际验证。
- 不使用 `BlockEntityWithoutLevelRenderer` 作为默认方案，只有标准模型无法满足某个明确效果时才重新评估。

枪本体保持静态精模。开火反馈使用声音、枪口粒子、短促的手部摆动和 HUD 状态变化；视觉开发重心放在传送门的流畅开关动画。

### 9.2 三把枪的模型规范

共同技术标准：

- Blockbench 保存 `.bbmodel` 源文件，运行时导出 `.obj`、`.mtl` 和 PNG。
- 模型单位：16 像素约等于一方块，允许枪体超出 16 × 16 × 16。
- 每把枪独立 `.bbmodel`、`.obj`、`.mtl` 和主贴图，不共享几何文件。
- 主贴图起步使用 64 × 64；只有确实出现像素密度不足时才升到 128 × 128。
- 坚持整数像素、清晰明暗面和有限色板，避免写实 PBR 枪械质感。
- 枪械表面以单一纯色贴图为默认基线，由几何与游戏光照塑造明暗；未经用户明确要求，不添加噪点、面板线、波纹、旋涡或其他程序化纹样。
- 核心发光由独立 OBJ 材质组控制，不把所有高饱和颜色都设为全亮。
- OBJ 的每个封闭部件必须统一使用朝外绕序；验收前除索引与面边数检查外，还必须使用开启背面剔除的预览检查侧面、斜视和正面。双面预览不能作为几何完整性的依据。

Blockbench 分组保持语义一致，便于导出材质和后续维护，但几何不共用：

```text
root
├─ body
├─ grip
├─ barrel
├─ core
├─ emitter
├─ casing_details
└─ glow_parts
```

独立轮廓要求：

- Prototype：厚重直线轮廓、外露导线、螺栓、非对称部件、蓝色小型核心。
- Rick：完整银白外壳、与机身一体的银白短握把、流线但仍有 Minecraft 折面、内嵌绿色核心、紧凑精密。
- Evil Morty：宽大的金色梯形枪口框、深凹暗色发射腔、中央黄色灯球、侧面蓝色状态灯、后倾橙黄能量管、长条双脊枪身与短握把；整体比 Rick 型更厚重，但保持动画原型的简洁表面。

第一人称、第三人称、地面掉落和 GUI 四种视角分别校准；不能只以 GUI 预览好看为准。需要时使用 NeoForge `separate_transforms` 为特定视角选择独立的包装模型。第一人称测试重点是枪口不穿过屏幕、右手不遮住核心。

资源命名示例：

```text
art/blockbench/prototype_portal_gun.bbmodel
assets/rick_technology/models/item/prototype_portal_gun.obj
assets/rick_technology/models/item/prototype_portal_gun.mtl
assets/rick_technology/models/item/prototype_portal_gun.json
assets/rick_technology/textures/item/prototype_portal_gun.png
```

Rick 与 Evil Morty 使用相同目录规则，但不引用 Prototype 的模型或贴图。

### 9.3 材料与科技组件的物品美术

- 基础材料与三种瓶装传送液使用清晰的 `16 × 16` 平面像素图标，保持有限色板、完整轮廓和纯色块，不添加随机噪点或原版方块纹理。
- 以太晶体与亚以太晶体必须使用完全相同的轮廓和高光布局；亚以太仅通过更深、更暗的紫色系与以太晶体区分。
- 能量转换器、量子定位芯片、空间稳定器和传送核心使用简洁的小型 OBJ 模型；高级感由外框、核心和触点等几何层级表达，而不是依赖繁复表面纹理。
- 组件材质继续遵循纯色基准，发光只用于中心能量部件，并保持克制。

### 9.4 传送门表现

`PortalRenderer` 使用按实体六向法线放置的程序化正圆网格。门的有效通行直径为 3 格，外缘约 3.3 格；透视观察时自然呈现椭圆。黑色不透明 Cutout 层负责透明裁切和写入深度；最终颜色由自建渲染类型覆盖，它复用完全不读取法线的原版 Eyes Shader，并配置普通 Alpha 混合、双面、仅写颜色。颜色层同尺寸、同 UV，在深度底层沿法线 `+0.0005` 与 `-0.0005` 格各放一张，使正反面均显示相同颜色；不得放大、加白或模糊。门面不使用闪电状高光或边缘闪烁粒子。Portal Entity 的 phase 和客户端连续 age 驱动缩放与旋转。三种 Style 严格共用几何、纹理和动画模板，只把基础色替换为青蓝、绿色或金黄色。开启约 0.7 秒，关闭约 0.45 秒，稳定态不实时显示另一端世界。

生成空间不作为开门前置条件：传送门可与周围方块视觉重叠，不清除也不替换方块。后续传送阶段只要端点一侧存在至少一格可用空间就允许尝试安全落点；完全封死时保留门体和区块票据，但拒绝实体穿越。

门实体保存服务端权威的 `transmissionEnabled` 状态。禁用时门自身的薄型 AABB 成为刚性实体墙：在其他实体完成移动 tick 后使用通用最小位移算法解算重叠并清除碰撞轴速度，水平与垂直门不分支处理；启用时由 `PortalTeleportService` 接管穿越。

## 10. 服务边界

避免把全部逻辑写进 `PortalGunItem` 或 `PortalEntity`：

| 当前类/模块 | 职责 |
|---|---|
| `PortalGunItem` + `ModNetworking` | 物品入口、GUI 请求和服务端边界校验 |
| `PortalPairService` | 枪型/资源/维度校验、pending 事务、门对创建、索引、替换和关闭 |
| `PortalPlacementService` | 射线命中、表面朝向和端点位置 |
| `PortalTeleportService` | 穿越检测、坐标系转换、安全落点和维度移动 |
| `PortalEntity` | 单端点同步状态、动画阶段、通行状态和夹断执行 |
| `ModChunkTickets` + `PortalTicketLedger` | 票据申请、恢复校验、持久台账和释放 |
| `SubAetherInterference` | 已加载发射器索引、开门干扰和现有门关闭 |

“原子式扣除”意味着所有校验通过后才一起扣除；若实体创建失败，应回滚或不扣费。

## 11. 配置与数据生成

服务端配置当前覆盖：

- 门最长开放时间、开关动画 tick、默认/最大凭空开门距离、夹断模式、坐标点/历史上限和维度黑名单。
- 三把枪各自的 FE 容量、传送液容量、开门消耗、最大距离、随机范围和跨维能力；Prototype 过载方块破坏与黄色枪边界绕过。
- BTC 跨存档开关、紧急返回伤害、FE/传送液倍率和冷却。
- 两种发射器的容量、最大半径、16 格基准能耗与线性/指数公式。
- 发电机容量、三种晶体燃料时长、发电速率和对外输出速率。

注册 ID、数据组件结构、网络协议和危险功能的技术不变量不做配置项。

配方、模型包装 JSON、语言键、伤害类型、标签和掉落表优先由 Data Generator 生成；Blockbench 导出的 OBJ / MTL、贴图和手工 GUI 纹理由美术源文件管理。

## 12. 历史开发阶段与当前验收门槛

以下 Phase 是项目早期推进顺序，现均已越过，不应再用“尚未接入”判断当前能力。当前发布验收以 `docs/PROJECT_STATUS.md`、`docs/FINAL_ACCEPTANCE_TEST_CHECKLIST.md` 和统一测试面板为准。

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

### Phase 4 — 科技系统（已完成）

- FE 能力兼容、双持装填、工作台合成、控制 GUI、发射器、发电机和服务端配置均已完成。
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

项目现包含一个仅使用 Python 标准库的确定性资源工具 `tools/tint_portal_texture.py`，用于把传送门灰度源纹理按运行时色值生成内部进度图标。工具运行于项目内 `.venv-tools/` 虚拟环境，不依赖也不污染全局 Python；当前没有第三方 Python 包。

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

## 16. 2026-08-15 性能审查修复

- 传送门运行时状态按服务器、维度和区块建立空间索引。普通实体 tick 先做无门快速返回，只查询扫掠路径触及区块中的少量门，不再对每个实体调用世界级 `getEntitiesOfClass`。
- 出口防回传锁迁移为非持久 NeoForge Data Attachment；黄色门世界边界授权迁移为持久 Data Attachment。普通无状态实体不再被惰性创建空 `NeoForgeData`。
- 亚以太/超以太发射器只在启用、半径或红石模式发生变化时扫描一次现有门；新门仍在创建与载入时通过发射器索引校验，不再由每台启用设备每 tick 扫描最高 5,000 格 AABB。
- 以太晶体发电机对六个固定相邻位置使用 `BlockCapabilityCache`，避免每 tick 重复发现 FE 能力；输出限额与能源逻辑不变。
- 门实体只在开启和关闭阶段同步 `PHASE_TICKS`；稳定态不再发送无用计时更新。运行时注册改为实体加入/移除 Level 时各执行一次，传送可用性由 UUID 较小的一端每 5 tick 统一刷新。
- 持久区块票据新增 SavedData 权威 UUID 台账与 200 tick 启动宽限验证。旧版本票据首次迁移会自动纳入台账；宽限期结束后仍没有对应门实体的票据会被释放，避免孤儿票据永久强加载。
- 坐标点 `DELETE` 不再校验其旧维度和坐标，因此已移除维度中的历史坐标点仍可直接删除。
- P-05“失效请求仍可能免费生成新区块”按用户决定暂缓，当前异步新区块准备与失败不扣费规则保持不变。
- 生命周期注册会在 `addFreshEntity` 期间立即更新活动门索引，因此门对替换必须在生成前保存旧 pair UUID，并在新双端点原子创建成功后按该 UUID 精确关闭旧门；禁止此处调用“关闭当前门”接口，避免关闭刚注册的新门。
- 入口端必须先创建、同步并完整播放开启动画；稳定后的下一服务器 tick 才为目标门覆盖的 1～4 个缺失区块一次性申请独立临时票据。服务端每 tick 只使用非阻塞查询观察是否已经达到 `FULL`，禁止在 Server thread 调用会进入 `managedBlock` 的同步等待路径。该策略隔离集成服务器的开门动画与世界生成负载，并保留目标准备成功后才扣费、失败不扣费的语义；成功、失败、主动关闭、60 秒超时和停服均释放临时票据，异常退出遗留的准备票据在下次加载时直接丢弃。
- 异步准备请求在受理后绑定具体的枪 `ItemStack`，不绑定完成时仍选中的手槽。玩家只切换快捷栏不会撤销已经开始展示的开门请求；枪被丢弃、替换，目标被修改或资源不足时仍由服务端取消事务。
- 当目标覆盖区块尚未生成时，服务端先创建入口端并标记为等待配对：入口正常完成视觉动画，但由于目标实体尚不存在而保持刚性禁用，并暂停最长开放时间计时。全部目标区块达到 `FULL` 后才创建终端端点、扣费并解除等待；两端稳定后沿用既有通行状态刷新自动激活。准备失败或请求失效会关闭入口且不扣费。

## 17. 可选扩展：Beyond the Curve

`RickTechnology-BeyondTheCurve` 是同一 Gradle 工程中的独立可选 Mod，Mod ID 为 `rick_technology_btc`，基础包为 `cn.zzydd.mcmod.rick_technology_btc`。它依赖主 Mod；主 Mod 不反向引用扩展实现，仅通过 `cn.zzydd.mcmod.rick_technology.api` 暴露必要的稳定只读信息。

第一阶段通过 Mixin 精确解除黄色门合法越界玩家的边界外交互限制：服务端只替换 `ServerLevel.mayInteract` 中的 `WorldBorder.isWithinBounds` 结果，出生点保护及其他权限链保持原样；客户端只解除破坏、持续破坏和方块使用的本地拒绝，让请求抵达服务端。原版红色世界边界暗角由扩展客户端替换成简洁的半透明越界 HUD。

极端坐标、紧急返回、外部存档玩家物品与外部维度挂载均已在扩展中实现；完整生命周期、兼容性拒绝规则和写回策略记录在 `RickTechnology-BeyondTheCurve/docs/ARCHITECTURE.md`。这些危险实现不得并入主 Mod。
