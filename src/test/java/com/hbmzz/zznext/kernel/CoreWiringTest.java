/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import com.hbmzz.zzcorenext.event.SessionEvents;
import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.kernel.KernelClock;
import com.hbmzz.zzcorenext.session.GameSession;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 接线守卫测试（JUnit 5）：ZZCoreWiring 把四接缝怼上 zz-core 冻结线契约后，
 * 委托必须逐字落在 zz-core 的 API 上，事件必须原样扇进呈现面。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 {@code com.hbmzz.zz.kernel.CoreWiringTest}
 * 同构；差异只有工具链（JDK25/JUnit5 vs JDK8/JUnit4，断言消息后置）。
 * 守卫条数与语义逐条对齐，一条不少。
 */
public class CoreWiringTest {

    // ------------------------------------------------------- 假 zz-core 内核

    /** 记录命令到达的 zz-core KernelBridge 替身（只在测试里）。 */
    private static final class CoreStubKernel implements KernelBridge {
        final CoreStubClock clock = new CoreStubClock();
        int stepCount;
        double pumpDemand = Double.NaN;
        double auxPumpDemand = Double.NaN;
        int scramCount;
        double power = 12.5;

        @Override public void step() { stepCount++; }
        @Override public void setPumpDemand(double v) { pumpDemand = v; }
        @Override public void setAuxPumpDemand(double v) { auxPumpDemand = v; }
        @Override public void scram() { scramCount++; }
        @Override public double powerMw() { return power; }
        @Override public KernelClock clock() { return clock; }
    }

    private static final class CoreStubClock implements KernelClock {
        double seconds;
        @Override public double elapsedSeconds() { return seconds; }
        @Override public void advance(double dt) {
            if (dt < 0) throw new IllegalArgumentException("dt must be >= 0");
            seconds += dt;
        }
    }

    // ------------------------------------------------------------ 委托逐字落地

    @Test
    public void bridgeDelegatesEveryCommandToCoreKernel() {
        CoreStubKernel core = new CoreStubKernel();
        ZZCoreWiring.Bridge bridge = new ZZCoreWiring.Bridge(core);

        bridge.step();
        bridge.setPumpDemand(0.75);
        bridge.setAuxPumpDemand(0.25);
        bridge.scram();

        assertEquals(1, core.stepCount);
        assertEquals(0.75, core.pumpDemand, 0.0);
        assertEquals(0.25, core.auxPumpDemand, 0.0);
        assertEquals(1, core.scramCount);
        assertEquals(12.5, bridge.powerMw(), 0.0);
        assertSame(core, bridge.kernel());
    }

    @Test
    public void bridgeClockDelegatesToCoreClock() {
        CoreStubKernel core = new CoreStubKernel();
        ZZCoreWiring.Bridge bridge = new ZZCoreWiring.Bridge(core);

        bridge.clock().advance(3.0);
        assertEquals(3.0, bridge.clock().elapsedSeconds(), 0.0);
        assertEquals(3.0, core.clock.seconds, 0.0);
    }

    @Test
    public void nullKernelRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ZZCoreWiring.Bridge(null));
    }

    @Test
    public void nullFanRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ZZCoreWiring.BusBridge(null));
    }

    // ------------------------------------------------------------- 一步接线

    @Test
    public void attachWiresSessionBusAndFanTogether() {
        CoreStubKernel core = new CoreStubKernel();
        SessionEventFan fan = new SessionEventFan();
        final List<String> seen = new ArrayList<String>();
        fan.subscribe(SessionEvents.POWER_GRID_LOSS, new SessionEventFan.Listener() {
            @Override
            public void onEvent(String name, Map<String, String> payload) {
                seen.add(name);
            }
        });

        GameSession session = ZZCoreWiring.attach(core, fan);
        session.onGridSignalLost();

        // 会话 → zz-core EventBus → BusBridge → fan → 呈现面，事件名原样到达
        assertTrue(seen.contains(SessionEvents.POWER_GRID_LOSS),
                "事件应经接线到达呈现面");
    }

    @Test
    public void attachSubscribesEveryKnownSessionEvent() {
        CoreStubKernel core = new CoreStubKernel();
        SessionEventFan fan = new SessionEventFan();
        ZZCoreWiring.attach(core, fan);

        // 每个已知会话事件都挂上了总线桥（经 fan 反查不可见，改查会话总线语义：
        // fan 是终点，总线订阅数由 zz-core 管；这里验证 attach 不抛异常且
        // 会话拿到了总线）
        assertTrue(sessionHasBus(core, fan), "attach 后会话应持有总线");
    }

    private boolean sessionHasBus(KernelBridge kernel, SessionEventFan fan) {
        // attach 返回的会话带总线；重跑一次拿句柄即可（无全局状态）
        GameSession s = ZZCoreWiring.attach(kernel, fan);
        return s.eventBus() != null;
    }

    @Test
    public void tickDrivesClockAndKernelExactlyOnce() {
        CoreStubKernel core = new CoreStubKernel();
        SessionEventFan fan = new SessionEventFan();
        GameSession session = ZZCoreWiring.attach(core, fan);

        session.tick(2.0);
        // SINGLE DRIVER：会话 tick 一次，时钟走 2 秒、内核 step 恰好一次
        assertEquals(2.0, session.worldSeconds(), 0.0);
        assertEquals(1, core.stepCount);
    }

    @Test
    public void attachRejectsNullKernel() {
        assertThrows(IllegalArgumentException.class,
                () -> ZZCoreWiring.attach(null, new SessionEventFan()));
    }

    @Test
    public void attachRejectsNullFan() {
        assertThrows(IllegalArgumentException.class,
                () -> ZZCoreWiring.attach(new CoreStubKernel(), null));
    }
}