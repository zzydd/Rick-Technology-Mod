# 1.20.1 Forge 开发历史

按时间拆分的原始记录仍包含当时的数值、失败实验、验收反馈和当时使用的路径。查现行规则请用[当前状态](PROJECT_STATUS.md)和[架构说明](ARCHITECTURE.md)。索引保持轻量，新增决策、重现过程和回归结果放入对应日期或主题文件，不能只留结论。

## 时间线

- [2026-08-17 至 21 · Forge 移植、BTC 和运行时适配](history/01-port.md)
- [2026-08-22 至 24 · 代码审查、配置、测试设施](history/02-config.md)
- [2026-08-25 · 生产包映射、Forge 补丁差异与进度图标](history/03-production.md)
- [2026-08-29 · 区块准备、Rick 源端守卫、被替代方案](history/04-chunks.md)
- [迁移前项目记忆中的产品、架构与验收记录](history/PRE_MIGRATION.md)
- [2026-12-04 · 工作树迁移、构建和验证边界](history/2026-12-04-worktree.md)
- [2026-12-05 · 对齐 1.21.1 的传送门和边境之地](history/2026-12-05-neoforge-parity.md)

## 原文与后续维护

原始时间线从头到尾按标题连续拆分。可用 `git show 3f3a456:docs/DEVELOPMENT_HISTORY.md` 阅读拆分前的全文，用 `git show 3f3a456:AGENTS.md` 查看原始项目记忆。迁移前的工作约定不再作为公共 Git 规则，当前规则见 `main:CONTRIBUTING.md`。

新增条目应留下触发问题的环境、现象、判断依据、采用和否决的方案、落地位置、提交与实际验证。需要反复查阅的原因和解决方法同时整理进[排错记录](TROUBLESHOOTING.md)。
