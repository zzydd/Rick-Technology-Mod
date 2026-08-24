# 功能 3：跨存档传送（存档 A → 存档 B）

> 状态：仅设计。所属扩展模组：见 [04_addon_architecture.md](04_addon_architecture.md)。
> 本功能是三个里工程量最大、风险最高的一个，实施前建议单独排期。

## 目标

- 黄枪 GUI 支持选择**目标存档**（`saves/` 下的其它存档）与**目标维度**（主世界/下界/末地/当前存档维度）；
- 玩家从当前存档传送到存档 B 的所选维度，在 B 里活动（挖矿、建造）**可写回 B 的存档文件**；
- **选哪个挂哪个**：只有玩家实际选择的目标存档才被挂载，不预挂全部；
- 存档 B 的**地形/种子用 B 自己的**（完整还原）；B 的规则/时间/天气用当前存档的（用户已确认）。

## 架构事实（已逐字节码核实）

- `MinecraftServer` 持有**唯一** `LevelStorageAccess`（绑定一个存档根）+ 维度 `levels` map（`private final Map<ResourceKey<Level>, ServerLevel>`）；
- `LevelStorageSource` 可枚举 `saves/` 下所有存档（`findLevelCandidates` / `loadLevelSummaries`）、打开任一存档（`createAccess(id)`）并读其 `level.dat`（`WorldGenSettings`）；
- 1.20.1 **没有运行时建维 API**（Forge 无 `RegisterDimensionsEvent`；`createLevels` 只在启动时执行一次；`levels` map 是 private final）→ **运行时创建维度必须 mixin**；
- 维度存储路径：`storageSource.getDimensionPath(key)` = `saves/<当前>/dimensions/<ns>/<path>/`。

## 方案：运行时动态挂载（选哪个挂哪个）

### 总体链路

```
玩家在邪莫枪 GUI 选择「存档 B + 维度 D」
  → 客户端发扩展模组 S2C 报文（存档名 B + 维度 D + XYZ）
  → 服务端：
      1. 校验 B 合法（存档名白名单/路径校验，禁任意路径）
      2. 校验 B 未被占用（读 saves/<B>/session.lock，被占则拒绝）
      3. 首次访问时创建 Windows 目录 junction（免管理员）：
           B 主世界 region → saves/<当前>/dimensions/rick_technology_expansion/save_<B>/region
           B 下界   region → .../save_<B>_nether/region
           B 末地   region → .../save_<B>_end/region
         （只有玩家实际要去的维度才建 junction）
      4. 首次访问时读 B 的 level.dat → 用 B 的 WorldGenSettings 构建 LevelStem（B 种子）
      5. 运行时创建 ServerLevel（mixin 辅助方法）并放入 server.levels
      6. 返回成功（含新维度 key）
  → 客户端把新维度加入 GUI 维度列表
  → 玩家在维度选择按钮中选中它（或直接传送）
  → changeDimension(rick_technology_expansion:save_<B>[/_nether|/_end], ITeleporter)
      （复用主模组现有跨维传送模式：退出锁、音效、20 tick 冷却；传送实现用原版
       Entity#changeDimension，扩展模组自带 ITeleporter，不侵入主模组 PortalTeleportService）
```

### 维度映射表

| 存档 B 的维度 | B 的文件夹 | 扩展维度 key（ResourceLocation） | 当前存档内路径 |
|---|---|---|---|
| 主世界 | `saves/<B>/region/` | `rick_technology_expansion:save_<B>` | `dimensions/rick_technology_expansion/save_<B>/region/` |
| 下界 | `saves/<B>/DIM-1/region/` | `rick_technology_expansion:save_<B>_nether` | `dimensions/rick_technology_expansion/save_<B>_nether/region/` |
| 末地 | `saves/<B>/DIM1/region/` | `rick_technology_expansion:save_<B>_end` | `dimensions/rick_technology_expansion/save_<B>_end/region/` |

> 命名空间与主模组 `rick_technology` 区分（用扩展模组 modid），避免与主模组资源冲突。
> 维度 key 中存档名做安全化处理（仅 `[a-zA-Z0-9_.-]`，防路径穿越）。

### 运行时创建 ServerLevel 的 mixin（本功能的核心难点）

`MinecraftServer` mixin 增加一个运行时建维方法（如 `createExpansionLevel(key, levelStem)`），内部参照 `createLevels`/`prepareLevels` 的构造参数：

- `ServerLevel` 构造函数参数：`MinecraftServer`、executor（服务端 worker）、`LevelStorageAccess`（当前存档的，junction 已把 B 数据映射进当前存档维度路径）、`ServerLevelData`（从当前 `worldData` 克隆/生成，规则/时间/天气用当前的——用户已确认）、`ResourceKey<Level>`、`LevelStem`（B 的生成器）、`ChunkProgressListener`（no-op 或当前实例）、`isDebug`、`biomeZoomSeed`（B 的种子派生）、`List<CustomSpawner>`、`RandomSequences`（从当前 `worldData` 取）；
- 创建后 `levels.put(key, level)` 并接入服务端 tick / 保存 / 关闭生命周期（`MinecraftServer` 的 `tick`、`saveAllChunks`、`close` 均遍历 `levels.values()`，mixin 注入后自动纳入——**实施时逐项核对这三条路径**）。

### 客户端维度列表同步

客户端 GUI 的维度列表来自登录包（`ClientboundLoginPacket.levels`），**运行时新增的维度客户端不知道**。方案：

- 扩展模组自己的"已知维度" = 连接下发的 levels + 扩展模组维护的已挂载存档维度列表（由 S2C 报文在挂载成功后同步）；GUI 显示时合并；
- 不依赖原版维度同步机制，避免 mixin 原版 `ClientPacketListener`。

## UI 设计：邪莫枪双按钮（存档选择 + 维度选择）

主模组 `PortalGunScreen` 现有**一个循环按钮**（`dimensionButton` + `cycleDimension`，`menu.tier().crossDimensional()` 控制可用性）。扩展模组 mixin `PortalGunScreen`：

- **仅 `EVIL_MORTY` 型号**显示第二个按钮（存档选择），布局与维度按钮同排或下方：
  - 存档按钮（循环）：当前存档 → 存档 B1 → 存档 B2 → …（列表来自扩展模组 S2C 的存档清单，服务端 `loadLevelSummaries` 产出，显示存档名/图标）；
  - 维度按钮（循环，现有按钮改造）：当前存档的维度（原逻辑）↔ 选中存档 B 的维度（主世界/下界/末地）。**选中存档后维度按钮的候选项切换为该存档的维度集**；
- 坐标 XYZ 输入框复用现有；确认时若选中了外部存档，发送扩展模组报文（存档 + 维度 + XYZ），由扩展模组处理挂载与传送；
- 若存档 B 尚未挂载，确认时显示"正在加载存档…"并在挂载完成后自动传送（或要求再次确认——实施时按体验取舍）。

## 网络（扩展模组独立 SimpleChannel）

| 报文 | 方向 | 内容 |
|---|---|---|
| `RequestSaveList` | C→S | 请求存档清单 |
| `SaveListPayload` | S→C | 存档列表（id、显示名、图标路径、是否已挂载） |
| `RequestCrossSaveTeleport` | C→S | 存档 id + 维度 + XYZ |
| `CrossSaveStatus` | S→C | 挂载进度/成功（含新维度 key）/失败原因 |

> 扩展模组用**自己的通道名**（如 `rick_technology_expansion:main`），与主模组通道完全隔离。

## 坑与对策

| 坑 | 对策 |
|---|---|
| B 被另一实例打开 → 双写损坏 | 挂载前检查 `saves/<B>/session.lock`；被占则拒绝并提示 |
| 玩家在 B 维度死亡 | 重生回当前存档世界出生点（`PlayerList` 原逻辑，自动回程） |
| B 使用自定义维度类型（非原版） | 第一版只支持原版维度类型；自定义类型需把 B 的 `dimension_type` 数据带入，列为后续增强 |
| junction 生命周期 | 关服保留（下次秒挂载）；提供命令手动重建/清理；当前存档删除后 junction 变孤儿（无害） |
| 存档写坏风险 | 挂载前提示用户备份 B；文档注明"跨存档活动会修改 B 存档" |
| 客户端维度列表不含新维度 | 扩展模组自行合并列表（见上） |
| `WorldBorder` | 每维度独立边界，初始取当前存档设置；黄枪豁免逻辑（按维度 key 记录）现有代码零改动即可覆盖 |
| B 版本非 1.20.1 | `level.dat` 数据版本由 DataFixer 处理；region 格式须 1.20.1 兼容，实施时校验并拒绝高版本世界 |

## 配置项（扩展模组 ForgeConfigSpec）

| 键 | 默认 | 说明 |
|---|---|---|
| `crossSaveEnabled` | `true` | 总开关 |
| `crossSaveWhitelist` | `[]` | 空 = 允许所有 `saves/` 下存档；非空 = 仅允许列出者 |
| `maxMountedSaves` | `4` | 同时挂载的存档上限（防 region 句柄/磁盘膨胀），超限提示先卸载其它存档 |
| `allowWriteBack` | `true` | 写回 B 存档；`false` 时拒绝在该维度放置/破坏（简化只读，实施时评估是否值得做） |

## 验收标准

1. 单机：存档 A 中持邪莫枪，GUI 列出存档 B，选择后传送到 B 的主世界，地形/种子与 B 原版一致；
2. 在 B 中放置/破坏方块，退出重进 B（或直接打开 B 存档）确认写入生效；
3. 传回存档 A 任意维度正常；再传回 B 无需重新挂载（junction 保留）；
4. B 被另一实例打开时拒绝挂载并提示；
5. 专用服务器同样流程可用。
