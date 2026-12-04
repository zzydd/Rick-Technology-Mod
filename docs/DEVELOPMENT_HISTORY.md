# 1.21.1 NeoForge 开发历史

按时间拆分的原始记录仍包含当时的数值、失败实验、验收反馈和当时使用的路径。查现行规则请用[当前状态](PROJECT_STATUS.md)和[架构说明](ARCHITECTURE.md)。索引保持轻量，新增决策、重现过程和回归结果放入对应日期或主题文件，不能只留结论。

## 时间线

- [早期里程碑与被否决方案](history/00-overview.md)
- [2026-08-11 至 19 · 工程、视觉、能源与传送闭环](history/01-core.md)
- [2026-08-20 至 21 · BTC、极远地形和跨存档](history/02-btc.md)
- [2026-08-22 至 25 · 配置、审查、验收与图标](history/03-config.md)
- [2026-08-28 至 29 · 去除主线程等待，错开动画和区块生成](history/04-chunks.md)
- [2026-12-03 · 分段 64 位噪声、含水层与矿井修复](history/05-far-lands.md)
- [迁移前项目记忆中的产品、架构与验收记录](history/PRE_MIGRATION.md)
- [2026-12-04 · 工作树迁移、构建和验证边界](history/2026-12-04-worktree.md)
- [2026-12-04 · BTC 实体索引、光照缓存、读档坐标与极远稳定性实测](history/2026-12-04-btc-extreme-stability.md)
- [2026-12-04 · 极远死亡重生、实体存储归属、正常光照与方块同步](history/2026-12-04-btc-restore-light.md)
- [2026-12-04 · 末地坐标确认、关门误提示和跨存档紧急返回](history/2026-12-04-portal-return.md)
- [2026-12-04 · 边境之地坐标回退、主世界分层和极远穿越](history/2026-12-04-btc-far-order.md)
- [2026-12-05 · 20 亿格外的黑曜石转化与流体连锁更新](history/2026-12-05-btc-obsidian.md)
- [2026-12-05 · 极远入口隐形、旋涡抽搐与同键卸载复测](history/2026-12-05-portal-visibility.md)

## 原文与后续维护

原始时间线从头到尾按标题连续拆分。可用 `git show 11b668b:docs/DEVELOPMENT_HISTORY.md` 阅读拆分前的全文，用 `git show 11b668b:AGENTS.md` 查看原始项目记忆。迁移前的工作约定不再作为公共 Git 规则，当前规则见 `main:CONTRIBUTING.md`。

新增条目应留下触发问题的环境、现象、判断依据、采用和否决的方案、落地位置、提交与实际验证。需要反复查阅的原因和解决方法同时整理进[排错记录](TROUBLESHOOTING.md)。
