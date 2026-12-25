/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 内核接缝守卫测试（26.3 移植）：转接层的 ZZKernelBridge / ZZKernelClock 是 zz-core
 * 同名接缝的契约镜像，这里钉住"形状对齐、纯结构、不带数值"三件事。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 ZZKernelSeamTest 同语义，JUnit 5 写法。
 * 对齐 zz-core 的 KernelClockTest：不测 tick 长度、帧率、纪元——那些是
 * 待裁数值。这里只测结构。
 */
class ZZKernelSeamTest {

    // ------------------------------------------------------- 桥是命令面，钟是查询面

    @Test
    void bridgeHandsOverItsClock() {
        StubKernel k = new StubKernel();

        // 桥交出的时钟就是它自己的时钟对象，永不另造
        assertSame(k.stubClock(), k.clock());
    }

    @Test
    void stepAloneDoesNotMoveTheClock() {
        StubKernel k = new StubKernel();

        k.step();
        k.step();

        // SINGLE DRIVER：内核 step() 不得同时挪时钟
        assertEquals(0.0, k.clock().elapsedSeconds(), 1e-9);
        assertEquals(0, k.stubClock().advanceCount());
        assertEquals(2, k.stepCount());
    }

    @Test
    void commandsReachTheKernel() {
        StubKernel k = new StubKernel();

        k.setPumpDemand(0.7);
        k.setAuxPumpDemand(0.3);
        k.scram();

        assertEquals(0.7, k.pumpDemand(), 1e-9);
        assertEquals(0.3, k.auxPumpDemand(), 1e-9);
        assertEquals(1, k.scramCount());
    }

    // ------------------------------------------------------------ 时钟守卫

    @Test
    void negativeAdvanceRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StubClock().advance(-1.0));
    }

    @Test
    void zeroAdvanceIsLegalAndMovesNothing() {
        StubClock c = new StubClock();
        c.advance(0.0);
        assertEquals(0.0, c.elapsedSeconds(), 1e-9);
        assertEquals(1, c.advanceCount());
    }

    // ---------------------------------------------------- 接缝表面守卫（数值不溜进来）

    @Test
    void noNumericSeamMethodsOnTheClock() {
        // 守卫：接缝是纯结构。一旦接口上出现默认 tick 长度或帧率，
        // 就是待裁数值漏进了命名层。
        for (Method m : ZZKernelClock.class.getMethods()) {
            String n = m.getName();
            assertTrue(!n.contains("TickLength") && !n.contains("FrameRate")
                    && !n.contains("Interval") && !n.contains("Epoch"),
                    "suspicious numeric seam method: " + n);
        }
        assertEquals(2, ZZKernelClock.class.getMethods().length,
                "clock seam surface changed");
    }

    @Test
    void noNumericSeamMethodsOnTheBridge() {
        for (Method m : ZZKernelBridge.class.getMethods()) {
            String n = m.getName();
            assertTrue(!n.contains("TickLength") && !n.contains("FrameRate")
                    && !n.contains("Interval") && !n.contains("Epoch"),
                    "suspicious numeric seam method: " + n);
        }
        assertEquals(6, ZZKernelBridge.class.getMethods().length,
                "bridge seam surface changed");
    }

    @Test
    void bridgeAndClockMatchZzCoreShapes() throws NoSuchMethodException {
        // 对齐守卫：zz-core 接线后这两对接口按形状对齐。方法名/参数类型
        // 变了就是形状漂移，接线步会挂。（getMethods 不含私有构造，
        // 所以是 6 个公开接口方法，不是 5。）
        assertEquals(6, ZZKernelBridge.class.getMethods().length);
        assertSame(ZZKernelClock.class,
                ZZKernelBridge.class.getMethod("clock").getReturnType());
        assertSame(double.class,
                ZZKernelBridge.class.getMethod("powerMw").getReturnType());
        assertSame(void.class,
                ZZKernelClock.class.getMethod("advance", double.class).getReturnType());
        assertSame(double.class,
                ZZKernelClock.class.getMethod("elapsedSeconds").getReturnType());
    }
}