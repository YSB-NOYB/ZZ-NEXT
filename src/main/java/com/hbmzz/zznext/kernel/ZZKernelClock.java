/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

/**
 * ZZKernelClock — 会话层对内核模拟时钟的只读窗口，zz-core KernelClock 的契约镜像。
 *
 * <p>为什么和命令面（{@link ZZKernelBridge}）分开：命令面是"驱动"（步进、泵、
 * scram），时钟是"查询"。拆开意味着测命令的桩不必发明时间，只测时钟的桩
 * 不必实现任何驱动，两半都能单独伪造。
 *
 * <p>STRUCTURE ONLY：不带 tick 长度、帧率、纪元和默认间隔——那些是数值，
 * 数值待总监裁定。裁定落地后作为配置值进来，不进这里。
 *
 * <p>SINGLE DRIVER 规则：一个时钟恰好一个驱动者。zz-core v1 里是
 * GameSession.tick 先推进时钟再转发内核 tick；内核 step() 不得同时挪时钟，
 * 否则每 tick 时间走两遍，会话的"现在"和内核的会漂移。
 */
public interface ZZKernelClock {

    /**
     * 内核会话开始以来经过的模拟秒数。只读遥测：会话层可以观察，绝不设置——
     * 时间属于内核，不属于碰巧在看它的状态机。
     */
    double elapsedSeconds();

    /**
     * 把内核时钟推进 {@code dt} 模拟秒。headless 测试从这里驱动时间：
     * 测试显式移动时间而不是等墙钟，保持确定性和速度。
     *
     * @param dt 推进的模拟秒数；不得为负
     * @throws IllegalArgumentException dt 为负时——时间不倒流，
     *         静默钳制负数会掩盖调用方的 bug
     */
    void advance(double dt);
}