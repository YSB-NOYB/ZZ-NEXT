/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext;

import com.hbmzz.zzcorenext.config.ConfigSource;
import com.hbmzz.zznext.client.ZzClient;
import com.hbmzz.zznext.config.ZZConfigKeys;
import com.hbmzz.zznext.config.ZZConfigLoaders;
import com.hbmzz.zznext.config.ZZConfigSource;
import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * HbmzzZzNext — NeoForge 入口（26.3 移植的接线步壳）。
 *
 * <p>职责边界与 1.12.2 侧 HbmzzZz 完全一致（总监 2026-12-24）：zz 管建筑方块，
 * zz-core 管逻辑与终端，本 mod 只做中间转接。入口只负责两件事：
 * <ul>
 *   <li>构造期：读 {@code config/hbmzz_zz.toml}，把 zz.* 键喂给
 *       {@link SessionEventFan}（事件呈现面）和 {@link CommandPort}（命令路由）；</li>
 *   <li>缺配置大声失败——不伪造空源、不静默猜默认（1.12.2 侧 4628ad0 的教训）。</li>
 * </ul>
 *
 * <p>与 1.12.2 侧的差别只有平台接线：NeoForge 没有 preInit/init 事件对，
 * 配置走 {@link FMLPaths} 的 config 目录（26.3 惯例），日志走 SLF4J。
 * 接缝语义零改动。
 *
 * <p>本壳不声明对 zzcore 的 mod 依赖——ZZCORE-NEXT 到位前，zz-core 是纯 Java
 * 库（无 @Mod），声明 mod 依赖会让加载器找不到目标 mod 直接拒载（1.12.2 侧
 * c644c4f 同款教训）。ZZCORE-NEXT 落地后按它的 modid 再谈 required-after。
 *
 * <p>STRUCTURE ONLY：不碰 GameSession 状态机（状态在 zz-core，转接层
 * 复制它就是两个真相源），也不碰未裁定语义（scram 顺序 / detach 清注册 /
 * 重复 loss 归 zz-core 主线）。
 */
@Mod(HbmzzZzNext.MODID)
public class HbmzzZzNext {

    public static final String MODID = "hbmzz_zz";
    public static final String VERSION = "0.1.0+mc26.3";

    public static final Logger LOGGER = LoggerFactory.getLogger("HBMZZ-ZZ-NEXT");

    /** 转接层的两条接缝（ZZCORE-NEXT 接线前是空转的，事件/命令经这里转手）。 */
    public static SessionEventFan events;
    public static CommandPort commands;

    /** 会话配置（含 zzcore 三键 + zz 转接两键 + tick 键）；缺会话配置时为 null。 */
    private static ConfigSource sessionConfig;

    public HbmzzZzNext(IEventBus modBus, ModContainer container) {
        LOGGER.info("ZZ-NEXT loaded on MC 26.3 / NeoForge: adapter seam between zz blocks and zz-core logic");

        events = new SessionEventFan();
        commands = new CommandPort();

        Path config = FMLPaths.CONFIGDIR.get().resolve("hbmzz_zz.toml");
        ZZConfigSource cfg = loadConfig(config);
        // 配置接线：zz.* 键喂给呈现面与命令口；缺失键大声失败（不猜默认）
        ZZConfigLoaders.wireEventSinks(events, cfg);
        ZZConfigLoaders.wireCommandTargets(commands, cfg);
        LOGGER.info("ZZ-NEXT wiring: {} event sink(s), {} command target(s)",
                ZZConfigLoaders.eventSinks(cfg).size(),
                ZZConfigLoaders.commandTargets(cfg).size());

        // 会话配置（可选）：三会话键 + tick 键在位时合并成 zz-core ConfigSource，
        // 客户端启动接线用；缺了不硬失败（纯转接层仍可跑），终端界面等接线步补。
        sessionConfig = loadSessionConfig(cfg);

        // 客户端：终端内容注册 + 会话运行时 + tick 驱动（构造期即可——注册走
        // modBus，不依赖客户端资源）。dist 判断用加载器环境事实，不猜。
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            ZzClient.setup(modBus, container, cfg, sessionConfig);
        }
    }

    /** 合并会话配置：zzcore 三键（zz-core ConfigSource 解析）+ zz 两键 + tick 键。 */
    private static ConfigSource loadSessionConfig(ZZConfigSource zzCfg) {
        String text = "";
        for (String key : new String[]{
                com.hbmzz.zzcorenext.config.ConfigKeys.CONTROL_ROOM_NODES,
                com.hbmzz.zzcorenext.config.ConfigKeys.LOAD_PRIORITY,
                com.hbmzz.zzcorenext.config.ConfigKeys.OPENING_SCRIPT,
                ZzClient.TICK_KEY,
                ZZConfigKeys.EVENT_SINKS,
                ZZConfigKeys.COMMAND_TARGETS}) {
            if (zzCfg.has(key)) {
                if (!text.isEmpty()) {
                    text += "\n";
                }
                text += key + " = " + String.join(", ", zzCfg.require(key));
            }
        }
        if (text.isEmpty()) {
            return null;
        }
        return ConfigSource.parse(text);
    }

    private static ZZConfigSource loadConfig(Path config) {
        if (!Files.exists(config)) {
            // 无配置：不伪造空源、不静默猜默认。loader 的契约是"缺键大声失败"，
            // 这里就如实硬失败，并说清该建什么配置，而不是打一句"seams idle"
            // 再让 loader 抛一个对不上的 IllegalStateException。
            throw new IllegalStateException(
                    "ZZ-NEXT: missing config " + config + ". "
                    + "Create it with at least these keys (no defaults are guessed):\n"
                    + "  " + ZZConfigKeys.EVENT_SINKS + " = <comma-separated sink names>\n"
                    + "  " + ZZConfigKeys.COMMAND_TARGETS + " = <comma-separated target names>\n"
                    + "Adapter seams stay unwired until both keys are present.");
        }
        try {
            return ZZConfigSource.parseBytes(Files.readAllBytes(config));
        } catch (IOException e) {
            throw new RuntimeException("ZZ-NEXT: cannot read config " + config, e);
        }
    }
}