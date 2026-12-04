# 2026-08-25 · 生产映射、补丁差异与图标

> 历史原文 · 25453df · DEVELOPMENT_HISTORY.md。日期、路径、规则和验证范围按记录当时理解。[历史索引](../DEVELOPMENT_HISTORY.md)标明现行结论。

---

## 生产 jar 验证与修复（2026-08-25）

- **BTC 注入失败**：Mixin 0.8.5 注解处理器不为 @Shadow 字段/方法生成 refmap 条目 → 生产（srg 域）找不到；修复为 7 处 @Shadow 改 **@Accessor/@Invoker**（映射正常生成）。1.21.1 生产为 mojmap 域不受影响。
- **主模组崩溃**：`MapColor.DEEPSLATE`（1.21 新增字段，1.20.1 原版无；dev 47.4.22 patch 有、游戏 47.4.13 无）→ 改 `MapColor.COLOR_GRAY`。
- 教训：**1.20.1 产物 jar 必须用真实游戏 Forge 版本（47.4.13）验证**，dev 环境不能代表生产。

## 图标物品、成就图标与模组图标（2026-08-25）

- 对齐 1.21.1 新增 3 个内部图标物品 `blue/green/yellow_portal_icon`（不加入创造页签、无配方）；3 个成就图标改为对应颜色图标。
- 模组图标（logoFile）：主模组=绿色传送门、BTC=金色传送门（两版同步）。
