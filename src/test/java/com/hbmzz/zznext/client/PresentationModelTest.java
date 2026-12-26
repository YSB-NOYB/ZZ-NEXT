/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zzcorenext.config.ConfigSource;
import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.kernel.KernelClock;
import com.hbmzz.zzcorenext.opening.OpeningSequence;
import com.hbmzz.zzcorenext.session.GameSession;
import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;
import com.hbmzz.zznext.terminal.TerminalSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PresentationModelTest — 终端呈现模型的 headless 守卫：状态行拼装、
 * 拍 → 文案映射、覆盖层标记、null 形状门。
 *
 * <p>呈现层只做"把会话状态格式化成行"，不发明数值与状态语义；本测试
 * 锁住这条边界：拼装行与镜像 API 一一对应，枚举显示 zz-core 原名，
 * UNDECIDED 如实显示不编值。
 */
class PresentationModelTest {

    private static final String CONFIG = ""
            + "control.room.nodes = 主控台, DFC-A, 堆芯监控\n"
            + "power.load.priority = 冷却主泵, 仪控, 照明\n"
            + "opening.script = EXPLOSION_SFX, COVERUP_MESSAGE, DFC_FORCED_START\n";

    private CommandPort port;
    private SessionEventFan fan;
    private TerminalSession ts;

    private static final class StubKernel implements KernelBridge {
        final StubClock clock = new StubClock();
        int stepCount;
        double power = 12.5;

        @Override public void step() { stepCount++; }
        @Override public void setPumpDemand(double v) { }
        @Override public void setAuxPumpDemand(double v) { }
        @Override public void scram() { }
        @Override public double powerMw() { return power; }
        @Override public KernelClock clock() { return clock; }
    }

    private static final class StubClock implements KernelClock {
        double seconds;
        @Override public double elapsedSeconds() { return seconds; }
        @Override public void advance(double dt) {
            if (dt < 0) throw new IllegalArgumentException("dt must be >= 0");
            seconds += dt;
        }
    }

    @BeforeEach
    void setUp() {
        port = new CommandPort();
        fan = new SessionEventFan();
        ts = TerminalSession.attach(new StubKernel(), ConfigSource.parse(CONFIG),
                port, fan, 0.05, 50);
    }

    // ------------------------------------------------------------ 状态行拼装

    @Test
    void statusLinesAreOrderedAndMirrorSessionFacts() {
        List<String> lines = TerminalPresentation.statusLines(ts);
        assertEquals(7, lines.size(), "状态面板 7 行，顺序固定");
        // 1. 世界时间：镜像 zz-core 会话秒
        assertTrue(lines.get(0).startsWith("世界时间 0.00s"), lines.get(0));
        // 2. 反应堆功率：两位小数定点（StubKernel 口径 12.50 MW）
        assertEquals("反应堆功率 12.50 MW", lines.get(1));
        // 3. DFC 阶段：zz-core 枚举原名
        assertEquals("DFC IDLE", lines.get(2));
        // 4. 电源状态：zz-core 枚举原名
        assertTrue(lines.get(3).startsWith("电源 "), lines.get(3));
        // 5. scram 时序：未裁定显示 UNDECIDED 原名，不编值
        assertEquals("scram时序 UNDECIDED", lines.get(4));
        // 6. 主辅泵（一行）
        assertTrue(lines.get(5).contains("主泵 ") && lines.get(5).contains("辅泵 "),
                lines.get(5));
        // 7. 开场进度：0/3 拍，未放无后缀
        assertEquals("开场进度 0/3 拍", lines.get(6));
    }

    @Test
    void statusLinesReflectSessionAfterCommands() {
        ts.handleInput("tick 3");
        ts.handleInput("mainpump on");
        List<String> lines = TerminalPresentation.statusLines(ts);
        assertEquals("世界时间 0.15s", lines.get(0));
        assertTrue(lines.get(5).contains("主泵 运行"), lines.get(5));
        assertEquals("电源 NORMAL", lines.get(3));
    }

    @Test
    void statusLinesShowSkipAndFinishSuffix() {
        ts.handleInput("opening next");
        ts.handleInput("opening next");
        ts.handleInput("opening next");
        // 放满后 finished() 要到下一次 next() 才置位（zz-core 口径），
        // 呈现层如实显示"拍数放满、未标结束"——不提前盖"已结束"章。
        List<String> lines = TerminalPresentation.statusLines(ts);
        assertEquals("开场进度 3/3 拍", lines.get(6));
        ts.handleInput("opening next");
        assertEquals("开场进度 3/3 拍（已结束）",
                TerminalPresentation.statusLines(ts).get(6));
    }

    @Test
    void statusLinesGuardNull() {
        assertThrows(IllegalArgumentException.class,
                () -> TerminalPresentation.statusLines(null));
    }

    // ---------------------------------------------------------- 拍 → 文案映射

    @Test
    void beatTextMapsEveryKnownEvent() {
        assertEquals(OpeningLayer.BEAT_EXPLOSION_SFX,
                OpeningLayer.beatText(OpeningSequence.Event.EXPLOSION_SFX));
        assertEquals(OpeningLayer.BEAT_COVERUP_MESSAGE,
                OpeningLayer.beatText(OpeningSequence.Event.COVERUP_MESSAGE));
        assertEquals(OpeningLayer.BEAT_DFC_FORCED_START,
                OpeningLayer.beatText(OpeningSequence.Event.DFC_FORCED_START));
    }

    @Test
    void beatTextGuardsNull() {
        assertThrows(IllegalArgumentException.class, () -> OpeningLayer.beatText(null));
    }

    // ---------------------------------------------------------- 覆盖层标记

    @Test
    void overlayLinesMarkPlayedCurrentAndFuture() {
        ts.handleInput("opening next"); // 放 1 拍
        List<String> lines = OpeningLayer.overlayLines(ts);
        assertEquals(3, lines.size(), "脚本三拍全列出");
        assertTrue(lines.get(0).startsWith("[放] "), lines.get(0));
        assertTrue(lines.get(1).startsWith("[▶] "), lines.get(1));
        assertTrue(lines.get(2).startsWith("[·] "), lines.get(2));
        assertTrue(lines.get(0).contains(OpeningLayer.BEAT_EXPLOSION_SFX));
    }

    @Test
    void overlayLinesAfterSkipCarryRefusalMarker() {
        // UNDECIDED 下 skip 经命令口落 [拒绝] 行（词表原文如实转达）
        List<String> echo = ts.handleInput("opening skip");
        assertTrue(echo.get(0).startsWith("[拒绝] "), echo.get(0));
        assertTrue(echo.get(0).contains("skip policy undecided"), echo.get(0));
        assertFalse(ts.opening().skipped());
        List<String> lines = OpeningLayer.overlayLines(ts);
        assertTrue(lines.stream().noneMatch(l -> l.startsWith("[跳]")),
                "未跳过时不画 [跳] 行");
    }

    @Test
    void overlayLinesGuardNull() {
        assertThrows(IllegalArgumentException.class,
                () -> OpeningLayer.overlayLines(null));
    }

    @Test
    void scriptOrderFollowsConfig() {
        List<OpeningSequence.Event> script = OpeningLayer.script(ts);
        assertEquals(List.of(OpeningSequence.Event.EXPLOSION_SFX,
                OpeningSequence.Event.COVERUP_MESSAGE,
                OpeningSequence.Event.DFC_FORCED_START), script);
        assertThrows(IllegalArgumentException.class, () -> OpeningLayer.script((OpeningSequence) null));
    }

    @Test
    void presentationAndOverlayAgreeOnBeatNames() {
        // 呈现层（状态行/覆盖层）与 OpeningLayer 对拍名一致：都来自 zz-core
        // 事件名，界面不发明第二套名字。
        String dfcLine = TerminalPresentation.statusLines(ts).get(2);
        assertTrue(dfcLine.contains(GameSession.DfcPhase.IDLE.name()));
        // 无开场事件时 lastOpeningEvent 为空；三拍放完末拍事件是 DFC_FORCED_START
        ts.handleInput("opening next");
        assertEquals("EXPLOSION_SFX", ts.lastOpeningEvent().get("event"));
        ts.handleInput("opening next");
        ts.handleInput("opening next");
        assertEquals("DFC_FORCED_START", ts.lastOpeningEvent().get("event"));
    }
}