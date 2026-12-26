/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zzcorenext.config.ConfigSource;
import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.session.GameSession;
import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;
import com.hbmzz.zznext.terminal.TerminalSession;

/**
 * TerminalRuntime — 客户端会话运行时：内核 → 会话接线 + 每 tick 推进。
 *
 * <p>这是 26.3 侧的"会话从哪来、谁来推"：右键方块 → 界面显示 → 界面输入
 * 走 {@link TerminalSession} 命令口；会话状态每 tick 由 {@link #tick()}
 * 推一步（GameSession.tick 是唯一推进者，SINGLE DRIVER）。
 *
 * <p>数值口径：tickStepSeconds 来自配置（zz.session.tick.seconds = 0.05，
 * 沿用冻结线口径），本类只镜像不发明；内核是 {@link ZzTerminalKernel}
 * 占位（演示模型），真内核落地时替换。
 *
 * <p>生命周期：客户端启动（ZzClient.setup）接线一次，单机会话口径——
 * 界面关闭不停会话（tick 继续），会话拆除归后续网络/多端接线步。
 */
public final class TerminalRuntime {

    /** 每 tick 推进的会话秒数。数值口径见配置，本类只镜像。 */
    private final double tickStepSeconds;

    private final TerminalSession session;

    /** 最近一次 tick 时间戳（会话时间轴，非墙钟）——诊断用。 */
    private long lastTickRevision = -1;

    private TerminalRuntime(TerminalSession session, double tickStepSeconds) {
        this.session = session;
        this.tickStepSeconds = tickStepSeconds;
    }

    /**
     * 一步接线：占位内核 → 会话 → 镜像。attach 内部完成 ZZCoreWiring
     * （总线桥接）与词表 handler 注册，本类只留运行时职责（tick 推进）。
     */
    public static TerminalRuntime attach(KernelBridge kernel,
                                         ConfigSource zzcoreConfig,
                                         CommandPort port,
                                         SessionEventFan fan,
                                         double tickStepSeconds,
                                         int logLimit) {
        if (kernel == null || zzcoreConfig == null || port == null || fan == null) {
            throw new IllegalArgumentException("every seam must be non-null");
        }
        if (!(tickStepSeconds > 0)) {
            throw new IllegalArgumentException("tickStepSeconds must be > 0");
        }
        TerminalSession ts = TerminalSession.attach(kernel, zzcoreConfig,
                port, fan, tickStepSeconds, logLimit);
        return new TerminalRuntime(ts, tickStepSeconds);
    }

    /** 会话镜像（界面绑定）。 */
    public TerminalSession session() {
        return session;
    }

    /** 每 tick 推进会话一步。由 ZzClient 的 modBus tick 驱动调用。 */
    public void tick() {
        session.session().tick(tickStepSeconds);
        lastTickRevision = session.revision();
    }

    /** 最近一次 tick 时镜像的 revision（诊断：镜像是否跟上了会话）。 */
    public long lastTickRevision() {
        return lastTickRevision;
    }

    /** 会话秒数（内核钟读数）。 */
    public double worldSeconds() {
        GameSession s = session.session();
        return s.worldSeconds();
    }
}