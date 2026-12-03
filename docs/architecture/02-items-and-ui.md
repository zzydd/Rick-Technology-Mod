# 物品、网络和界面

> 历史原文 · 3f3a456 · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[架构入口](../ARCHITECTURE.md)标明现行结论。

---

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

完整的九宫格配方、瓶装传送液合成和传送枪能源数值见 [`RECIPES_AND_ENERGY.md`](../RECIPES_AND_ENERGY.md)。该文档来自用户原始设计稿并包含后续确认；若与本节早期摘要冲突，以该文档为准。

不使用原版 Potion 与酿造系统。三种传送液直接作为普通物品通过无序合成获得，且每个配方都包含玻璃瓶；绿液以蓝液为材料，黄液以绿液为材料。精确材料见 [`RECIPES_AND_ENERGY.md`](../RECIPES_AND_ENERGY.md)。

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

- 注册可在控制设置中修改的 `Close Active Portal` 按键，默认使用 `K`。
- 按下后发送一次 `ClosePortalPayload`；服务器只关闭发送者拥有的活动传送门对。
- 不要求玩家仍手持传送枪，避免紧急情况下无法关门。
- 主动关闭和达到最长开放时间使用完全相同的 CLOSING 流程、声音和伤害判定。
