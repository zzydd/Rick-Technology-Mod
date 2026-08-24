# Rick Technology 进度系统

> 状态：`[当前权威]`；进度资源、触发条件或父子关系变化时必须同步更新。

本文档记录当前进度树的权威设计与实际触发规则。资源命名空间为 `rick_technology`，数据文件位于 `data/rick_technology/advancement/`。

## 总体规则

- 根进度为 `adv_root`，玩家进入世界后自动完成；不弹出提示，也不广播。
- 除“神秘矿石”使用原版物品栏条件外，合成类与玩法类进度均由服务端实际事件授予。
- 合成类必须由工作台真实合成触发，创造模式直接取得物品不会触发。
- `space_teleportation`、`interdimensional_teleportation`、`season_5_episode_10` 使用蓝、绿、金三种内部传送门图标物品。它们由运行时传送门灰度纹理按对应 `PortalStyle` 色值乘色生成，不加入创造页签且不提供配方；其他彩蛋进度仍按各自设计使用传送液等实际物品图标。
- 所有进度无物品、经验或配方奖励。
- 隐藏进度在父进度完成并满足原版显示规则前不会暴露。

## 进度表

| ID | 中文名称 | 父进度 | 类型 | 隐藏 | 实际触发条件 |
|---|---|---|---|---|---|
| `adv_root` | 瑞克科技 | 无 | 普通 | 否 | 玩家进入世界 |
| `mysterious_ore` | 神秘矿石 | `adv_root` | 普通 | 否 | 物品栏获得以太原矿 |
| `power_of_aether` | 以太之力 | `mysterious_ore` | 普通 | 否 | 工作台合成以太 |
| `power_of_space` | 空间之力 | `power_of_aether` | 目标 | 否 | 工作台合成空间稳定器 |
| `teleportation_basics` | 传送基础 | `power_of_space` | 目标 | 否 | 工作台合成传送核心 |
| `master_space` | 驾驭空间 | `teleportation_basics` | 目标 | 否 | 工作台合成原型空间传送枪 |
| `space_teleportation` | 空间传送 | `master_space` | 挑战 | 否 | 成功开启一对蓝色传送门 |
| `master_dimensions` | 驾驭维度 | `space_teleportation` | 目标 | 否 | 工作台合成瑞克传送枪 |
| `interdimensional_teleportation` | 跨纬传送 | `master_dimensions` | 挑战 | 否 | 成功开启一对绿色传送门 |
| `central_finite_curve` | 中央有限曲线 | `interdimensional_teleportation` | 目标 | 是 | 工作台合成邪恶莫蒂传送枪 |
| `season_5_episode_10` | 第5季第10集 | `central_finite_curve` | 挑战 | 是 | 成功开启一对金色传送门 |
| `fools_rush_in` | 好言难劝该死鬼 | `adv_root` | 目标 | 是 | 资源充足时使用原型枪超限开门并触发爆炸 |
| `season_9_episode_6` | 第9季第6集 | `fools_rush_in` | 目标 | 是 | 玩家与关门门面相交并受到致命夹断伤害 |
| `terminal_velocity` | 终端速度 | `season_9_episode_6` | 目标 | 是 | 两扇门均为水平门时，30 秒内通过同一对门成功传送 10 次，即完成 5 个 A→B→A 循环 |
| `break_finite_curve` | 突破中央有限曲线 | `season_5_episode_10` | 挑战 | 是 | 通过金色传送门抵达当前维度配置的世界边界之外 |
| `aether_energy` | 以太能源 | `adv_root` | 目标 | 否 | 玩家最近操作的以太晶体发电机实际产生 FE |
| `sub_aether_interference` | 亚以太干扰 | `aether_energy` | 目标 | 否 | 玩家放置亚以太发射器 |
| `super_aether_interference` | 超以太干扰 | `sub_aether_interference` | 挑战 | 否 | 玩家放置超以太发射器 |

## 关键判定细节

### 终端速度

- 只统计玩家，不统计其他实体。
- 必须是同一 `pairId` 的传送门对。
- 每次穿越的入口必须在 A、B 两端之间交替；同一端的重复穿越报告会被忽略，不会错误清空已有计数。
- 从第一次穿越开始计时，600 tick（30 秒）内完成第 10 次交替穿越时达成。

### 突破中央有限曲线

- 判定采用目标维度运行时 `WorldBorder`，不是写死的坐标值。
- 只有黄色传送门可以触发；普通走出边界或其他颜色传送门均不触发。

### 设备进度

- 以太晶体发电机仍在实际产生 FE 时向最近打开其界面的玩家授予“以太能源”。
- 亚以太与超以太发射器由实际放置该方块的玩家立即获得对应进度，不要求预先充电或打开界面。

## 文本出处说明

- “驾驭维度”引用第 7 季第 5 集台词：`but eventually you did.`
- “跨纬传送”引用第 3 季第 1 集台词：`The day I invented the portal gun is the day I lost her`。
- “中央有限曲线”“第5季第10集”“突破中央有限曲线”对应中央有限曲线及邪恶莫蒂离开曲线的剧情。
- “第9季第6集”对应传送门关闭造成夹断及后续“护脖”改进。
- “终端速度”致敬 Valve《传送门》系列的同名概念。
- 亚以太与超以太干扰的分级依据第 7 季第 5 集情节；超以太为本 Mod 的同人扩展设定。
