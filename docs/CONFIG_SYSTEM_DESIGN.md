# 配置系统设计定稿（2026-08-22 用户拍板）

状态：**[已实现]**——1.21.1 与 1.20.1 均已实施并游戏内验证（2026-08-24）；下方凡与 `ServerConfig` 实际代码冲突处以代码为准（见「BTC 键名修正」标注）。

> 本文档是全面数值配置化的设计定稿。最初由 1.21.1 先行实施（NeoForge `ModConfigSpec`），1.20.1 使用 `ForgeConfigSpec` 移植。迁移后参考分支为 `mc/1.21.1-neoforge`，本版的实际配置以本树 ServerConfig 为准。第 3.4、4 节留下的固定次数和缺少伤害项表述属于实施前方案，实际键见第 2 节 BTC 键名修正。
> 实施后需同步更新 `AGENTS.md` 中与默认值相关的记录（见「四、与现有实现的差异」）。

## 一、目标与原则

- **服务器权威**：所有数值走 SERVER 级配置（Forge `ModConfig.Type.SERVER`），服务端控制、连接时同步到客户端；GUI/Tooltip 直接读配置。
- **默认值不削弱既有玩法**：除用户明确拍板的变更（见第四节）外，默认值全部取当前硬编码值，改配置前后行为一致。
- **键名/单位自洽**：命名与单位一致（tick 就叫 Ticks，不做"Seconds 存 tick"的混淆）。
- **BTC 专属段**：`[portalGun.gold.btc]` 放主模组配置文件中（主模组加载，BTC 运行时读取；未装 BTC 时键冗余存在但无副作用）。

## 二、完整配置项清单

> 类型/范围按 ForgeConfigSpec 校验。所有 `>0` 用 `defineInRange(..., 1, max)` 或 `defineInRange(..., 1, Integer.MAX_VALUE)` 表达；列表用 `defineListAllowEmpty`。

### [portal]

| 键 | 类型 | 默认 | 允许值 | 说明 |
|---|---|---|---|---|
| `maxPortalOpenSeconds` | int | 30 | 1 ~ 3600 | 传送门保持开启的最长时间（秒） |
| `portalOpenTicks` | int | 14 | 1 ~ 200 | 开启动画时长（tick） |
| `portalCloseTicks` | int | 9 | 1 ~ 200 | 关闭动画时长（tick） |

### [portalGun]

| 键 | 类型 | 默认 | 允许值 | 说明 |
|---|---|---|---|---|
| `closingDamageMode` | enum | **NORMAL** | OFF/NORMAL/MAX | 关闭夹断伤害模式（用户拍板默认改为 NORMAL，见第四节） |
| `portalOpenDistance` | int | 5 | 1 ~ 128 | 悬空入口门默认生成距离（格） |
| `maxPortalOpenDistance` | int | 32 | 1 ~ 128 | 悬空入口门最大生成距离（格） |
| `maxWaypointsPerPlayer` | int | 100 | 1 ~ 1000 | 每玩家坐标点上限 |
| `maxPortalHistoryPerPlayer` | int | 100 | 1 ~ 10000 | 每玩家传送历史上限（修正拼写 `maxPortaHistoryPerPlayer`） |
| `portalDimensionBlacklist` | list | [] | 合法 ResourceLocation | 禁止作为端点的维度 ID 列表 |

### [portalGun.blue] / [portalGun.green] / [portalGun.gold]

| 键 | blue 默认 | green 默认 | gold 默认 | 类型/范围 | 说明 |
|---|---|---|---|---|---|
| `internalFE` | 10000 | 500000 | 1000000 | int >0 | FE 容量 |
| `internalPortalFluid` | 10 | 100 | 150 | int | 传送液容量（次） |
| `perPortalFE` | 1000 | 500 | 1500 | int >0 | 每次开门 FE 消耗 |
| `maxPortalDistance` | 2000 | 0 | 0 | int ≥0 | 传送范围；**0 = 无限制（green/gold 限世界边界内；gold 若允许越界则受引擎硬限制）** |
| `maxRandomPortalDistance` | 0 | 0 | 0 | int ≥0 | 随机坐标范围；**0 = 默认随机语义（见第三节）** |
| `overloadBreaksBlocks` | true | — | — | bool | （仅 blue）过载爆炸破坏方块 |
| `allowCrossDimension` | — | true | true | bool | （green/gold）允许跨维度传送 |

### [portalGun.gold.btc]（需安装 BTC 生效）

| 键 | 类型 | 默认 | 允许值 | 说明 |
|---|---|---|---|---|
| `allowCrossSaves` | bool | true | — | 允许跨存档传送（挂载/目标） |
| `emergencyReturnExtraFE` | double | **50.0** | ≥1.0 | 紧急返回 FE 消耗倍率（× 该枪开门 FE 消耗） |
| `emergencyReturnExtraPortalFluid` | double | **10.0** | ≥1.0 | 紧急返回传送液消耗倍率（× 1 次；当前默认 10.0 → 固定 10 次） |
| `emergencyReturnCooldown` | int | 300 | 1 ~ 3600 | 紧急返回冷却（秒） |
| `emergencyReturnDamage` | int | 10 | 0 ~ MAX | 紧急返回抵达后对玩家施加的伤害（0 = 不伤害；配套 `emergency_return` 伤害类型与死亡信息） |

> **BTC 键名修正（2026-08-24 实施确认，以代码为准）**：原定稿为 `emergencyReturnFluidCost`（int 固定 10 次，键名不带 Extra）；实际实施（1.21.1 与 1.20.1 一致）采用 `emergencyReturnExtraPortalFluid`（double 倍率，默认 10.0，`×1 次` 后等价固定 10 次）——与 `emergencyReturnExtraFE` 的倍率语义对称。另原定稿「不包含 `emergencyReturnDamage`」已在实施中加入（默认 10 点、`death.attack.emergency_return`）。

### [emitter.Sub-Aether] / [emitter.Super-Aether]

| 键 | Sub 默认 | Super 默认 | 类型/范围 | 说明 |
|---|---|---|---|---|
| `internalFE` | 2000000 | 100000000 | int >0 | 容量 |
| `maxRadius` | 1000 | 5000 | int | 最大发射半径（Super 上限允许到 10000） |
| `standardPerTickFE` | 32 | 64 | int >0 | 16 格半径基准下每 tick 能耗 |
| `calculationMode` | Exponent | Exponent | enum: Multiple/Exponent | 能耗计算模式（定义见第三节） |

### [generator.aether_crystal]

| 键 | 类型 | 默认 | 允许值 | 说明 |
|---|---|---|---|---|
| `internalFE` | int | 2000000 | >0 | 缓冲容量 |
| `aetherCrystalEnergy` | int | 10 | 1 ~ 1200 | 以太晶体发电时长（**分钟**，1 分钟 = 1200 tick） |
| `subAetherCrystalEnergy` | int | 40 | 1 ~ 1200 | 亚以太晶体发电时长（分钟） |
| `superAetherCrystalEnergy` | int | 120 | 1 ~ 1200 | 超以太晶体发电时长（分钟） |
| `generateRate` | int | 500 | >0 | 发电速率（FE/t） |
| `outputRate` | int | 500 | >0 | 输出速率（FE/t）——充电槽与六面外部输出**共用**此限额（当前两路各 500，实施后同为 outputRate，总放电上限 = 2 × outputRate） |

## 三、新语义定义

### 3.1 发射器能耗公式（`calculationMode`）

基准：`standardPerTickFE` 为半径 **16 格**时的每 tick 能耗。

- **Multiple（倍数/线性）**：半径扩大 N 倍 → 能耗扩大 N 倍。
  `cost = max(1, round(standardPerTickFE × (radius / 16.0)))`
- **Exponent（指数/平方，默认）**：按面积算，面积扩大 N 倍 → 能耗扩大 N 倍。
  `cost = max(1, round(standardPerTickFE × (radius / 16.0)²))`

默认参数下的等价性核对（写入实现时回归用例）：
- Sub-Aether：`32×(r/16)² = r²/8`，与现公式 `max(20, r²/8)` 在 r≥16 时等价（r<16 时现公式有 20 下限，新公式仅 1 下限，属可接受差异）。
- Super-Aether：现公式 `max(20, r²/64)`；新公式 `64×(r/16)²`，默认半径 128 时 **4096 FE/t vs 当前 256**（能耗显著提高——用户设计意图，若需与现状相当应把 `standardPerTickFE` 设为 4）。

### 3.2 随机坐标范围（`maxRandomPortalDistance`）

- `> 0`：随机 X/Z 落在以玩家为中心、该值为半径的方形/球形范围内（球形，与 Prototype 现逻辑一致）。
- `0`（默认）：沿用当前语义——
  - blue：玩家 2000 格（`maxPortalDistance`）球形范围内；
  - green/gold：目标维度世界边界内全图随机。
- Y 始终在目标维度合法建造高度内随机；blue 额外限制同维度。

### 3.3 跨维度（每枪级 `allowCrossDimension`）

- 移除全局 `allowCrossDimensionPortals`；是否允许跨维由**枪级**配置决定。
- blue 无该字段 ⇒ 永远仅同维（现状不变）。
- green/gold 默认 true。
- `ServerConfig.allowsPortalDimensions` 改为接收枪 Tier（或把判定移入 `PortalPairService.open`），行为等价。

### 3.4 紧急返回（BTC）

- FE：`round(emergencyReturnExtraFE × perPortalFE)`，默认 50.0 × 开门消耗（与现状一致）。
- 传送液：固定 `emergencyReturnFluidCost` 次，默认 10（与现状一致）。
- 冷却：`emergencyReturnCooldown` 秒 × 20 tick。
- `emergencyReturnDamage`（用户设计项）暂未定义伤害来源，定稿**不包含**（实现时如需要可加自定义伤害类型）。

## 四、与现有实现的差异（实施时同步文档/代码）

| 项 | 现有 | 定稿 | 影响 |
|---|---|---|---|
| `closingDamageMode` 默认 | `MAX`（AGENTS.md 玩法规则） | **`NORMAL`**（用户拍板） | 默认关门不再秒杀创造玩家；实施时同步更新 AGENTS.md 玩法规则与 `ServerConfig` 默认 |
| 动画键名 | 常量 `OPENING_TICKS=14`/`CLOSING_TICKS=9` | `portalOpenTicks`/`portalCloseTicks` | 键名/单位修正；默认值不变 |
| `maxPortalOpenDistance` 上限 | 32（硬编码） | 可配 1~128 | 上限放宽，默认 32 |
| `[emitter] maxRadius` 上限 | 1000/5000 | Super 允许到 10000 | 上限放宽，默认 5000 |
| 发射器能耗公式 | `max(20, r²/8)` / `max(20, r²/64)` | `standard×(r/16)` / `standard×(r/16)²` | Sub 等价；Super 默认能耗显著提高（设计意图） |
| 随机坐标范围 | blue 用 2000 格、green/gold 用世界边界 | 新增 `maxRandomPortalDistance`（0=现状） | 新增可调维度 |
| 跨维度开关 | 全局 `allowCrossDimensionPortals` | 枪级 `allowCrossDimension`（green/gold） | 语义细化；blue 不变 |
| 紧急返回 | 50 倍 FE + 固定 10 次液（常量） | `emergencyReturnExtraFE=50.0` + `emergencyReturnFluidCost=10` | 保持行为，常量配置化 |
| 历史上限 | `PortalHistoryStore.MAXIMUM=100` | `maxPortalHistoryPerPlayer`（1~10000） | 配置化 |
| 发电机燃料时长单位 | tick（12000/48000/144000） | 分钟（10/40/120） | 单位换算，值等价 |

## 五、迁移面（两版通用，文件清单）

| 文件 | 改动 |
|---|---|
| `config/ServerConfig`（或 1.21.1 等价） | 全部新配置项 + 分节；`closingDamageMode` 默认改 NORMAL |
| `item/gun/PortalGunTier` | 枚举保留"型号标识"，数值方法改为读 `ServerConfig`（方法签名不变，51 处调用点零改动） |
| `item/gun/PortalGunData` | `MIN/MAX_SOURCE_PORTAL_DISTANCE` 读配置（默认 1/32，上限可到 128） |
| `portal/PortalEntity` | `OPENING_TICKS/CLOSING_TICKS` 读配置（保持常量作默认回退） |
| `portal/PortalPairService` | 跨维判定改枪级；消耗读配置 |
| `history/PortalHistoryStore` | `MAXIMUM` 读配置 |
| `network/ModNetworking` | 随机坐标范围逻辑接 `maxRandomPortalDistance` |
| `block/entity/EmitterTier`、`SubAetherEmitterBlockEntity` | 容量/半径上限/能耗公式（Multiple/Exponent）读配置 |
| `block/entity/AetherCrystalGeneratorBlockEntity` | 容量/发电/输出/燃料分钟换算读配置 |
| BTC `network/BtcNetworking` | 紧急返回参数读配置（`gold.btc` 段） |
| BTC `external/ExternalWorldManager` 等 | （如做"专用服务器挂载同机存档"再放开 `isDedicatedServer` 守卫，本次配置系统不含） |

客户端 GUI/Tooltip：直接读 `ServerConfig`（S2C 配置同步机制），无需新增报文。

## 六、实现顺序与验证

1. **1.21.1 先行**（NeoForge `ModConfigSpec`，分节写法与本文档键名 1:1）；实现后跑 `runData`/`runClient`/`runServer` 全流程回归。
2. **1.20.1 等价移植**（Forge `ForgeConfigSpec`，`builder.push/pop` 分节），编译 + runServer/runClient 验证。
3. 回归重点：三把枪充/耗/装填/超限/随机坐标；发射器能耗与屏蔽（Exponent/Multiple 各测一档）；发电机产出与燃料条；紧急返回成本；坐标/历史上限；旧存档兼容（`energy`/`fuelEnergy` clamp 已兜底）。
4. 验证通过后同步更新 `AGENTS.md`（默认值变更、配置键清单概要）。

## 七、遗留待定（不影响主流程）

- ~~`emergencyReturnDamage`（用户设计项）未纳入本次定稿~~ → **已在实施中加入**（见 `[portalGun.gold.btc]` 表与 BTC 键名修正标注）。
- 发射器能耗是否保留"最低 20 FE/t"下限：定稿用 `max(1, …)`；如需保留 20 下限改 `max(20, …)` 即可（当前实现为 `max(1, …)` + 溢出饱和）。
