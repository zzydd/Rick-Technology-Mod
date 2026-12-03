# 工程身份、组织与注册

> 历史原文 · a9c9168 · ARCHITECTURE.md。日期、路径、规则和验证范围按记录当时理解。[架构入口](../ARCHITECTURE.md)标明现行结论。

---

# Rick Technology — 当前架构说明

> 进度树的权威设计、内部 ID 与服务端触发规则见 `docs/ADVANCEMENTS.md`。

状态：`[当前权威]`；已按 2026-08-25 代码与项目决策同步<br>
目标：Minecraft 1.21.1、NeoForge 21.1.x、Java 21<br>
当前阶段：核心功能已实现，处于发布前回归、风险收束与文档同步阶段。

> BTC 极远地形稳定性：服务器始终尊重用户配置的视距与模拟距离，不在跨越边境阈值时主动卸载或重发区块。若服务端 tick 连续停顿超过 10 秒，BTC 看门狗会记录主线程调用栈供后续精确定位。

## 1. 已确定的项目身份

- 展示名称：`Rick Technology`
- Mod ID / 资源命名空间：`rick_technology`
- Java 版本：21
- Minecraft 版本：1.21.1
- NeoForge：21.1.244
- ModDevGradle：2.0.143
- Gradle Wrapper：9.2.1
- 当前测试版本：`1.0.1`；测试完成后的正式发布目标：`1.1.0`
- Java 基础包：`cn.zzydd.mcmod.rick_technology`
- 主类：`RickPortalTechnology`
- 许可证：`All Rights Reserved`

`rick_technology` 符合小写、无空格、稳定且容易识别的原则。资源 ID 一旦进入存档后不应随意修改。

Java 代码统一放在 `cn.zzydd.mcmod.rick_technology` 下。包名与资源命名空间彼此独立，因此 Java 包保留用户指定的下划线，而注册 ID 继续使用 `rick_technology`。

项目保持非商用同人 Mod 定位，并保留 Rick、Evil Morty 等名称。模型、贴图、声音和文案仍采用原创内容，不直接提取影视素材。

## 2. 总体架构

采用“注册层、领域层、表现层”分离：

```text
NeoForge 注册与事件
        ↓
物品 / 菜单 / 实体入口
        ↓
PortalGunService（统一业务入口）
        ↓
校验 → 目标区块准备 → 干扰检查 → 原子扣费 → 创建成对传送门
        ↓
PortalEntity + PortalRenderer
```

核心约束：

- 客户端只负责输入、界面、动画和渲染，不能决定是否成功传送或扣除资源。
- 服务器是坐标、维度、FE、燃料、屏蔽范围和传送结果的唯一权威。
- 三把枪共享稳定的业务逻辑，不复制三套传送代码。
- 三把枪的 Blockbench 模型、贴图、发光材质和第一人称调校完全独立。
- 传送门不是方块，不依赖方块状态；使用实体和专用渲染器。
- 第一版不编写自定义着色器，先用透明、叠加、发光层和粒子获得可靠的跨显卡表现。
- 每次成功开启的是一对双向端点；任一端关闭时，另一端同步关闭。
- 不依赖 GeckoLib；枪使用 NeoForge 标准烘焙模型管线，传送门动画由自定义实体渲染器完成。

## 3. 代码组织基线

下列结构表达职责分层。实际包结构已按实现规模合并为 `portal`、`block/entity`、`history`、`waypoint` 等目录；未来维护应遵循职责边界，而不是机械创建尚不存在的建议包。

```text
RickPortalTechnology/
├─ art/
│  └─ blockbench/                         # 可编辑源文件，不打进运行时资源
│     ├─ prototype_portal_gun.bbmodel
│     ├─ rick_portal_gun.bbmodel
│     └─ evil_morty_portal_gun.bbmodel
├─ docs/
│  └─ ARCHITECTURE.md
├─ src/
│  ├─ main/
│  │  ├─ java/cn/zzydd/mcmod/rick_technology/
│  │  │  ├─ RickPortalTechnology.java     # 只负责装配，不放业务逻辑
│  │  │  ├─ registry/
│  │  │  ├─ component/
│  │  │  ├─ item/
│  │  │  │  ├─ gun/
│  │  │  │  └─ energy/
│  │  │  ├─ block/
│  │  │  ├─ blockentity/
│  │  │  ├─ menu/
│  │  │  ├─ network/
│  │  │  │  ├─ payload/
│  │  │  │  └─ handler/
│  │  │  ├─ portal/
│  │  │  │  ├─ entity/
│  │  │  │  ├─ service/
│  │  │  │  └─ interference/
│  │  │  ├─ config/
│  │  │  ├─ event/
│  │  │  ├─ client/
│  │  │  │  ├─ input/
│  │  │  │  ├─ model/
│  │  │  │  ├─ renderer/
│  │  │  │  ├─ screen/
│  │  │  │  └─ particle/
│  │  │  └─ datagen/
│  │  └─ resources/
│  │     ├─ META-INF/neoforge.mods.toml
│  │     ├─ assets/rick_technology/
│  │     │  ├─ models/item/
│  │     │  ├─ particles/
│  │     │  ├─ sounds/
│  │     │  ├─ textures/gui/
│  │     │  ├─ textures/item/
│  │     │  ├─ textures/particle/
│  │     │  ├─ lang/en_us.json
│  │     │  ├─ lang/zh_cn.json
│  │     │  └─ sounds.json
│  │     └─ data/rick_technology/
│  │        ├─ advancement/
│  │        ├─ damage_type/
│  │        ├─ loot_table/
│  │        ├─ recipe/
│  │        └─ tags/
│  ├─ generated/resources/                 # 数据生成输出
│  └─ test/                                # 可测试的纯逻辑与编解码测试
└─ build.gradle / settings.gradle / gradle.properties
```

不要创建 `common`、`server`、`client` 三个 Gradle 子模块。本项目规模下保持单模块，在 Java 包层面隔离客户端代码更易维护。

## 4. 注册系统设计

主类只完成以下装配：

1. 获取 Mod Event Bus。
2. 调用各 `Mod*` 注册类的 `register`。
3. 注册公共事件和配置。
4. 不引用任何客户端类。

当前注册职责：

| 类 | 注册内容 |
|---|---|
| `ModItems` | 材料、瓶装传送液、三把枪 |
| `ModBlocks` | 亚以太发射器 |
| `ModBlockEntities` | 发射器方块实体 |
| `ModEntityTypes` | `portal` 实体 |
| `ModDataComponents` | 枪的能源、燃料和目标数据 |
| `ModAttachments` | 实体传送冷却等临时/持久数据 |
| `ModDamageTypes` | `portal_severance` 伤害类型的资源键与辅助方法 |
| `ModMenuTypes` | 传送枪控制界面、发射器界面 |
| `ModParticleTypes` | 门缘、电弧、火花等粒子 |
| `ModSoundEvents` | 充能、开门、关门、拒绝、GUI 声音 |
| `ModCreativeTabs` | 本 Mod 的创造模式页签 |

非注册表事件分开处理：

- `ModCapabilities`：在能力注册事件中为三把枪公开物品 FE 能力，为发射器公开方块 FE 能力。
- `ModPayloads`：注册 C2S / S2C 自定义载荷和编解码器。
- `ModChunkTickets`：注册传送门专用 `TicketController`，管理端点区块加载与释放。
- `CommonEvents`：服务器侧交互和生命周期事件。
- `ClientModEvents`：Screen、实体渲染器、物品渲染扩展、粒子 Provider。
- `ClientGameEvents`：左键发射、关闭传送门按键和客户端表现事件。

所有注册表对象使用 `DeferredRegister` / `DeferredHolder`，不在构造函数里访问尚未完成注册的对象。
