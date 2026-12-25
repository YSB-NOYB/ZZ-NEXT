# ZZ-NEXT

zz 转接层在 **Minecraft 26.3 / NeoForge** 上的移植版，基于 NTM NEXT 26.3。modid `hbmzz_zz`，版本 `0.1.0+mc26.3`。

定位（总监 2026-12-25）：**作为 ZZCORE-NEXT（zz-core 的 26.3 移植）的前置依赖**。zz 系列不依赖 rbmkmod、不引任何内核 jar；zz-core 以外部 jar 接线，内核跑在外部接线程序里，经 ZZKernelBridge 契约接进 ZZ 主 mod，玩家在游戏内注册的方块电脑/平板终端玩 zzcore。本 mod 只带四接缝契约镜像、不带任何内核数值。

## 职责边界

- zz（建筑线）管方块；
- zz-core 管逻辑与平板/电脑终端；
- 本 mod 只做二者之间的转接（与 1.12.2 侧 HBMZZ-ZZ 同口径）。

## 结构

与 HBMZZ-ZZ（1.12.2 Forge）的四接缝镜像一一对应，原样搬运、不改语义：

| 包 | 内容 | 对应 zz-core 接缝 |
| --- | --- | --- |
| `com.hbmzz.zznext.kernel` | ZZKernelBridge / ZZKernelClock / SessionEventFan / CommandPort | KernelBridge / KernelClock / EventBus / 命令路由 |
| `com.hbmzz.zznext.config` | ZZConfigSource / ZZConfigKeys / ZZConfigLoaders | ConfigSource（只认 zz.* 转接层键） |

入口 `HbmzzZzNext`：NeoForge 构造期读 `config/hbmzz_zz.toml`，缺配置大声失败（不伪造空源、不猜默认，1.12.2 侧 4628ad0 同款教训）。不声明对 zzcore 的 mod 依赖——ZZCORE-NEXT 是纯 Java 库时声明 mod 依赖会被拒载（1.12.2 侧 c644c4f 同款教训）。

## 构建

```bash
gradle build --init-script ../_port_tools/gradle_init/mirror.gradle
```

工具链：JDK 25（`_port_tools/jdk-25.0.5.1+2`）+ Gradle 9.3 + NeoForge moddev 2.0.148，NeoForge 26.3.0.119。离线模式不可用（缺 neoform 缓存），构建需联网。产物在 `build/libs/`。

## 状态

- 44 条单测全绿（JUnit 5，headless，不碰 Minecraft 类）。
- 未部署到任何实例。
- 与 1.12.2 Forge 版 HBMZZ-ZZ 不兼容、不能混装。

## 许可

GPL-3.0-only，作者 Yang Sibo (ysb-discowave)。