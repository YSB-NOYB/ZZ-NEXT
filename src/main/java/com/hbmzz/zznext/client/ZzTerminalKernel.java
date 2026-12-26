/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.kernel.KernelClock;

/**
 * ZzTerminalKernel — 转接层的内核占位（实现 zz-core 的 KernelBridge）。
 *
 * <p>PLACEHOLDER，不是数值裁定：FULL_POWER_MW 与 RAMP_PER_STEP 沿用
 * ZZCONSOLE 演示内核的占位口径，只为让会话状态机转起来给界面看；真内核
 * （rbmk-sim）落地时替换本类，不碰接口与调用方。
 *
 * <p>惯性模型照 HeadlessKernel：功率向 max(主泵需求, 辅泵需求) * 满功率
 * 线性逼近；scram 需求清零、功率保留（热惯性）。时钟自攒（KernelClock），
 * 由 GameSession.tick 推进（SINGLE DRIVER），本类 step() 不碰钟。
 *
 * <p>线程口径：命令与 tick 都来自主线程（modBus tick 驱动 / 屏幕按键），
 * 字段不做同步，与 ZZ-NEXT 现有呈现层一致。
 */
public final class ZzTerminalKernel implements KernelBridge {

    /** 演示满功率（MW）。占位口径，见类注释。 */
    static final double FULL_POWER_MW = 3000.0;

    /** 每 tick 的功率逼近步长（MW）。占位口径，见类注释。 */
    static final double RAMP_PER_STEP = 0.08;

    private final KernelClock clock = new KernelClock() {
        private double seconds;

        @Override
        public double elapsedSeconds() {
            return seconds;
        }

        @Override
        public void advance(double dt) {
            if (dt < 0) {
                throw new IllegalArgumentException("dt must be >= 0");
            }
            seconds += dt;
        }
    };

    private double pumpDemand;
    private double auxPumpDemand;
    private double powerMw;

    @Override
    public void step() {
        double target = Math.max(pumpDemand, auxPumpDemand) * FULL_POWER_MW;
        if (target > powerMw) {
            powerMw = Math.min(target, powerMw + RAMP_PER_STEP * FULL_POWER_MW);
        } else if (target < powerMw) {
            powerMw = Math.max(target, powerMw - RAMP_PER_STEP * FULL_POWER_MW);
        }
    }

    @Override
    public void setPumpDemand(double v) {
        if (!(v >= 0.0 && v <= 1.0)) {
            throw new IllegalArgumentException("pump demand must be 0.0..1.0");
        }
        pumpDemand = v;
    }

    @Override
    public void setAuxPumpDemand(double v) {
        if (!(v >= 0.0 && v <= 1.0)) {
            throw new IllegalArgumentException("aux pump demand must be 0.0..1.0");
        }
        auxPumpDemand = v;
    }

    @Override
    public void scram() {
        pumpDemand = 0.0;
        auxPumpDemand = 0.0;
    }

    @Override
    public double powerMw() {
        return powerMw;
    }

    @Override
    public KernelClock clock() {
        return clock;
    }
}