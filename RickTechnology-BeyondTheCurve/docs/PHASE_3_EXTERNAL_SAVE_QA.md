# Phase 3/4 — External save mount QA

> 状态：`[需按当前多挂载规则回归]`。外部存档直接实时写回，不复制、不自动备份。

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
8. From A or while standing in B, target and open a portal to a third compatible save C. Verify selecting C only edits the gun target; B remains mounted while a player or active portal still references it. Verify B is saved and its `session.lock` is released only after no player and no active portal references B.
9. Travel from the Overworld in A to the End in A at Y=300, change just X/Z, then open portals to B and C at the same Y. Verify that F4 requires the configured minimum resources in the main-hand gun (default 10 uses and 50 times the opening FE). A successful return clears all FE and fluid in that gun, applies configured damage and cooldown, and releases unused mounts. Confirm a subsequent visit can mount B again.
10. Start a dedicated server and verify the save selector/mount request is unavailable and cannot mount server folders.

If mounting fails, preserve `run/client/logs/latest.log` and the source save's `level.dat`; do not repeatedly force-load
the source until the logged rejection or exception is understood. Record the complete result in the unified test panel.
