# 功能 1：突破边界后可破坏/放置方块 + 删除边界红屏

> 状态：仅设计。所属扩展模组：见 [04_addon_architecture.md](04_addon_architecture.md)。

## 目标

- 黄枪授权玩家（已通过邪莫枪突破世界边界的玩家）在世界边界**外侧**可以正常破坏和放置方块；
- 边界红色警示效果在授权状态下**完全删除**。

## 现状阻碍（已逐字节码核实，Forge 1.20.1 官方映射）

### 破坏路径有三处硬检查

| # | 位置 | 机制 | 后果 |
|---|---|---|---|
| 1 | 客户端 `MultiPlayerGameMode#startDestroyBlock` | `if (!clientLevel.getWorldBorder().isWithinBounds(pos)) return false;` | 客户端**根本不发破坏包**——"挖不动"的直接根因 |
| 2 | 客户端 `MultiPlayerGameMode#continueDestroyBlock` | 同样的 `isWithinBounds` 检查 | 持续挖掘也被客户端拒绝 |
| 3 | 服务端 `ServerLevel#mayInteract` | `!server.isUnderSpawnProtection(...) && getWorldBorder().isWithinBounds(pos)` | 生存模式破坏被服务端拒绝（返回 "may not interact"），即使客户端发出了请求 |

说明：`ServerPlayerGameMode#destroyBlock` / `useItemOn` 本身**没有**边界检查；`Player#blockActionRestricted` / `mayBuild` 只查游戏模式与 `Abilities.mayBuild`，均不查边界。

### 放置路径（意外结论）

客户端 `MultiPlayerGameMode#performUseItemOn` 与服务端 `ServerPlayerGameMode#useItemOn` **均无边界检查**——放置方块本来就不受边界阻挡。若实测放置仍失败，优先排查目标区块是否已加载，而非边界。

### 红屏来源

| 来源 | 现状 | 处理 |
|---|---|---|
| 受伤红屏（`hurtTime` / `ClientboundHurtAnimationPacket`） | 主模组 `LivingAttackEvent` 拦截后服务端已不广播伤害动画，理论上已消除 | 实施前先在游戏中重测确认；如仍残留，扩展模组在客户端 mixin `LocalPlayer#aiStep` 屏蔽 `hurtTime` 副作用 |
| 边界警示渲染 `LevelRenderer#renderWorldBorder`（1.20.1 无独立 WorldBorderRenderer 类） | 画边界红线与半透明红面，取色自 `BorderStatus#getColor` | 完全删除：授权状态下跳过该渲染 |

## 方案（扩展模组 mixin 清单）

### 客户端 mixin

1. `MultiPlayerGameMode#startDestroyBlock` — `@Redirect` 或 `@ModifyVariable` 让 `isWithinBounds` 检查对授权玩家恒真（或直接 `@Inject` 头部短路返回放行）。
2. `MultiPlayerGameMode#continueDestroyBlock` — 同上。
3. `LevelRenderer#renderWorldBorder`（private）— 授权状态下直接 `return`（不画边界警示）。

### 服务端 mixin

4. `ServerLevel#mayInteract` — 授权玩家（或目标位置在边界外）时返回 `true`，跳过 `isWithinBounds`；`isUnderSpawnProtection` 保持原语义（出生点保护仍有效）。

### 授权判定

- 复用主模组已有机制：玩家实体 NBT `rick_technology:yellow_border_pass_dimension`（`EntityPortalData`）+ 服务端 `validYellowBorderPass` 同款判定（`ServerConfig.evilMortyBypassesWorldBorder` + 玩家当前维度与 NBT 匹配 + 位置不在边界内）。
- **客户端如何知道授权**：客户端不能读服务端实体 NBT。两条可选路径：
  - **A（推荐，零同步）**：客户端直接以"玩家当前位置不在世界边界内"为放行条件。普通玩家无法活着出现在边界外（边界伤害），能出现在边界外的只可能是黄枪授权玩家；服务端 `mayInteract` 仍有独立校验兜底。实现最简单。
  - B：服务端在传送/进入边界外时通过扩展模组的 S2C 报文同步"边界外授权"状态，客户端缓存。更严谨，但多一条报文与状态管理。
- 服务端 `mayInteract` 的授权判定走路径 A 的服务端版本：位置不在边界内 + `validYellowBorderPass`（沿用主模组 `PortalGameEvents` 的判定逻辑，扩展模组内复制一份或调用主模组公开方法）。

## 配置项（扩展模组 ForgeConfigSpec，服务端）

| 键 | 默认 | 说明 |
|---|---|---|
| `allowBlockInteractionOutsideBorder` | `true` | 总开关 |
| `removeBorderVignette` | `true` | 完全删除边界警示渲染 |

## 风险与边界情况

- **放置无服务端边界检查**，客户端放行后即生效；服务端 `mayInteract` 只拦生存破坏——放置不受影响，符合预期。
- **边界内玩家不受影响**：授权判定要求"位置在边界外"，边界内交互与主模组现状完全一致。
- **创造模式**：原版创造在边界外本就可破坏（`destroyAndAck` 绕过 `mayInteract`），mixin 不影响。
- **客户端预测**：mixin 放行后客户端正常显示挖掘进度/方块破坏，服务端确认一致，无双端不同步风险。
- 边界警示删除只作用于授权状态；普通玩家在边界内仍可看到边界红线（方向感知保留——若也要全局淡化，另加配置，默认不启用）。

## 验收标准

1. 黄枪传送玩家到边界外，生存模式可破坏/放置方块，无挖掘进度回弹；
2. 边界外视野无任何红色警示；
3. 边界内玩家行为与未装扩展模组完全一致；
4. 服务端重启后授权状态（NBT）仍生效。
