# Phase 3/4 — External save mount QA

> **历史清单**　当前同一会话允许多源同时挂载。选择目标只编辑设置，最后一个玩家和门对引用释放后才保存并卸载。以下单挂载等旧步骤按当时环境理解。见 [BTC 架构](ARCHITECTURE.md)。

Use disposable test saves first. This feature deliberately writes to the selected source save and creates no backup.

1. Create two saves in the BTC development client's same `saves` directory with the exact same Minecraft and mod set.
2. Enter save A, hold the Evil Morty gun, open its settings, and verify the dimension row is split into two inline
   buttons: `当前存档` and the current dimension.
3. Repeatedly click the save button. Verify it cycles directly through `当前存档 → compatible save B → ...` without
   opening another screen; the current save is absent from the external candidates and incompatible/locked saves are skipped.
4. Select save B and immediately cycle its dimension button. Verify all dimensions pre-scanned when the gun GUI opened
   are available without another scan, then confirm that the portal-gun dimension field receives a synthetic
   `rick_technology_btc:external/...` target.
5. Set coordinates known to be safe in B, confirm the gun settings, open the yellow portal and traverse both ways.
6. In B, place and break a distinctive block and move an existing entity. Return, close the portal, quit A normally,
   then open B directly and verify those changes persisted.
7. While B is mounted press `O`. Verify the upper 36 slots match the same UUID in B, the lower slots are A's current
   inventory, shift-click works both ways, and reopening reflects changes. For a UUID without B data, verify an empty
   upper inventory and that merely opening/closing creates no file.
8. Mount a third compatible save C. Verify any B portal closes, switching succeeds, B's `session.lock` is released, and
   the gun now targets C. Also switch while standing in B and verify the player is returned to A before B unloads.
9. Verify F2 still performs emergency return only with a portal gun in the main hand and clears its FE/uses.
10. Start a dedicated server and verify the save selector/mount request is unavailable and cannot mount server folders.

If mounting fails, preserve `run/client/logs/latest.log` and the source save's `level.dat`; do not repeatedly force-load
the source until the logged rejection or exception is understood.
