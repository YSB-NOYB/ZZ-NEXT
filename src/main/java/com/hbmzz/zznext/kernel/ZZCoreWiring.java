/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import com.hbmzz.zzcorenext.event.EventBus;
import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.kernel.KernelClock;
import com.hbmzz.zzcorenext.session.GameSession;

/**
 * ZZCoreWiring — 同 JVM 直接 API 接线（总监 2026-12-25："mod同jvm直接api怼上"）。
 *
 * <p>ZZCORE-NEXT（zz-core 冻结线 4ee7e67 的 26.3 移植）以外部 jar 进类路径
 * （不是 mod 依赖），本类把转接层的四接缝按 zz-core 的契约形状直接怼上：
 * <ul>
 *   <li>{@link Bridge} 实现 {@link ZZKernelBridge}，逐方法委托给 zz-core 的
 *       {@link KernelBridge}——转接层不发明任何内核语义，只做类型转接；</li>
 *   <li>{@link BusBridge} 实现 {@link EventBus.Listener}，把 zz-core EventBus
 *       的事件原样扇进 {@link SessionEventFan}（事件名与 payload 逐字转发，
 *       NTMCE 改名跟随而非重裁）；</li>
 *   <li>{@link #attach} 一步到位：桥接内核、挂总线、把 GameSession 与
 *       呈现面接在一起。</li>
 * </ul>
 *
 * <p>THIN ON PURPOSE：本类零数值、零状态机、零事件名发明。会话状态
 * （DFC 阶段、功率状态、scram 顺序）全在 zz-core 的 GameSession 里，
 * 转接层复制它就是两个真相源——所以这里一个会话字段都不存。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 {@code com.hbmzz.zz.kernel.ZZCoreWiring}
 * 同构；差异只有工具链（JDK25/JUnit5 vs JDK8/JUnit4）与镜像接缝类型。
 *
 * <p>时钟规则沿用 SINGLE DRIVER：GameSession.tick 先推进时钟再转发内核
 * step；{@link Bridge#step()} 不挪钟。桥自己的 advance 只作 headless
 * 测试驱动用，游戏内时间一律经会话 tick。
 */
public final class ZZCoreWiring {

    private ZZCoreWiring() {
        // 纯接线工具，不实例化
    }

    /**
     * 一步接线：kernel（内核实现）→ ZZKernelBridge 委托桥 → GameSession →
     * 总线挂到会话，并把总线事件扇进呈现面 fan。
     *
     * <p>返回接好的 GameSession；caller（NeoForge 入口）负责后续 tick 驱动。
     * 不设置任何会话参数（DFC 基线、开场脚本、泵需求）——那些归配置
     * 与 zz-core 主线，本层不发明。
     */
    public static GameSession attach(KernelBridge kernel, SessionEventFan fan) {
        if (kernel == null) {
            throw new IllegalArgumentException("kernel bridge must not be null");
        }
        if (fan == null) {
            throw new IllegalArgumentException("event fan must not be null");
        }
        // 形状门禁：桥必须带钟（与 ZZAdapter 同口径，钟缺失的桥直接拒）
        new Bridge(kernel);

        EventBus bus = new EventBus();
        GameSession session = new GameSession(kernel);
        session.setEventBus(bus);

        // 会话事件 → 呈现面：每个已知事件名原样转发。用 SessionEvents.ALL
        // 而不是硬编码名单，改名落地时跟随上游而非重裁。
        BusBridge bridge = new BusBridge(fan);
        for (String name : com.hbmzz.zzcorenext.event.SessionEvents.ALL) {
            bus.subscribe(name, bridge);
        }
        return session;
    }

    /**
     * ZZKernelBridge → zz-core KernelBridge 的逐方法委托。转接层不包语义：
     * 调用方经转接层的接口类型进来，方法体原样落到 zz-core 契约上。
     */
    public static final class Bridge implements ZZKernelBridge {

        private final KernelBridge kernel;
        private final ClockView clock;

        public Bridge(KernelBridge kernel) {
            if (kernel == null) {
                throw new IllegalArgumentException("kernel bridge must not be null");
            }
            this.kernel = kernel;
            this.clock = new ClockView(kernel.clock());
        }

        @Override
        public void step() {
            kernel.step();
        }

        @Override
        public void setPumpDemand(double v) {
            kernel.setPumpDemand(v);
        }

        @Override
        public void setAuxPumpDemand(double v) {
            kernel.setAuxPumpDemand(v);
        }

        @Override
        public void scram() {
            kernel.scram();
        }

        @Override
        public double powerMw() {
            return kernel.powerMw();
        }

        @Override
        public ZZKernelClock clock() {
            return clock;
        }

        /** 原样交出 zz-core 内核，测试里可以断言委托落点。 */
        KernelBridge kernel() {
            return kernel;
        }

        /**
         * KernelClock 的转接层窗口：方法原样委托，不做数值加工。
         * advance 的负 dt 拒绝由 zz-core 内核契约负责（SINGLE DRIVER 规则）。
         */
        private static final class ClockView implements ZZKernelClock {

            private final KernelClock clock;

            ClockView(KernelClock clock) {
                if (clock == null) {
                    throw new IllegalArgumentException("kernel clock must not be null");
                }
                this.clock = clock;
            }

            @Override
            public double elapsedSeconds() {
                return clock.elapsedSeconds();
            }

            @Override
            public void advance(double dt) {
                clock.advance(dt);
            }
        }
    }

    /**
     * zz-core EventBus.Listener → SessionEventFan 的事件转接。事件名和
     * payload 逐字转发；坏 sink 由 fan 自己吞，不连累总线分发循环。
     */
    public static final class BusBridge implements EventBus.Listener {

        private final SessionEventFan fan;

        public BusBridge(SessionEventFan fan) {
            if (fan == null) {
                throw new IllegalArgumentException("event fan must not be null");
            }
            this.fan = fan;
        }

        @Override
        public void onEvent(String name, java.util.Map<String, String> payload) {
            fan.emit(name, payload);
        }

        /** 原样交出 fan，测试里可以断言转发落点。 */
        SessionEventFan fan() {
            return fan;
        }
    }
}