/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext;

import com.hbmzz.zznext.kernel.StubClock;
import com.hbmzz.zznext.kernel.StubKernel;
import com.hbmzz.zznext.kernel.ZZKernelBridge;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 门面测试（26.3 移植）：ZZAdapter 只暴露类型化的内核窗口，不自己造桥、不自己造钟。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 ZZAdapterTest 同语义，JUnit 5 写法。
 */
class ZZAdapterTest {

    @Test
    void acceptsAWellFormedBridge() {
        StubKernel k = new StubKernel();
        // 不抛异常即通过；桥带着自己的钟，钟永不缺失
        ZZAdapter.requireKernelBridge(k);
        assertSame(k.stubClock(), k.clock());
    }

    @Test
    void nullBridgeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ZZAdapter.requireKernelBridge(null));
    }

    @Test
    void bridgeWithoutClockRejected() {
        // 桥可以没有实现，但钟缺失的桥必须被拒——否则每个调用方都得
        // 特判"没有时间"，那是没有测试覆盖的分支
        ZZKernelBridge broken = new ZZKernelBridge() {
            @Override public void step() { }
            @Override public void setPumpDemand(double v) { }
            @Override public void setAuxPumpDemand(double v) { }
            @Override public void scram() { }
            @Override public double powerMw() { return 0.0; }
            @Override public StubClock clock() { return null; }
        };
        assertThrows(IllegalArgumentException.class,
                () -> ZZAdapter.requireKernelBridge(broken));
    }
}