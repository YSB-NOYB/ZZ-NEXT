/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.terminal;

import com.hbmzz.zzcorenext.config.ConfigLoaders;
import com.hbmzz.zzcorenext.config.ConfigSource;
import com.hbmzz.zzcorenext.event.EventBus;
import com.hbmzz.zzcorenext.event.SessionEvents;
import com.hbmzz.zzcorenext.kernel.KernelBridge;
import com.hbmzz.zzcorenext.opening.OpeningSequence;
import com.hbmzz.zzcorenext.power.BackupPowerController;
import com.hbmzz.zzcorenext.session.GameSession;
import com.hbmzz.zzcorenext.terminal.TerminalCommands;
import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;
import com.hbmzz.zznext.kernel.ZZCoreWiring;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * TerminalSession — 终端界面（电脑/平板）的呈现层状态镜像（headless，可单测）。
 *
 * <p>方向：
 * <ul>
 *   <li>命令入：终端 UI 把一行输入交给 {@link #handleInput}，经
 *       {@link CommandPort} 广播给已注册 handler（词表 handler 落
 *       {@link TerminalCommands}，zz-core 的命令语义）；</li>
 *   <li>事件出：zz-core EventBus → {@link ZZCoreWiring.BusBridge} →
 *       {@link SessionEventFan} → 本类监听已知事件，把事件名写进滚动日志
 *       （{@link #logLines}）并 bump 版本号（渲染器据此重画）。</li>
 * </ul>
 *
 * <p>THIN ON PURPOSE：会话状态一个字段都不存（真相源在 zz-core 的
 * GameSession），本类只镜像"回显日志 + 开场拍计数"这两个呈现面事实。
 * 数值（tick 步长）由构造方传入——归接线口径，本类不设默认也不猜。
 *
 * <p>未裁定项立场不变：scram UNDECIDED / skip UNDECIDED 的拒绝行由
 * TerminalCommands 如实产出，本类原样进日志，不吞不改写。
 */
public final class TerminalSession implements SessionEventFan.Listener {

    /** 滚动日志默认上限：终端界面一屏放不了更多，留够回滚即可。 */
    public static final int DEFAULT_LOG_LIMIT = 200;

    /** 命令 payload 里装原始输入行的键名（与 CommandPort 字符串 map 同形）。 */
    public static final String PAYLOAD_LINE = "line";

    private final GameSession session;
    private final OpeningSequence opening;
    private final TerminalCommands commands;
    private final SessionEventFan fan;
    private final CommandPort port;

    /** 词表 handler（构造期注册进端口，所有终端共用这一份）。 */
    private final CommandPort.CommandHandler wordTableHandler;

    /** 滚动回显日志（最旧在前）。 */
    private final Deque<String> log = new ArrayDeque<String>();
    private final int logLimit;

    /** 渲染器重画依据：日志或开场进度每变一次 bump 一次。 */
    private long revision = 0;

    /** 开场已放拍数（订阅 opening.event 自增；payload 原样留给覆盖层用）。 */
    private int openingBeats = 0;
    /** 最近一次 opening.event 的 payload（event=EXPLOSION_SFX|... 等）。 */
    private Map<String, String> lastOpeningEvent = Collections.emptyMap();

    private TerminalSession(GameSession session, OpeningSequence opening,
                            TerminalCommands commands, SessionEventFan fan,
                            CommandPort port, int logLimit) {
        this.session = session;
        this.opening = opening;
        this.commands = commands;
        this.fan = fan;
        this.port = port;
        this.logLimit = logLimit;
        this.wordTableHandler = new CommandPort.CommandHandler() {
            @Override
            public void onCommand(String name, Map<String, String> payload) {
                String line = payload == null ? "" : payload.get(PAYLOAD_LINE);
                if (line == null) {
                    return; // 没带原始行：这条命令与本 handler 无关
                }
                for (String echo : TerminalSession.this.echoOf(line)) {
                    appendLog(echo);
                }
            }
        };
        port.addHandler(wordTableHandler);
    }

    /**
     * 一步接线：zz-core 内核 → GameSession/总线 → TerminalCommands 词表 →
     * 命令口与事件扇出面。返回接好的 TerminalSession。
     *
     * <p>tickStepSeconds 是每条终端 tick 的会话秒数（数值口径归接线方，
     * 例如 zz.session.tick.seconds 的配置值）；本类不发明默认。
     */
    public static TerminalSession attach(KernelBridge kernel,
                                         ConfigSource zzcoreConfig,
                                         CommandPort port,
                                         SessionEventFan fan,
                                         double tickStepSeconds,
                                         int logLimit) {
        if (kernel == null || zzcoreConfig == null || port == null
                || fan == null) {
            throw new IllegalArgumentException("every seam must be non-null");
        }
        if (!(logLimit >= 1)) {
            throw new IllegalArgumentException("logLimit must be >= 1");
        }
        GameSession session = ZZCoreWiring.attach(kernel, fan);
        BackupPowerController backup = ConfigLoaders.backupPower(session, zzcoreConfig);
        OpeningSequence openingSeq = ConfigLoaders.opening(session, zzcoreConfig);
        EventBus bus = session.eventBus();
        if (bus == null) {
            throw new IllegalStateException("session bus missing after wiring");
        }
        TerminalCommands term = new TerminalCommands(
                session, backup, openingSeq, tickStepSeconds, logLimit);
        TerminalSession ts = new TerminalSession(session, openingSeq, term, fan, port, logLimit);
        // 事件面订阅放在构造之后：构造期就把 listener 挂上 fan，而 fan 又由
        // ZZCoreWiring.attach 在这之前接过总线——顺序错了 opening.event 会漏。
        for (String name : SessionEvents.ALL) {
            fan.subscribe(name, ts);
        }
        return ts;
    }

    // ------------------------------------------------------------ command in

    /**
     * 终端 UI 提交一行输入：经 {@link CommandPort} 广播（其他 handler 也
     * 看得见这条命令），词表 handler 把回显写进滚动日志。返回值就是
     * 这条输入的回显行（可能为空：空行 / 非本词表的命令形状）。
     */
    public List<String> handleInput(String line) {
        if (line == null) {
            throw new IllegalArgumentException("line must not be null");
        }
        long revBefore = revision;
        port.route("terminal.input",
                Collections.singletonMap(PAYLOAD_LINE, line));
        if (revision == revBefore) {
            // 空行 / 无关命令形状：没有回显
            return Collections.emptyList();
        }
        // 回显 = 日志尾部与"这条输入前回显行数"对应的增量。滚动上限可能
        // 顶掉老行，所以以本次执行的产出为准，不从日志倒推。
        return Collections.unmodifiableList(new ArrayList<String>(lastEcho));
    }

    /** 最近一次词表执行的产出（handler 写、handleInput 读，同线程同步）。 */
    private volatile List<String> lastEcho = Collections.emptyList();

    /** 词表执行 + 回显（handler 内部用；回显同时进日志）。 */
    private List<String> echoOf(String line) {
        lastEcho = commands.execute(line);
        return lastEcho;
    }

    // ------------------------------------------------------------- event out

    @Override
    public void onEvent(String name, Map<String, String> payload) {
        appendLog("[事件] " + name
                + (payload == null || payload.isEmpty() ? "" : " " + payload));
        if (SessionEvents.OPENING_EVENT.equals(name)) {
            openingBeats++;
            lastOpeningEvent = payload == null
                    ? Collections.<String, String>emptyMap()
                    : Collections.unmodifiableMap(payload);
        }
        revision++;
    }

    // ---------------------------------------------------------------- mirror

    /** 追加一行到滚动日志（渲染器与测试共用）。 */
    public void appendLog(String line) {
        if (line == null) {
            throw new IllegalArgumentException("log line must not be null");
        }
        log.addLast(line);
        while (log.size() > logLimit) {
            log.removeFirst();
        }
        revision++;
    }

    /** 滚动日志快照（最旧在前）。 */
    public List<String> logLines() {
        return Collections.unmodifiableList(new ArrayList<String>(log));
    }

    /** 版本号：日志/开场进度每变一次 +1，渲染器据此判断要不要重画。 */
    public long revision() {
        return revision;
    }

    /** 开场已放拍数（事件面自增；脚本拍数问 opening）。 */
    public int openingBeats() {
        return openingBeats;
    }

    /** 最近一次开场事件 payload（无则空 map）。 */
    public Map<String, String> lastOpeningEvent() {
        return lastOpeningEvent;
    }

    /** 开场序列（覆盖层绑定 script()/playedEvents() 用）。 */
    public OpeningSequence opening() {
        return opening;
    }

    /** 会话（渲染面板读 DFC 阶段/电源状态用；只读，别写）。 */
    public GameSession session() {
        return session;
    }

    /** 词表（测试断言回显用）。 */
    TerminalCommands commands() {
        return commands;
    }
}