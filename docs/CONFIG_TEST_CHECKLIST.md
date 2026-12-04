# Rick Technology 服务器配置专项测试

> 状态：`[需运行验证]`  
> 适用：主模组 `1.0.1` 当前代码；正式结果写入统一测试面板。

配置文件通常位于世界/服务器的 `config/rick_technology-server.toml`；开发运行位于对应 `run/config/`。每轮修改后完整退出并重新进入世界，确保逻辑服务器重新读取配置。测试只使用可重置世界。

## 准备

- 三把满电、满次数传送枪。
- 亚以太、超以太发射器与稳定 FE 输入。
- 以太晶体发电机和三种燃料。
- 生存/创造玩家各一名；专服测试建议两客户端。
- 同维、跨维、黑名单维度、边界外及 Prototype 超限目标。

## 第一轮：默认完整特色

确认以下关键默认值：

```toml
[portal]
maxPortalOpenSeconds = 30
portalOpenTicks = 14
portalCloseTicks = 9

[portalGun]
closingDamageMode = "NORMAL"
portalOpenDistance = 5
maxPortalOpenDistance = 32
maxWaypointsPerPlayer = 100
maxPortalHistoryPerPlayer = 100
portalDimensionBlacklist = []

[portalGun.blue]
internalFE = 10000
internalPortalFluid = 10
perPortalFE = 1000
maxPortalDistance = 2000
maxRandomPortalDistance = 0
overloadBreaksBlocks = true

[portalGun.green]
internalFE = 500000
internalPortalFluid = 100
perPortalFE = 500
maxPortalDistance = 0
maxRandomPortalDistance = 0
allowCrossDimension = true

[portalGun.gold]
internalFE = 1000000
internalPortalFluid = 150
perPortalFE = 1500
maxPortalDistance = 0
maxRandomPortalDistance = 0
allowCrossDimension = true
allowBypassesWorldBorder = true
```

合并验证：

1. 三把枪容量、Tooltip 和成功开门扣费符合默认值。
2. Prototype 2,000 格内成功；超限且资源充足时爆炸、造成 40 点基础伤害、清空资源并破坏可破坏方块。
3. Rick/黄色枪跨维成功；黄色枪可越过运行时世界边界。
4. `NORMAL` 夹断普通生物、生存/冒险玩家，但不杀创造玩家。
5. 凭空开门默认 5 格；GUI 允许 1..32，越界输入立即显示夹取值。
6. 坐标点第 101 个、历史第 101 条按对应上限策略处理；历史网络仍按每页 100 条加载。

## 第二轮：收紧枪与门

一次设置：

```toml
[portal]
maxPortalOpenSeconds = 1
portalOpenTicks = 1
portalCloseTicks = 1

[portalGun]
closingDamageMode = "OFF"
portalOpenDistance = 1
maxPortalOpenDistance = 1
portalDimensionBlacklist = ["minecraft:the_end"]

[portalGun.blue]
overloadBreaksBlocks = false

[portalGun.green]
allowCrossDimension = false

[portalGun.gold]
allowCrossDimension = false
allowBypassesWorldBorder = false
```

验证：

1. 门约 1 秒自动关闭，动画仍完整收束。
2. 夹断不造成伤害，但关闭动画和声音不受影响。
3. Prototype 超限仍表现爆炸、伤害并清空资源，但不破坏方块。
4. 绿/金枪同维仍可用，跨维拒绝；末地作为任一端点均拒绝。
5. 黄色枪遵守世界边界，不获得边界外伤害豁免。
6. 凭空开门距离只能保存为 1。

## 第三轮：夹断等级

分别测试：

- `NORMAL`：普通生物和非创造玩家死亡，创造玩家存活。
- `MAX`：普通生物、生存玩家和创造玩家均按专属夹断规则死亡。
- `OFF`：所有实体不受夹断伤害。

每档都验证主动关闭、自动超时和新门替换旧门使用相同规则。

## 第四轮：发射器公式与上限

默认：

| 设备 | 容量 | 最大半径 | 16 格基准 | 模式 |
|---|---:|---:|---:|---|
| Sub-Aether | 2,000,000 FE | 1,000 | 32 FE/t | `EXPONENT` |
| Super-Aether | 100,000,000 FE | 5,000 | 64 FE/t | `EXPONENT` |

验证：

1. 半径输入低于 8 或高于配置上限，确认后输入框立即显示实际 `8..maxRadius` 值。
2. `MULTIPLE` 使用 `standard × radius/16`；`EXPONENT` 使用 `standard × (radius/16)²`，结果采用饱和整数保护。
3. Sub-Aether 关闭 Prototype/Rick 门但放行黄色门；Super-Aether 关闭全部门。
4. 红石忽略、高电平启用、低电平启用三档持久保存。
5. 发射器只依赖自身区块被加载，不强加载整个半径。

## 第五轮：发电机

默认配置：容量 2,000,000 FE，发电和单路输出均为 500 FE/t；三种燃料为 10/40/120 分钟。

验证：

1. 依据 `AetherCrystalGeneratorBlockEntity` 核对整枚燃料能否放入剩余储备空间，分别观察燃料槽、储备与 FE 缓冲。缓冲满时暂停将储备转为 FE。早期清单的“仅在当前储备耗尽后消耗下一件”保留为旧预期。
2. 枪充电和相邻设备输出都从缓冲取电，各自不超过配置速率。
3. 下调容量后重新加载，不产生负接收值或整数溢出。
4. 破坏并重新放置后，方块物品保存 FE 与燃料储备，Tooltip 数值一致。

## 第六轮：BTC 配置（安装 BTC 时）

```toml
[portalGun.gold.btc]
allowCrossSaves = true
emergencyReturnDamage = 10
emergencyReturnExtraFE = 50.0
emergencyReturnExtraPortalFluid = 10.0
emergencyReturnCooldown = 300
```

默认黄枪分别以 74,999 FE 和 150 次、1,000,000 FE 和 9 次尝试紧急返回。两者都应拒绝且两项原值不变。以 75,000 FE 和 10 次、满电满液分别成功返回，两项均应归零。修改倍率后复验启动门槛，极大倍率不能整数溢出为免费传送。

验证伤害、声音、冷却和跨存档入口。关闭 `allowCrossSaves` 后，确认扫描和挂载入口不可用且同存档黄色门仍正常。

## 恢复与通过标准

1. 删除测试配置或恢复默认值并重启。
2. 确认 GUI、Tooltip 与服务端实际值一致。
3. SP、DS-1、DS-2 结果写入统一测试面板；失败附 `latest.log`、复现坐标、配置文件和截图。
4. 只有默认、最小、最大、拒绝、重载与多人同步均通过，才可把配置系统标记为验收完成。

