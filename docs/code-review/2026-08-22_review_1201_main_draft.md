# 1.20.1 主模组代码审查 — 独立复核草稿（待合并定级）

> 状态：草稿 v0.1。由主会话独立复核产出，待与 4 个子代理审查结果交叉核对、按 `docs/CODE_REVIEW_STANDARDS.md` 定级后并入正式报告。
> 日期：2026-08-22。全程只读，未修改任何代码。

## 候选问题

### [严重~灾难] I-01 PortalEntity.addAdditionalSaveData 保存路径 NPE（待确认触发路径）
- 文件：`src/main/java/cn/zzydd/mcmod/rick_technology/portal/PortalEntity.java:540`
- 描述：`tag.putString("PartnerDimension", partnerDimension.toString())` 无 null 保护。`readAdditionalSaveData`（L522-523）仅在 `ResourceLocation.tryParse(...)` 非 null 时更新 `partnerDimension`，若存档缺 `PartnerDimension` 键（旧版存档/数据损坏）或实体构造后未 `configure` 即保存，`partnerDimension` 为 null → 保存时 NPE → 该实体无法写入存档（坏档/实体丢失风险）。
- 证据：读侧 `if (parsed != null) partnerDimension = parsed;`；写侧直接 `.toString()`。
- 修复方案：写侧判空（null 时写空串或跳过），读侧缺键时回退默认。
- 需核对：1.21.1 同文件是否相同/有保护；正常流程是否可能触发（createPendingPair 用 `target.dimension()` 作 partnerDimension，非 null；但读档路径存在缺键可能）。

### [严重~普通] I-02 ModNetworking.handleSetTarget 保存时无服务端校验（待对照 1.21.1）
- 文件：`src/main/java/cn/zzydd/mcmod/rick_technology/network/ModNetworking.java:82-95`
- 描述：目标 x/y/z、dimension、sourcePortalDistance 直接写入枪 NBT，无坐标范围/维度黑名单/距离范围校验。实际发射时由 `PortalPairService.open` 的 `withinWorld`/`allowsPortalDimensions` 兜底、`PortalGunData.sourcePortalDistance` 读取时 clamp。风险：恶意客户端可把任意值存入 NBT（含不可生成坐标），虽开枪时被拦，但"保存成功"提示与后续行为分离；若未来 open 路径改动遗漏校验则会放大。
- 修复方案：保存时同步校验（坐标 spawnable、维度黑名单、距离 1..32），或与 1.21.1 保持一致后按 1.21.1 处理。
- 需核对：1.21.1 `setTarget` 是否有校验（若 1.21.1 也无校验，则非对齐问题，按普通~严重自评）。

### [普通] I-03 PortalGameEvents.validYellowBorderPass 与 RickTechnologyApi.hasYellowBorderPass 逻辑重复
- 文件：`portal/PortalGameEvents.java:125-133` 与 `api/RickTechnologyApi.java:87-95`
- 描述：两处实现相同判定（evilMortyBypassesWorldBorder && 边界外 && 持久化通行证维度匹配）。重复逻辑需保持一致，一改一忘会引入越权或误伤。
- 修复方案：GameEvents 复用 `RickTechnologyApi.hasYellowBorderPass`。

### [普通] I-04 SubAetherInterference.strengthAt 每次查询全集合 removeIf
- 文件：`world/SubAetherInterference.java:31`
- 描述：每次调用先 `LOADED.removeIf(...)` 遍历全部发射器再遍历查距离。发射器数量通常很小，风险低；但被 `handleFire`/`isInterfered`/`registerLoaded` 等调用，若发射器数量大（如超以太 5000 半径密集放置）会放大。
- 修复方案：惰性清理（定时/注册时清理）或接受现状。

### [性能低] I-05 PortalGameEvents.afterLevelTick 每含门区块全高度实体查询
- 文件：`portal/PortalGameEvents.java:49-58`
- 描述：每 tick 对每个含门区块执行一次 18×18×全高度 `getEntitiesOfClass(Entity.class, ...)`。门数量少时开销低；多玩家多门时每 tick N 次大范围查询。
- 修复方案：缩小 Y 范围（门所在高度 ±16）或改用 EntityTypeTest；可接受现状。

### [普通] I-06 PortalPairService.cancelPendingPair 不清理 activePairByOwner 残留 pairId（待对照 1.21.1）
- 文件：`portal/PortalPairService.java:261-267`
- 描述：异步准备失败关闭入口门后，`activePairByOwner` 仍指向该 pairId（下次开门被覆盖；`beginClosing` 对空端点幂等安全）。状态清理不完整。
- 需核对：1.21.1 是否一致。

### [普通] I-07 EntityPortalData.yellowBorderPassDimension fallback 语义模糊 + 格式问题
- 文件：`util/EntityPortalData.java:39-42`
- 描述：解析失败 fallback `ResourceLocation.tryParse("overworld")`（单段 → `minecraft:overworld`）；键值损坏时若实体恰在 overworld 且边界外，可能误判通行证有效（低风险防御性 fallback）。另 L42 `}    public static void` 同行缩进错误（纯格式）。
- 修复方案：fallback 用明确默认或返回 Optional；修正缩进。

### [普通] I-08 PortalWaypointStore 名称长度校验用未 trim 长度（待对照 1.21.1）
- 文件：`waypoint/PortalWaypointStore.java:112-114` + `create/update` 存 `name.trim()`
- 描述：`validName` 检查 `name.length()`（未 trim），存储用 `name.trim()`——首尾空格被计入长度上限，边界语义不一致（如 31 字符 + 空格被拒）。低影响。

### [信息] I-09 [BTC_COORD] 调试日志 1.21.1 与 1.20.1 同存
- 文件：`portal/PortalTeleportService.java:76-79, 173-177, 181-184`（1.20.1）与 1.21.1 对应行
- 描述：`[BTC_COORD] Yellow traversal requested/applied/granted` 为移植原样保留（1.21.1 也有，文案一致）——非对齐问题；是否清理待用户确认（可能是 1.21.1 有意保留的调试输出）。

## 未发现问题（已核对）
- 开门事务（异步准备成功后扣费+成对创建、失败 cancelPendingPair 回滚）；维度黑名单/世界边界/引擎限制在 open 统一校验；`setRadius` 服务端 clamp；票据获取/回滚/账本/宽限清理闭环；SavedData 读写对称；EXTREME_TRANSITION ThreadLocal try/finally 配对；边界伤害双事件拦截；实体注册 clientTrackingRange(12)/updateInterval(1)；同维度非玩家 moveTo + xo/yo/zo 同步。

## 第二轮独立复核补充（2026-08-22，主会话）

### [性能低] I-10 SubAetherEmitterBlockEntity / AetherCrystalGeneratorBlockEntity getCapability 每次新建 LazyOptional
- 文件：`block/entity/SubAetherEmitterBlockEntity.java:112`、`block/entity/AetherCrystalGeneratorBlockEntity.java:209`
- 描述：`ForgeCapabilities.ENERGY.orEmpty(capability, LazyOptional.of(() -> (IEnergyStorage) this))` 每次 capability 查询创建新 LazyOptional（无 invalidate 需求、查询频率低，风险低；Forge 官方建议缓存字段）。需对照 1.21.1 是否缓存。
- 修复方案：构造时缓存 LazyOptional 字段（BE 生命周期内有效）。

### [信息] I-11 发电机掉落/恢复链路（已核对无复制）
- `AetherCrystalGeneratorBlock.getDrops`（能量 NBT）与 `onRemove`（`Containers.dropContents(asContainer())` 物品栏）内容分离、无重复；`setPlacedBy→restoreStoredState` clamp；`asContainer()` 在 onRemove 使用（非死代码）。Tooltip 用 § 参数内嵌 ✓。

### [信息] I-12 PortalGunMenu / AetherCrystalGeneratorMenu / PortalHistoryStore / PortalStyle（已核对）
- `stillValid` 校验手中枪类型+tier、`broadcastChanges` 服务端刷新 fluidData；发电机菜单服务端用真实 `items()` handler、客户端 `clientHandler()` 占位；quickMove 校验燃料/枪；`PortalStyle.byId` 有 clamp；历史 store 读写对称、防御性读取、MAXIMUM 截断、死亡克隆 copy。

