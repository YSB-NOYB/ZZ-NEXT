/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

/**
 * 测试专用内核时钟：显式假时钟，不依赖墙钟，碰到时间的转接测试保持确定性。
 *
 * <p>与 zz-core 的 StubClock 同形（1.12.2 侧见 HBMZZ-ZZ）。只在 src/test——绝不进生产代码。
 */
public final class StubClock implements ZZKernelClock {

    private double elapsed;

    /** {@link #advance} 被调用的次数（结构性断言用）。 */
    private int advanceCount;

    @Override
    public double elapsedSeconds() {
        return elapsed;
    }

    @Override
    public void advance(double dt) {
        if (dt < 0) {
            throw new IllegalArgumentException("dt must be >= 0");
        }
        advanceCount++;
        elapsed += dt;
    }

    public int advanceCount() {
        return advanceCount;
    }
}