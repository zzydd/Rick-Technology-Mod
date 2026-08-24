# 功能 2：突破 ±3000 万格限制，完整访问 int 坐标范围

> 状态：仅设计。所属扩展模组：见 [04_addon_architecture.md](04_addon_architecture.md)。

## 目标

- 黄枪传送/移动不再被限制在 ±3000 万格（默认世界边界），可访问 **int 允许的全部坐标范围**（±2,147,483,647 格），包括"边境之地"；
- 越过默认边界时显示**淡色 HUD 提示**（替代红屏，弱化警示但不丢失方位信息）；
- Prototype / Rick 两把枪**保持原有距离限制不变**（三枪差异保留）。

## 现状阻碍（已逐字节码核实）

| # | 位置 | 机制 | 后果 |
|---|---|---|---|
| 1 | 服务端 `ServerGamePacketListenerImpl#clampHorizontal` | `Mth.clamp(v, -3.0E7, 3.0E7)`；玩家移动/骑乘移动包 XYZ 均经它 | **直接根因**：走到 3000 万+1 格，服务端把坐标拉回 ±2999 万，一步都走不出去 |
| 2 | `Level#isInWorldBoundsHorizontal`（static） | 硬编码 `X < -30000000 \|\| Z < -30000000 \|\| X >= 30000000 \|\| Z >= 30000000` | 影响命令坐标解析（`BlockPosArgument`）、爆炸（`Explosion`）、脚手架/桶放置等 |
| 3 | `Level#isInSpawnableBounds` / `isInWorldBounds` | 水平部分同上 | 影响 `/tp` `/summon`、末地折跃门（`TheEndGatewayBlockEntity`）、末地城（`EndCityPieces`），以及**主模组 `PortalTeleportService#findSafeExitOnSide`**（30M 外拒绝落点） |
| 4 | 客户端 `MultiPlayerGameMode#startDestroyBlock` / `continueDestroyBlock` | `WorldBorder.isWithinBounds` | 30M 外挖不了（与功能 1 同款 mixin，两功能共用） |

### 已排除的障碍（实测核实）

- **实体出界移除不存在**：全 jar 扫描证实 1.20.1 没有实体在 tick 中调用 `isInWorldBounds`，实体传到 ±30M 外不会被自动删除；
- **区块坐标/键无溢出**：`ChunkPos`(int) ±134,217,727、`BlockPos`(int)、`ChunkPos.asLong` 位打包、区块键/光照键全部是 int/long，30M 外区块生成与加载正常；
- **位置同步无限制**：`VecDeltaCodec` 增量 short + 绝对位置 double，均支持任意距离；
- **`changeDimension` / `teleportTo` 无 30M 检查**：黄枪传送本身不受限制（已实测到 30M 边界）。

## 方案（扩展模组 mixin 清单）

| # | 目标 | 改动 |
|---|---|---|
| 1 | `ServerGamePacketListenerImpl#clampHorizontal` | 边界从 `±3.0E7` 改为 `±Integer.MAX_VALUE`（`Mth.clamp(v, -2_147_483_647, 2_147_483_647)`） |
| 2 | `Level#isInWorldBoundsHorizontal` | 常量 `30000000` 改为 `Integer.MAX_VALUE` 对齐（`-Integer.MAX_VALUE <= x < Integer.MAX_VALUE` 语义保持） |
| 3 | `Level#isInWorldBounds` / `isInSpawnableBounds` | 无需单独改，随 #2 自动放宽 |
| 4 | 客户端 `MultiPlayerGameMode#startDestroyBlock` / `continueDestroyBlock` | 与功能 1 共用 mixin（放行边界检查） |
| 5 | 主模组 `PortalTeleportService#findSafeExitOnSide` | **无需改**：其内部 `Level.isInSpawnableBounds` 判定随 #3 自动放宽 |
| 6 | 黄枪 GUI 坐标输入框 | 主模组 `PortalGunScreen` 输入框 `setMaxLength(11)` / 正则 `-?\d+` 已支持 int 全范围；服务端 `SetPortalTargetPayload` 解析为 int 亦无上限——**核实即可，大概率无需改** |

### 为什么 clamp 到 `Integer.MAX_VALUE` 是安全的

- `Entity.blockPosition()` 用 `Mth.floor`：坐标 = 2,147,483,647 时 floor 恰好是 int 最大值，**不溢出**（只有超过它才翻负）；
- `SectionPos.blockToSectionCoord`（int 除以 16）✓；`ChunkPos` 构造 ✓；所有 int 坐标运算在 `Integer.MAX_VALUE` 处闭合；
- 因此真正极限就是 int 边界本身，clamp 到它即"不限制"，无需任何算法改动。

### 必须接受的代价（无法根治）

1. **float 渲染精度劣化**：约 21 亿格处 float 精度约 128 格/单位，区块渲染、实体位置、粒子会出现明显抖动与错位——这就是"边境之地"的极端形态。Minecraft 渲染管线部分环节用 float，属引擎本质，只能接受；
2. **region 文件量爆炸**：21 亿格 ≈ 1.34 亿区块 ≈ **约 420 万个 region 文件**（每文件 512×512 格）。真正走到极限距离会带来巨大的磁盘 inode/句柄压力。故保留服务端安全阀（见下）。

## 淡 HUD 提示设计

- **触发**：客户端每 tick 检查玩家位置，`|x| > 30_000_000 || |z| > 30_000_000`（越过默认世界边界）时显示；
- **样式**：屏幕下方居中的半透明小字，如 `越过世界边界 · 距原点 3,124万格`；淡金色/淡白色、低 alpha，不挡视野；
- **实现**：Forge 1.20.1 `RenderGuiEvent.Post`，纯事件，**不需要 mixin**；
- **语言**：沿用主模组 zh_cn/en_us 双语语言键惯例，扩展模组自带语言文件。

## 配置项（扩展模组 ForgeConfigSpec）

| 键 | 默认 | 说明 |
|---|---|---|
| `evilMortyMaxDistance` | `Integer.MAX_VALUE` | 黄枪允许的目标距离安全阀（含传送与移动）；管理员可下调（如 `100000000`）限制极端距离 |
| `showFarDistanceHud` | `true` | 淡 HUD 开关 |
| `clampAllPlayers` | `false` | 若为 true，则对所有玩家放宽移动 clamp（默认仅黄枪授权玩家，Prototype/Rick 保持原限制） |

> 注：`clampHorizontal` 是全局静态方法，无法按玩家区分。实现时以 mixin 读取"当前处理包对应的玩家是否黄枪授权"（`ServerGamePacketListenerImpl` 有 `player` 字段可判），授权玩家放宽、其余玩家保持 ±3.0E7。

## 风险与边界情况

- **移动包 clamp 是全局的**：默认策略"仅黄枪授权玩家放宽"需要 mixin 内按玩家分流，这是本功能唯一的实现复杂度点；如接受 `clampAllPlayers=true` 可简化为直接放宽（普通玩家反正到不了边界外，实际影响极小，但 `/tp` 等命令仍受 `isInWorldBounds` 约束，需配合 #2 一起放宽）。
- **红石/活塞/光照在 30M+ 未实测**：理论上与区块/方块体系解耦、应正常，但需要专门测试。
- **存档体积**：远距离探索会生成巨量区块，服务器需注意磁盘空间（安全阀可兜底）。
- **世界边界本身不扩大**：`WorldBorder` 仍为 ±3000 万，边界红线渲染仍在原位；黄枪豁免（伤害/传送判定）由主模组现有逻辑承担，扩展模组不重复实现。

## 验收标准

1. 黄枪传送到 3,000 万格以外并自由移动（不被拉回），再传送到 10 亿格量级坐标并生存；
2. 边界外可破坏/放置（与功能 1 联测）；
3. 边界外显示淡 HUD，无红色警示；
4. Prototype（2,000 格）/ Rick（原跨维限制）行为不变；
5. `/tp 30000000 100 0` 与 `/tp 30000001 100 0` 均成功（命令坐标放宽生效）。
