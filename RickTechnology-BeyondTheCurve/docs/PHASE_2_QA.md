# Phase 2 QA — 当前极端坐标专项回归

> 状态：`[需运行验证]`。紧急返回规则已按当前代码更新；极端坐标只使用可丢弃或用户自行备份的存档。

## Emergency return

1. Open Controls and verify “Emergency Return to Respawn Point” exists under the expansion category and defaults to `F4`.
2. Put a portal gun with at least 10 times the tier's normal portal-fluid cost and 50 times its normal opening FE cost in the main hand, set a bed or respawn-anchor spawn, move elsewhere, and press the key.
3. Verify the player reaches that respawn point, only the configured costs are deducted, 10 points of configured emergency damage are applied, and the gun receives a 300-second vanilla item cooldown.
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
7. Confirm no new structures, ores, trees, vegetation or normal mob-generation content appears in newly generated modern Far Lands chunks. Existing chunks are not part of this check.
8. Close all portals, save and return to title, then reopen the test save. Confirm the save remains listed and loads. If the integrated server crashed during an experiment, fully close every development-client JVM before judging a temporarily locked save as missing.
9. If the client crashes, freezes during saving, or leaves a portal request permanently pending, preserve `latest.log` and the crash report. Include all `[BTC_FARLANDS]` entries and the first exception that follows them. Record the result in the unified test panel.

## Continuous virtual precision mapping

Use previously ungenerated coordinates; BTC never rewrites an existing chunk. Test a wall with the other horizontal axis near zero, then test a corner with both axes at the same distance:

| Purpose | Wall target | Corner target |
|---|---|---|
| Mapping begins | `X=33554432, Z=0` | `X=33554432, Z=33554432` |
| Early progression | `X=134217728, Z=0` | `X=134217728, Z=134217728` |
| Packed-section regression | `X=536870912, Z=0` | `X=536870912, Z=536870912` |
| Late progression | `X=1073741824, Z=0` | `X=1073741824, Z=1073741824` |

The effect now strengthens continuously rather than switching between named bands. At the packed-section regression coordinate, verify in particular that the destination chunks become visible, the old portal can close, entities continue updating and a new portal can be opened. Later coordinates may become mostly solid, empty, strongly repeated or visually unstable. A normal generation exception should be rate-limited under `[BTC_FARLANDS]` and degrade that stage instead of wedging the portal request. The signed-int endpoint has no artificial safety exclusion; do not use an important unbacked-up test world when exploring it.

Expected limitation: `VirtualMachineError`, native/render-driver failure and arbitrary third-party generator corruption cannot be safely recovered with Java exception handling and are not swallowed.
