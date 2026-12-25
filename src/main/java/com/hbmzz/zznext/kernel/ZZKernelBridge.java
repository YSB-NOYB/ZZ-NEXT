/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

/**
 * ZZKernelBridge — zz-core 的 KernelBridge 接缝在转接层侧的契约镜像。
 *
 * <p>zz-core 的会话层只认 KernelBridge，从不直接碰内核类。本 mod 是转接层，
 * 会话侧的内核命令（step / 泵需求 / scram / 功率查询 / clock）经过这里转手。
 * 方法集与 zz-core 的 {@code com.hbmzz.zzcore.kernel.KernelBridge} 一致
 * （1.12.2 侧镜像见 HBMZZ-ZZ 的同名接口，26.3 移植按形状原样搬，不改语义）。
 *
 * <p>THIN ON PURPOSE（总监 2026-12-24：桥接口先做薄一点）。这里只有命令面，
 * 没有任何数值常量、tick 长度或默认参数；查询面（时钟）在 {@link ZZKernelClock}，
 * 分开放是为了命令侧和时钟侧可以各自独立打桩。
 *
 * <p>当前是纯接口骨架：ZZCORE-NEXT（zz-core 的 26.3 移植）到位后，真实实现
 * （包 rbmk-sim 内核）在接线步落地；在此之前测试用桩，本层只定义"会话要什么"。
 */
public interface ZZKernelBridge {

    /**
     * 内核步进一个 tick。
     */
    void step();

    /**
     * 主泵需求，0.0（停）.. 1.0（满）。
     */
    void setPumpDemand(double v);

    /**
     * 辅泵需求，0.0（停）.. 1.0（满）。
     */
    void setAuxPumpDemand(double v);

    /**
     * 紧急停堆。
     */
    void scram();

    /**
     * 反应堆热功率（MW，只读遥测）。
     */
    double powerMw();

    /**
     * 内核时钟，只读查询接缝。与 zz-core 同口径：返回时钟对象而不是裸 double，
     * 让测试可以自带时钟观察会话怎么用时间，而不是打桩一个数字。永不返回 null。
     */
    ZZKernelClock clock();
}