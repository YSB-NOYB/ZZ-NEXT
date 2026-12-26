/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.terminal;

import com.hbmzz.zzcorenext.config.ConfigSource;
import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.kernel.KernelClock;
import com.hbmzz.zzcorenext.opening.OpeningSequence;
import com.hbmzz.zzcorenext.session.GameSession;
import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TerminalSession 呈现层守卫：命令入经端口落到词表，事件出进滚动日志，
 * 开场拍计数随事件自增，未裁定拒绝行原样可见。
 *
 * <p>内核用记录型替身（同 CoreWiringTest 口径）；tick 步长 0.05 是
 * 接线口径入参，不是本层默认。
 */
class TerminalSessionTest {

    private static final String CONFIG = ""
            + "control.room.nodes = 主控台, DFC-A, 堆芯监控\n"
            + "power.load.priority = 冷却主泵, 仪控, 照明\n"
            + "opening.script = EXPLOSION_SFX, COVERUP_MESSAGE, DFC_FORCED_START\n";

    private RecordingKernel kernel;
    private CommandPort port;
    private SessionEventFan fan;
    private TerminalSession ts;

    private static final class RecordingKernel implements KernelBridge {
        final Clock clock = new Clock();
        int stepCount;
        double pumpDemand = Double.NaN;
        int scramCount;

        @Override public void step() { stepCount++; }
        @Override public void setPumpDemand(double v) { pumpDemand = v; }
        @Override public void setAuxPumpDemand(double v) { }
        @Override public void scram() { scramCount++; }
        @Override public double powerMw() { return 0.0; }
        @Override public KernelClock clock() { return clock; }
    }

    private static final class Clock implements KernelClock {
        double seconds;
        @Override public double elapsedSeconds() { return seconds; }
        @Override public void advance(double dt) {
            if (dt < 0) throw new IllegalArgumentException("dt must be >= 0");
            seconds += dt;
        }
    }

    @BeforeEach
    void setUp() {
        kernel = new RecordingKernel();
        port = new CommandPort();
        fan = new SessionEventFan();
        ts = TerminalSession.attach(kernel, ConfigSource.parse(CONFIG),
                port, fan, 0.05, 50);
    }

    @Test
    void commandInputRoutesThroughPortToWordTable() {
        assertEquals(1, port.handlerCount());
        List<String> echo = ts.handleInput("tick 3");
        assertFalse(echo.isEmpty());
        assertTrue(echo.get(0).contains("世界时间"));
        assertEquals(0.15, ts.session().worldSeconds(), 1e-9);
        assertEquals(3, kernel.stepCount);
        // 日志里也有（终端滚动区靠它）
        assertTrue(ts.logLines().stream().anyMatch(l -> l.contains("世界时间")));
    }

    @Test
    void otherHandlersOnPortStillSeeTheCommand() {
        final int[] seen = {0};
        port.addHandler((name, payload) -> seen[0]++);
        ts.handleInput("status");
        assertEquals(1, seen[0], "端口是广播口，其他 handler 必须看得见");
    }

    @Test
    void emptyInputEchoesNothing() {
        assertTrue(ts.handleInput("").isEmpty());
        assertTrue(ts.handleInput("   ").isEmpty());
    }

    @Test
    void busEventsLandInRollingLog() {
        long rev = ts.revision();
        ts.handleInput("mainpump on");
        assertTrue(ts.logLines().stream()
                .anyMatch(l -> l.startsWith("[事件]") && l.contains("pump.main.start")));
        assertTrue(ts.revision() > rev);
    }

    @Test
    void openingBeatsCountFromEventPayload() {
        ts.handleInput("opening next");
        assertEquals(1, ts.openingBeats());
        assertEquals("EXPLOSION_SFX", ts.lastOpeningEvent().get("event"));
        ts.handleInput("opening next");
        ts.handleInput("opening next");
        assertEquals(3, ts.openingBeats());
        assertEquals(GameSession.DfcPhase.FORCED, ts.session().dfcPhase(),
                "第三拍应驱动会话强启 DFC");
        assertEquals(3, ts.opening().playedEvents().size());
    }

    @Test
    void undecidedRefusalsSurfaceVerbatimInLog() {
        List<String> echo = ts.handleInput("scram");
        assertEquals(1, echo.size());
        assertTrue(echo.get(0).startsWith("[拒绝]"));
        assertTrue(echo.get(0).contains("待总监裁定"));
        assertEquals(0, kernel.scramCount);

        echo = ts.handleInput("opening skip");
        assertTrue(echo.get(0).startsWith("[拒绝]"));
        assertFalse(ts.opening().skipped());
    }

    @Test
    void logRollsAtLimit() {
        for (int i = 0; i < 60; i++) {
            ts.appendLog("line-" + i);
        }
        List<String> log = ts.logLines();
        assertTrue(log.size() <= 50);
        assertEquals(log.get(log.size() - 1), "line-59", "最旧的先滚掉");
    }

    @Test
    void attachGuardsShapes() {
        assertThrows(IllegalArgumentException.class, () -> TerminalSession.attach(
                null, ConfigSource.parse(CONFIG), port, fan, 0.05, 10));
        assertThrows(IllegalArgumentException.class, () -> TerminalSession.attach(
                kernel, null, port, fan, 0.05, 10));
        assertThrows(IllegalArgumentException.class, () -> TerminalSession.attach(
                kernel, ConfigSource.parse(CONFIG), port, fan, 0.05, 0));
        assertThrows(IllegalArgumentException.class, () -> ts.handleInput(null));
    }

    @Test
    void directFanEmitBumpsRevisionAndCountsOpening() {
        fan.emit("opening.event", java.util.Collections.singletonMap("event", "EXPLOSION_SFX"));
        assertEquals(1, ts.openingBeats());
        assertTrue(ts.logLines().stream()
                .anyMatch(l -> l.contains("opening.event")));
    }
}