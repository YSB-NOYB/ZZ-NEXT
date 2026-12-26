/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zzcorenext.config.ConfigSource;
import com.hbmzz.zznext.HbmzzZzNext;
import com.hbmzz.zznext.config.ZZConfigSource;
import com.hbmzz.zznext.terminal.TerminalSession;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * ZzClient — 客户端接线：注册终端内容 + 会话运行时 + 每 tick 推进。
 *
 * <p>职责边界：本类是"26.3 侧的接线壳"——mod 入口（HbmzzZzNext）在客户端
 * 侧调用 {@link #setup}，完成三件事：
 * <ol>
 *   <li>注册终端方块/物品/方块实体（ZzTerminalRegistry）；</li>
 *   <li>接线会话运行时（TerminalRuntime：占位内核 → 会话 → 镜像）；</li>
 *   <li>挂 ServerTickEvent 每 tick 推会话一步（tick 间隔口径归配置）。</li>
 * </ol>
 *
 * <p>THIN ON PURPOSE：会话状态在 zz-core，本类不复制；开场动画逻辑在
 * OpeningLayer/OpeningOverlay，本类不画；界面在 TerminalScreen，本类不开
 * （方块右键走 {@link #openTerminalScreen}）。
 *
 * <p>单机会话口径：tick 驱动挂游戏总线 ServerTickEvent（服务端 tick 在
 * 单机即客户端侧主循环），会话推进与界面同进程，无网络包。
 */
public final class ZzClient {

    /** tick 步长配置键（zz.session.tick.seconds，沿用冻结线口径 0.05）。 */
    public static final String TICK_KEY = "zz.session.tick.seconds";

    private static TerminalRuntime runtime;

    private ZzClient() {
    }

    /** 客户端启动接线（mod 入口在客户端侧调用；一次）。 */
    public static void setup(IEventBus modBus, ModContainer container,
                             ZZConfigSource zzConfig, ConfigSource zzcoreConfig) {
        if (runtime != null) {
            HbmzzZzNext.LOGGER.warn("ZZ-NEXT client already wired; ignoring duplicate setup.");
            return;
        }
        ZzTerminalRegistry.register(modBus);

        double tickStep = tickStepSeconds(zzConfig);
        runtime = TerminalRuntime.attach(
                new ZzTerminalKernel(), zzcoreConfig,
                HbmzzZzNext.commands, HbmzzZzNext.events,
                tickStep, TerminalSession.DEFAULT_LOG_LIMIT);
        NeoForge.EVENT_BUS.register(new TickDriver());
        HbmzzZzNext.LOGGER.info("ZZ-NEXT client wired: terminal session running at {}s/tick",
                tickStep);
    }

    /** 每 tick 推进会话（游戏总线 ServerTickEvent.Post）。 */
    private static final class TickDriver {
        @SubscribeEvent
        public void onServerTick(ServerTickEvent.Post event) {
            if (runtime != null) {
                runtime.tick();
            }
        }
    }

    /** 读 tick 步长（缺失大声失败，不猜默认）。 */
    static double tickStepSeconds(ZZConfigSource cfg) {
        if (!cfg.has(TICK_KEY)) {
            throw new IllegalStateException("ZZ-NEXT: missing config key " + TICK_KEY
                    + " (terminal tick interval; no default is guessed)");
        }
        String raw = cfg.firstOrEmpty(TICK_KEY);
        double v = Double.parseDouble(raw);
        if (!(v > 0)) {
            throw new IllegalStateException("ZZ-NEXT: " + TICK_KEY + " must be > 0, got " + raw);
        }
        return v;
    }

    /** 界面是否已打开（方块右键判定）。 */
    public static boolean terminalScreenOpen() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.gui.screen() instanceof TerminalScreen;
    }

    /** 打开终端界面；会话未就绪返回 false（调用方如实 FAIL）。 */
    public static boolean openTerminalScreen() {
        if (runtime == null) {
            return false;
        }
        TerminalSession ts = runtime.session();
        Minecraft.getInstance().gui.setScreen(new TerminalScreen(ts));
        return true;
    }

    /** 会话镜像（诊断/测试）。 */
    public static TerminalRuntime runtime() {
        return runtime;
    }
}