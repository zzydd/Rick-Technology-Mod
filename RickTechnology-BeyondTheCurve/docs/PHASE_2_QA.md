# Phase 2 QA — 当前极端坐标专项回归

> 状态：`[需运行验证]`。紧急返回规则已按当前代码更新；极端坐标只使用可丢弃或用户自行备份的存档。

## 实体区段与光照交界回归

1. 在全新主世界用黄门抵达 (33,554,500, 300, 0)。视距至少 8，确认客户端实际接收区块 (2,097,151, −1)。暂停保存、返回标题、重进，核对水平坐标。服务端和客户端均不应出现 `getChunkSections` 区间反转。
2. 在该区块放置跨越不同高度的持久实体，包含 Y=−8。保存后卸载、重新加载并重启，逐个核对身份、坐标与数量。尤其检查 X/Z 是否变成 ±30,000,512。
3. 在 (33,554,423, −7, −8) 和 (33,554,501, 291, 4) 的封闭小室放置荧石，东侧留空。对照两端的方块状态和亮度。光源和东侧应为 15、14，遮挡处为 0。重启后再次读取，移除光源并等待更新后应为 0、0。重复放置和移除，确认不用退出重进才能看到变化。
4. 正边界之后继续探测 (−33,554,433, −1)，检查光照工作线程和保存完成日志。再测 X/Z 相差 67,108,864 格的同键区块。只运行生成探测不能代替开门、收包与重载。

5. 在 X=33,554,500 附近分别测试合法黄门玩家同维度死亡重生、无授权和跨维度对照。记录重生后第一 tick 与稳定后的玩家位置和授权状态。
6. 存放不移动的普通生物、盔甲架和掉落物。核对区块卸载与服务器重启前后的 UUID、Pos 及实体区域文件，分别测试真实位置不同而压缩键相同的区块。

[首次专项结果](../../docs/history/2026-12-04-btc-extreme-stability.md)和[实体与光照复测](../../docs/history/2026-12-04-btc-restore-light.md)记录了实测范围和剩余的流体、可见性问题。

## Emergency return

1. Open Controls and verify “Emergency Return to Respawn Point” exists under the expansion category and defaults to `F4`.
2. Put a portal gun with at least 10 times the tier's normal portal-fluid cost and 50 times its normal opening FE cost in the main hand, set a bed or respawn-anchor spawn, move elsewhere, and press the key.
3. Verify the player reaches that respawn point with zero FE and zero portal fluid in the used gun, takes the configured 10 points of damage and receives a 300-second item cooldown. Repeat with surplus resources. Below either threshold, verify both balances remain unchanged and no cooldown starts.
4. During cooldown verify right-click can still open settings, while firing and repeated emergency return are rejected. Break or obstruct the respawn block after cooldown and repeat; verify vanilla fallback spawn behavior and no crash.
5. Put the gun in the off hand and press the key; verify nothing happens and no resources are cleared.
6. Repeat on a dedicated server with both mods installed on client and server.

## Extreme coordinates

1. Fully charge and fuel the Evil Morty gun. Set a target just beyond `X=30,000,000` (for example `30,000,128`) in a test world and open a yellow portal.
2. Verify the pair is allowed to prepare/open rather than being rejected by the parent Mod's engine-bound check.
3. Cross the portal and verify the player is not snapped back to exactly `30,000,000` on the next movement packet.
4. Walk, place and break a block if terrain/chunks are usable there, then use the emergency-return key.
5. Repeat for negative X and positive/negative Z.
6. Repeat with Rick and Prototype guns and verify their vanilla/parent limits remain unchanged.
7. Try values progressively closer to signed-int limits only in a disposable test world. Rendering, terrain, collision and packed-position faults are expected; a hang or crash should be recorded with the exact coordinate and log.
# Experimental modern Far Lands QA

> Use a disposable or manually backed-up test save. Beyond the Curve does not create backups.

1. Start with both `rick_technology` and `rick_technology_btc` installed. Confirm an ordinary newly generated chunk near spawn still contains normal structures, ores, vegetation and mobs.
2. With a charged and filled Evil Morty portal gun, set the target to the same dimension at `X=33554432`, a reasonable Y such as `100`, and `Z=0`. Open the portal and wait for the destination preparation state to finish.
3. Cross the portal. Terrain may be walls, seams, broken surfaces, empty/partial chunks or other precision artifacts. Those are expected. Confirm the client and integrated server stay alive and the portal request eventually completes or safely refuses.
4. Inspect `run/client/logs/latest.log` for `[BTC_FARLANDS]`. A warning means that stage was skipped and its partial chunk was retained; it is useful diagnostic evidence, not by itself a failed test.
5. Repeat at `X=-33554432`, then with Z beyond both positive and negative thresholds. Confirm the threshold works on either axis.
6. Repeat in the Nether, End and one available mod dimension. The exact terrain differs by generator; failure may degrade to a partial or empty chunk, but must not leave portal control and world saving permanently stuck.
7. Structures, ores, trees, vegetation and mobs may now generate in modern Far Lands chunks. Record any `[BTC_FARLANDS]` stage warning with its exception; known overflow causes should be fixed at their source rather than suppressed.
8. Close all portals, save and return to title, then reopen the test save. Confirm the save remains listed and loads. If the integrated server crashed during an experiment, fully close every development-client JVM before judging a temporarily locked save as missing.
9. If the client crashes, freezes during saving, or leaves a portal request permanently pending, preserve `latest.log` and the crash report. Include all `[BTC_FARLANDS]` entries and the first exception that follows them. Record the result in the unified test panel.

## 20 亿格处的水和岩浆

1. 在隔离世界中分别沿正负 X、正负 Z 放置水桶和岩浆桶。岩浆源的轴坐标绝对值依次为 1,999,999,999、2,000,000,000、2,000,000,001，另一轴接近零。第一处应生成黑曜石，后两处不应生成。交换放置顺序，并让水和岩浆源位于边界的不同侧。
2. 等流体更新后核对服务端和客户端方块。普通水流仍可扩散。检查流动岩浆遇水生成圆石以及灵魂土上岩浆遇蓝冰生成玄武岩，确认直接放置黑曜石不受影响。
3. 在渐消区激活新区块，检查 Y=−54 的水与 Y=−55 的岩浆交界、黑曜石转化事件、`BTC_STALL` 和连锁邻居更新超限。仅请求 FULL 区块不足以触发完整后处理。对照点和测试口径见[实测记录](../../docs/history/2026-12-05-btc-obsidian.md)。

## 64-bit noise-coordinate layers

Use a fresh world; BTC never rewrites an existing chunk. On a dedicated or integrated server, `/rtbtc probe <x> <z>` (permission 4) generates the chunk and logs `[BTC_PROBE]` with the noise coordinate, surface height and block composition. Then verify visually with the Evil Morty gun:

| Real X (Z=0) | Expected |
|---|---|
| `33,554,400` → `33,554,432` | Wrapped terrain gives way to the first wall. There is no second wall reset at 100 million. |
| `399,998,000` → `400,002,000` | The selector changes with little visible difference. |
| `699,999,920` → `700,000,200` | The noise coordinate increases by 280. There is no restart at 700 million. |
| `799,998,000` → `800,002,000` | Inspect the stretched caves below the surface. Trees may still grow above them. |
| `1,399,998,000` → `1,400,002,000` | Pillars fill part of the cave network. |
| `2,000,000,000` → `2,000,200,000` → `2,001,000,000` | Sample several Z columns to see the gradual loss of terrain. |
| `2,050,000,000`, `2,100,000,000`, `2,147,483,000` | Deep fade. Check for water over lava and verify that the first wall does not return. |

Repeat on negative X and both Z directions. At the four offset changes (399, 799, 1,399 and 1,999 million blocks), compare the noise coordinates on both sides. The magnitude must jump forward and retain the block's position within its chunk. Inside each band the step is one block. The old coordinates and measurements are preserved in the [comparison](../../docs/history/2026-12-04-btc-far-order.md).

Verify that the HUD shows only the applicable boundary warning, with no noise-coordinate line or second background panel. Check noise coordinates in the probe output. Also confirm `X=33,554,416` (guard chunk, wrapped terrain noise) and a few points between `±1,073,741,824` and `±2,147,483,000` generate without `[BTC_FARLANDS]` warnings.

Expected limitation: `VirtualMachineError`, native/render-driver failure and arbitrary third-party generator corruption cannot be safely recovered with Java exception handling and are not swallowed.
