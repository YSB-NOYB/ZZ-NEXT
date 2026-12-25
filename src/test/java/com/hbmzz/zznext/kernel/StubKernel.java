/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

/**
 * 测试专用内核桥：记录命令到达的假内核，不碰任何真实模拟。
 *
 * <p>与 zz-core 的 StubKernel 同形（1.12.2 侧见 HBMZZ-ZZ）。只在 src/test——绝不进生产代码。
 */
public final class StubKernel implements ZZKernelBridge {

    private final StubClock clock = new StubClock();

    private int stepCount;
    private double pumpDemand = Double.NaN;
    private double auxPumpDemand = Double.NaN;
    private int scramCount;

    @Override
    public void step() {
        stepCount++;
    }

    @Override
    public void setPumpDemand(double v) {
        pumpDemand = v;
    }

    @Override
    public void setAuxPumpDemand(double v) {
        auxPumpDemand = v;
    }

    @Override
    public void scram() {
        scramCount++;
    }

    @Override
    public double powerMw() {
        return 0.0;
    }

    @Override
    public ZZKernelClock clock() {
        return clock;
    }

    // -------------------------------------------------------------- telemetry

    public StubClock stubClock() {
        return clock;
    }

    public int stepCount() {
        return stepCount;
    }

    public double pumpDemand() {
        return pumpDemand;
    }

    public double auxPumpDemand() {
        return auxPumpDemand;
    }

    public int scramCount() {
        return scramCount;
    }
}