# 扩展模组架构（rick_technology_expansion）

> 状态：仅设计。三个实验性功能统一由一个独立扩展模组承载，主模组零 Mixin、零改动。

## 为什么是"独立扩展模组"而不是"并入主模组"

已核实：主模组当前**完全没有使用 Mixin**（build.gradle、resources、Java 源码均为零引用），是纯 Forge 事件/API 实现。三个功能全部需要 Mixin 且性质相同（引擎级"放宽限制"），不存在"安全稳定 vs 有风险"的天然分界——引入 Mixin 本身就是主模组从无到有的架构变化。

因此采用用户提议的架构方向：

- **主模组保持纯事件/API**：发布面不变、服务器管理员审查成本不变、无 refmap/注解处理器/mixin 兼容面；
- **扩展模组统一承担全部 Mixin 基建与风险**：`mixins.<modid>.json`、refmap、注解处理器、mixin 冲突排查都收在扩展模组里；
- **未来同类"史无前例"功能继续收进扩展模组**，主模组不因实验功能膨胀；
- 扩展模组**运行时依赖主模组**（mods.toml 声明），可独立选装/卸载（卸载后主模组行为与现状完全一致）。

## 工程结构（同一仓库内独立子工程）

```
D:\MinecraftDev\RickPortalTechnology-1.20.1\
├── build.gradle / settings.gradle / gradlew / .tools / .gradle-home   ← 主模组（不动）
└── expansion\
    ├── build.gradle            ← 独立 ForgeGradle 工程（Forge 47.4.22 + FG [6.0,6.2) + Java 17）
    ├── gradle.properties       ← modid=rick_technology_expansion
    ├── gradlew / gradle/wrapper（复用主模组 wrapper 8.8）
    └── src\main\
        ├── java\cn\zzydd\mcmod\rick_technology_expansion\...
        ├── resources\META-INF\mods.toml
        ├── resources\mixins.rick_technology_expansion.json
        └── resources\assets\rick_technology_expansion\lang\zh_cn.json / en_us.json
```

要点：

- 扩展模组对主模组的依赖用 **compileOnly + 运行时注入**：`compileOnly(files("../build/libs/<主模组>.jar"))` 或发布到项目内本地 maven（`.m2-local/`）；mods.toml 声明 `[[dependencies.rick_technology_expansion]]` 的 `modId="rick_technology"`、`mandatory=true`、`versionRange="[1.0.0,)"`；
- 扩展模组不重新引入主模组的注册表/资源，只引用其**公开类**（`EntityPortalData`、`PortalGunTier`、`ServerConfig` 判定常量等，均已 public）；
- 语言文件独立命名空间 `rick_technology_expansion`，不覆盖主模组词条。

## Mixin 配置（Forge 1.20.1）

```gradle
// expansion/build.gradle 关键片段
mixin {
    add sourceSets.main, "mixins.rick_technology_expansion.refmap.json"
    config "mixins.rick_technology_expansion.json"
}
dependencies {
    annotationProcessor "org.spongepowered:mixin:0.8.5:processor"
    compileOnly "net.minecraftforge:forge:1.20.1-47.4.22:userdev"  // 复用主模组同款坐标
}
```

- `mixins.rick_technology_expansion.json` 位于 jar 根，声明 client/server 两个 mixin 包；
- **加载机制**：Forge 1.20.1 启动时收集 mod jar 的 mixin 配置（FML 的 mixin 发现）；实施第一步先在开发客户端验证 mixin 是否被应用（日志中应出现 mixin 应用行），若不自动发现则补 `MixinConnector` 或调整配置路径——以实测为准；
- 双端区分：客户端 mixin（`MultiPlayerGameMode`、`LevelRenderer`、`PortalGunScreen`）放 client 包；服务端/通用 mixin（`ServerGamePacketListenerImpl`、`ServerLevel`、`Level`、`MinecraftServer`）放 common/server 包。

## 扩展模组 mixin 总清单（三个功能合计）

| 目标类（官方映射） | 功能 | 改动 |
|---|---|---|
| `MultiPlayerGameMode#startDestroyBlock` | 1、2 | 授权时跳过 `isWithinBounds` |
| `MultiPlayerGameMode#continueDestroyBlock` | 1、2 | 同上 |
| `LevelRenderer#renderWorldBorder` | 1 | 授权时跳过边界警示渲染 |
| `ServerLevel#mayInteract` | 1 | 授权时返回 true |
| `ServerGamePacketListenerImpl#clampHorizontal` | 2 | ±3.0E7 → ±Integer.MAX_VALUE（按玩家分流） |
| `Level#isInWorldBoundsHorizontal` | 2 | ±30000000 → Integer.MAX_VALUE |
| `MinecraftServer#createLevel`（新增辅助方法） | 3 | 运行时创建 ServerLevel |
| `PortalGunScreen`（主模组类） | 3 | 邪莫枪加存档选择按钮、维度按钮候选项扩展 |
| `MinecraftServer`（或 `PlayerList`）生命周期接入 | 3 | 新建维度纳入 tick/保存/关闭 |

> 功能 3 的 mixin 以"新增方法/字段"为主（`@Inject`/`@Shadow` 或新增 public 方法），尽量不改写现有方法体，降低回归风险。

## 与主模组的集成点（零改动原则）

| 集成点 | 方式 |
|---|---|
| 黄枪授权状态 | 读取 `EntityPortalData`（`yellow_border_pass_dimension`）+ 服务端同款判定；不新增主模组 API |
| 跨维传送 | 扩展模组自带 `ITeleporter`（参照主模组 `PortalTeleportService` 模式），用原版 `Entity#changeDimension`；不调用主模组服务 |
| 区块票据 | 扩展模组自行 `ForgeChunkManager.forceChunk`；不碰主模组 `PortalTicketLedger` 账本 |
| GUI | mixin 主模组 `PortalGunScreen`（mixin 自己的类合法）；主模组类不加扩展点 |
| 语言/配置 | 独立命名空间与 ForgeConfigSpec |

## 网络

扩展模组独立 SimpleChannel（通道名 `rick_technology_expansion:main`，版本 "1"），与主模组通道隔离；报文见 [03_cross_save_portal.md](03_cross_save_portal.md)。淡 HUD 纯客户端事件，无网络。

## 风险与兼容策略

| 风险 | 等级 | 对策 |
|---|---|---|
| mixin 与其它 mod 冲突（target 类被多方修改） | 中 | 全部用 `@Redirect`/`@Inject` 最小注入点，不重写方法；refmap 走 reobf 后仍可混淆（保守混淆策略同主模组发布链） |
| 引擎级放宽引入未知行为（30M+ 红石/光照等） | 中 | 专项测试清单；`evilMortyMaxDistance` 安全阀 |
| 功能 3 写坏存档 B | 高 | `session.lock` 检查 + 挂载前备份提示 + `allowWriteBack` 配置 |
| 客户端维度列表与服务器不一致 | 中 | 扩展模组自行合并列表（不依赖原版同步） |
| Forge 大版本升级（1.21+） | 高 | 扩展模组独立版本线，随目标 MC 版本维护；主模组迁移不受影响 |

## 发布与选装

- 扩展模组独立 JAR，随主模组发布页面提供"可选扩展"；mods.toml 强制依赖主模组 `[1.0.0,)`；
- 不安装扩展模组时主模组行为与现状完全一致；
- 沿用主模组发布链（ProGuard 保守混淆 + 签名）时，mixin 需保留 refmap（`mixin { ... }` 的 refmap 产物随 jar 打包，混淆映射与主模组发布流程同套）。

## 建议实施顺序

1. 扩展模组骨架：独立工程 + mixin 配置验证（开发客户端日志确认 mixin 生效）；
2. 功能 1（边界外交互 + 红屏删除）——mixin 最少、风险最低；
3. 功能 2（int 全范围 + 淡 HUD）——与功能 1 共用客户端 mixin；
4. 功能 3（跨存档）——单独排期，大工程。

每个阶段沿用主模组"构建 + 专用服务器 + 开发客户端 + 游戏内验收"的验证节奏。
