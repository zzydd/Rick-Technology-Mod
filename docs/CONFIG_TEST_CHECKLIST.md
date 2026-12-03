# Rick Technology 服务器配置测试清单

## 当前执行口径（2026-12-04 核对）

1. 找到目标存档的 `serverconfig/rick_technology-server.toml`。本版开发目录实有 `run/saves/<世界>/serverconfig/` 和 `run/world/serverconfig/`，分别对应集成服务器与默认专服世界。
2. 用该存档实际生成的配置做对照。默认值为 `portalGun.closingDamageMode=NORMAL`。另行测试 MAX、OFF，最后恢复测试前的配置。
3. `portalGun.blue.overloadBreaksBlocks` 控制方块破坏。跨维能力分别看 `portalGun.green.allowCrossDimension` 与 `portalGun.gold.allowCrossDimension`。黄色越界开关是 `portalGun.gold.allowBypassesWorldBorder`。发射器半径由各自分区的 `maxRadius` 控制。
4. 用[配置设计](CONFIG_SYSTEM_DESIGN.md)、本版 ServerConfig 和统一验收面板确认操作与结果。原清单保留覆盖思路，不能照抄其中的历史键名和默认值。

## 原 12 项清单全文（历史记录）

状态：**[已实现]配置系统的配套测试清单**（2026-08-22 配置系统实施后）；当前功能验收仍以「测试任务/」统一测试面板 + 游戏内实测为准。

本清单以最少重启次数覆盖当前全部限制配置。建议在专用测试服务器中执行；单人模式也可使用，但每轮修改配置后应完全退出世界并重启客户端，确保内置服务端重新读取配置。

配置文件：`config/rick_technology-server.toml`。开发环境对应 `run/config/rick_technology-server.toml`。

## 测试准备

- 使用一份可随时重置的测试世界。
- 准备 Prototype、Rick、Evil Morty 三把满电满次数传送枪。
- 准备亚以太发射器、超以太发射器及充足 FE。
- 准备可快速切换创造/生存模式的管理员账号。
- 记下一个距离当前位置超过 2,000 格的 Prototype 目标坐标。
- 每项测试前关闭已有传送门；测试世界边界后恢复原值。

---

## 第一轮：默认配置与完整特色

保持以下默认值：

```toml
portalClosingDamageMode = "MAX"
evilMortyBypassesWorldBorder = true
prototypeOverloadBreaksBlocks = true
allowCrossDimensionPortals = true
portalDimensionBlacklist = []
maxSubAetherEmitterRadius = 1000
maxSuperAetherEmitterRadius = 5000
```

### 1. MAX 夹断伤害

1. 以创造模式让玩家与稳定传送门门面相交。
2. 按关闭键 `X`。
3. 预期：创造玩家仍被夹断并死亡，显示专属死亡消息。
4. 可额外放置一只普通生物与门面相交后关门。
5. 预期：普通生物同样死亡。

### 2. Prototype 过载破坏

1. 在普通石质地面附近，将 Prototype 目标设置为同维度且距离超过 2,000 格的位置。
2. 确保枪内具有至少一次发射所需的 FE 和传送次数。
3. 发射。
4. 预期：不生成传送门；发生过载爆炸并破坏方块；枪内 FE 与次数被清空；伤害与专属提示正常。

### 3. 跨维传送

1. 使用 Rick 枪设置另一个维度中的目标。
2. 开门并双向穿越一次。
3. 预期：两端均正常创建、强加载并可往返。

### 4. Evil Morty 突破世界边界

1. 使用 `/worldborder set 128` 临时缩小边界。
2. 将 Evil Morty 枪目标设置在边界外，例如 `X=100, Z=0`。
3. 从边界内开门并穿越，再从边界外返回。
4. 预期：黄色门可在边界外生成，玩家可以双向穿越且不会受到边界伤害。
5. 关闭传送门，暂时保留该世界边界供第二轮使用。

### 5. 发射器默认上限

1. 分别打开亚以太和超以太发射器 GUI。
2. 亚以太输入 `1000`，超以太输入 `5000` 并确认。
3. 关闭后重新打开 GUI。
4. 预期：数值分别保持为 `1000`、`5000`，能耗按实际半径刷新。

---

## 第二轮：统一收紧服务器限制

关闭服务器并修改为：

```toml
portalClosingDamageMode = "NORMAL"
evilMortyBypassesWorldBorder = false
prototypeOverloadBreaksBlocks = false
allowCrossDimensionPortals = false
portalDimensionBlacklist = ["minecraft:the_end"]
maxSubAetherEmitterRadius = 32
maxSuperAetherEmitterRadius = 64
```

重新启动服务器。

### 6. NORMAL 夹断伤害

1. 生存玩家与门面相交时关门。
2. 预期：生存玩家死亡并显示专属死亡消息。
3. 普通生物与门面相交时关门。
4. 预期：普通生物死亡。
5. 创造玩家与门面相交时关门。
6. 预期：创造玩家存活。

### 7. Prototype 禁止破坏方块

重复第一轮的 Prototype 超限操作。

预期：仍然过载、造成伤害、清空 FE 与次数并显示提示，但周围方块保持完整。

### 8. 禁止跨维但保留同维

1. 使用 Rick 枪尝试从主世界连接下界。
2. 预期：请求被拒绝，不生成门、不扣除 FE 与次数。
3. 改为主世界内的有效目标并发射。
4. 预期：同维传送仍然正常。

### 9. 维度黑名单独立验证

`allowCrossDimensionPortals=false` 不会遮蔽本项，因为本项使用末地内部的同维目标：

1. 进入末地，将 Rick 枪目标设置为末地中的另一个坐标。
2. 发射。
3. 预期：即使入口与终端都在同一维度，仍因 `minecraft:the_end` 位于黑名单而拒绝开门，且不扣费。

### 10. Evil Morty 遵守世界边界

1. 沿用 `128` 格世界边界，再次用黄色枪尝试连接边界外目标。
2. 预期：黄色枪被拒绝，不能在边界外开门。
3. 将开枪者传送到边界外，再尝试连接边界内目标。
4. 预期：黄色枪在边界外完全失效，不能从外部向内部开门。
5. 使用 `/worldborder set 59999968` 或测试前记录的数值恢复世界边界。

### 11. 发射器上限与已有数值收缩

1. 打开第一轮已设置为 `1000`/`5000` 的两个发射器。
2. 预期：现有半径已经被服务端收缩为 `32`/`64`。
3. 分别尝试输入大于上限的值并确认。
4. 关闭后重新打开 GUI。
5. 预期：最终数值仍不超过 `32`/`64`，范围索引和实际阻断范围采用收缩后的值。

---

## 第三轮：关闭夹断伤害

只需把下列选项改为：

```toml
portalClosingDamageMode = "OFF"
```

其他配置无需恢复，重新启动服务器。

### 12. OFF 夹断伤害

1. 分别让生存玩家、创造玩家和普通生物与门面相交。
2. 关闭传送门。
3. 预期：所有测试对象均不受到夹断伤害；传送门仍正常播放关闭动画和关闭音效并被移除。

---

## 测试结束后的恢复

将配置恢复为第一轮默认值并重启服务器。重点确认：

- `portalClosingDamageMode = "MAX"`
- 黄色枪重新允许突破边界。
- Prototype 过载重新允许破坏方块。
- 跨维传送重新启用且维度黑名单为空。
- 两种发射器最大半径恢复为 `1000` 与 `5000`。

## 通过标准

- 三轮共 12 项全部符合预期。
- 被拒绝的开门请求不扣除 FE 和传送次数，也不留下单端门或区块票据。
- 配置变更后日志中不持续出现 `Configuration ... is not correct. Correcting`。
- 关门后目标区块票据及时释放；配置选项不改变既定的最小 1–4 区块加载策略。
