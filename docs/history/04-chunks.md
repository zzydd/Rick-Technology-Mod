# 2026-08-29 · 临时票据、源端校验和被替代方案

> 历史原文 · 3f3a456 · DEVELOPMENT_HISTORY.md。日期、路径、规则和验证范围按记录当时理解。[历史索引](../DEVELOPMENT_HISTORY.md)标明现行结论。

---

## 对齐 1.21.1 区块准备重构与 Rick 源端守卫（2026-08-29）

- 区块准备从 `prepareChunksSequentially`（串行 getChunkFuture + orTimeout）改为**临时票据驱动 `ChunkPreparation`**（对齐 1.21.1 8-28 重构）：`ModChunkTickets` 补 `acquire/releasePreparationTickets`（ForgeChunkManager 非 ticking 票据，对应 1.21.1 `PORTAL_PREPARATION` TicketController）；`ChunkPreparation` 以临时票据启动目标区块生成，`tick()` 仅用 `getChunkNow` 观察已完成的 FULL 区块（不阻塞服务器线程），60 秒超时，`cancel/fail` 幂等释放票据。
- 准备生命周期接入会话：pending 准备按 pairId 登记 `chunkPreparationByPair`；`finishChunkPreparation`（whenComplete finally 幂等清理 + 释放票据）、`cancelChunkPreparation`（关闭/停服时取消并清 pending 所有者）；`beginClosing` 与 `beginServerShutdown` 先取消在途准备。
- 目标缺失区块探测改为 `getChunkSource().getChunkNow(...) == null`（对齐 1.21.1，替代 `hasChunk`）。
- **Rick 枪源端守卫**：`PortalPairService.open` 补 Rick 枪位于外部存档源维度时拒绝开火；`ModNetworking.fire` 补同一检查并显示 `rick_gun_external_disabled`（zh/en 补该语言键）；`setTarget` 的非黄枪拒绝外部目标校验 1.20.1 已有。
- 随机坐标尾部兜底 y 改 `randomInclusive`（对齐 1.21.1 的 long 采样上限语义）。
- `Endpoint` record 补 `entityId()`（1.21.1 源码对齐，无调用者）。
- 验证：`gradlew.bat build` 通过（主模组 + BTC）；jar 已装入 1.20.1-Forge_47.4.12 mods（旧版备份 `_old_before_fix/`）；git 提交 `2155245`。

## 被替代方案

- **实验性扩展设计**（`docs/experimental_features/`，2026-08-17 设计）已由实际移植的 BTC 子工程取代：边界突破、距离限制放宽、跨存档挂载均已实装为 BTC Mixin。
- **传送液 Potion/酿造方案**：改为普通物品合成 + 双持装填（副手持枪、主手持液右键）。
- **1.21.1 运行目录**（`测试客户端/`、`测试服务端/`、`成品/`）已弃用并加入 `.gitignore`。
