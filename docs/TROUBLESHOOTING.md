# Forge 1.20.1 踩坑记录

[开发历史](DEVELOPMENT_HISTORY.md)保留了原始移植步骤、测试和结论。这里按故障现象检索，注明哪些仅在正式游戏环境中暴露。

## 开发客户端正常，正式包 Mixin 注入失败

**现场**　2026-08-25，BTC 在生产 SRG 命名域找不到目标成员。开发启动成功掩盖了问题。

**根因与修复**　当时的 Mixin 0.8.5 注解处理器未为相关 @Shadow 生成 refmap 条目。7 处改为 @Accessor/@Invoker。保持 MixinConnector 的清单注册、Mixin 类 class 60，以及开发环境对 `createSrgToMcp/output.srg` 的 refmap 回映射。

**复查**　查看 BTC 构建的 `reobfJar` 输出、清单、`rick_technology_btc.mixins.json` 和 `rick_technology_btc.refmap.json`。文件存在只能说明打包链路，仍需在目标 Forge 补丁上触发对应功能。见[生产包修复](history/03-production.md)。

## 开发编译通过，游戏抛出 NoSuchFieldError

开发 Forge 47.4.22 提供的 `MapColor.DEEPSLATE` 在实测的 47.4.13 上不可用。改用 1.20.1 原版存在的 `MapColor.COLOR_GRAY` 后恢复启动。再次遇到字段或方法缺失时，对照崩溃实例实际加载的 Forge 补丁、命名域与 JAR 来源，记录实际版本号。安装目录的名字不足以证明加载器版本。

## 构建 BTC 后主模组包异常

本机原有成品复制脚本的记录指出，单独构建 BTC 可能经 `compileOnly project(':')` 触发主模组普通 `jar`，覆盖 `build/libs` 中的文件。交付时完整构建两模块，确认各自的 `reobfJar` 成功并取各自 `build/reobfJar/output.jar`。两个源文件都叫 `output.jar`，复制时先区分工作目录和 Mod ID。未跟踪的复制脚本不属于其他设备构建的前置条件。

## 工作树迁移后找不到 JDK、缓存或启动类

**现场**　原 `gradle.properties` 持有旧目录的绝对 Java 路径。一次普通构建也没有更新所有 `build/classpath/*minecraftClasspath.txt`。早期复制的 IDEA 工程还保留过 NeoForge 的 `devlaunch.Main` 配置。

**处理**　Windows 使用版本根 Wrapper，JDK 17 在 `.tools/jdk-17`，缓存默认放在 `.gradle-home`。IDEA 需独立选择本版 JVM 和 Gradle 用户目录。运行 `.\gradlew.bat :genIntellijRuns :RickTechnology-BeyondTheCurve:genIntellijRuns` 刷新本地文件。离线缺少 `srgutils-0.4.11.jar` 时，先允许已有构建依赖正常解析。无需修改依赖版本。

**证据**　2026-12-04 完整构建与两个生成任务通过，主工程 4 份、BTC 3 份 classpath 均已更新。未启动游戏。见[迁移日志](history/2026-12-04-worktree.md)。

## 配置修改无效、外部存档加载失败

- **配置**　检查实际世界里的 `serverconfig/rick_technology-server.toml`。旧清单中的顶层键和默认 MAX 属于早期设计。当前默认 `closingDamageMode=NORMAL`，跨维开关按枪型区分。
- **外部世界**　早期直接解码存档遇到 `Not a registry ops`。`ExternalWorldManager` 读取时必须使用包含注册表上下文的 RegistryOps。加载前核对数据版本、内容模组、会话锁。用可丢弃的副本复验多源挂载和最后一个引用释放。详见[移植记录](history/01-port.md)。
- **游戏测试**　早期 GameTest 用例依赖独立配置，常规构建显示 `NO-SOURCE` 时不会执行。保留的[测试设施说明](../自动化代码测试/README.md)记录注册与测试夹具问题，当前配置处于断开状态。
