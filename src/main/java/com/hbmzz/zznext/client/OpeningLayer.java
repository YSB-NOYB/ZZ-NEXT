/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zzcorenext.opening.OpeningSequence;
import com.hbmzz.zznext.terminal.TerminalSession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * OpeningLayer — 开场动画覆盖层的 headless 模型：脚本 → 拍序、拍 → 覆盖层文案。
 *
 * <p>THIN ON PURPOSE：拍序来自 OpeningSequence.script()（数据，配置驱动），
 * 文案映射照 zz-core 文档语义（explosion sound + cover-up 剧情 + forced
 * DFC start）——本层不发明事件名、不发明剧情文本之外的任何事实。
 *
 * <p>skip 立场与词表一致：UNDECIDED 是"待总监裁定"，不是可执行操作。
 * 呈现层按本模型显示拒绝文案，真实 skip 永远经命令口（opening skip）落到
 * TerminalCommands 的 [拒绝] 行——界面不绕过词表自己调 skip()。
 */
public final class OpeningLayer {

    /** 开场拍文案（覆盖层显示用；键 = OpeningSequence.Event 名）。 */
    public static final String BEAT_EXPLOSION_SFX = "反应堆爆炸——冲击波吞没了主控台";
    public static final String BEAT_COVERUP_MESSAGE = "掩盖协议已启动：对外通报为设备例行检修";
    public static final String BEAT_DFC_FORCED_START = "DFC 强制启动——应急堆芯已接管";

    /** skip 被拒时覆盖层如实显示的拒绝行（与词表 [拒绝] 口径一致）。 */
    public static final String SKIP_UNDECIDED_LINE = "[拒绝] 跳过：待总监裁定，不猜测";

    private OpeningLayer() {
    }

    /** 开场脚本拍序（按 script 顺序；null 抛 IAE）。 */
    public static List<OpeningSequence.Event> script(TerminalSession ts) {
        return script(ts.opening());
    }

    /** 开场脚本拍序（null 抛 IAE）。 */
    public static List<OpeningSequence.Event> script(OpeningSequence opening) {
        if (opening == null) {
            throw new IllegalArgumentException("opening must not be null");
        }
        return opening.script();
    }

    /** 一拍对应的覆盖层文案（未播放过返回 null；null 拍抛 IAE）。 */
    public static String beatText(OpeningSequence.Event beat) {
        if (beat == null) {
            throw new IllegalArgumentException("beat must not be null");
        }
        switch (beat) {
            case EXPLOSION_SFX:
                return BEAT_EXPLOSION_SFX;
            case COVERUP_MESSAGE:
                return BEAT_COVERUP_MESSAGE;
            case DFC_FORCED_START:
                return BEAT_DFC_FORCED_START;
            default:
                throw new IllegalArgumentException("unknown opening beat: " + beat);
        }
    }

    /**
     * 覆盖层状态行：脚本全拍 + 每拍播放状态。已放拍打 [放]，未放打 [·]，
     * 当前拍打 [▶]（cursor 位置即下一个待放拍）。
     *
     * <p>已跳过时全部打 [·] 并附拒绝行——跳过是"未放"，不是"已放"。
     */
    public static List<String> overlayLines(TerminalSession ts) {
        if (ts == null) {
            throw new IllegalArgumentException("session mirror must not be null");
        }
        OpeningSequence opening = ts.opening();
        List<String> out = new ArrayList<String>();
        int playedCount = Math.min(ts.openingBeats(), opening.script().size());
        for (int i = 0; i < opening.script().size(); i++) {
            OpeningSequence.Event e = opening.script().get(i);
            String mark = i < playedCount ? "[放]" : i == playedCount ? "[▶]" : "[·]";
            out.add(mark + " " + beatText(e));
        }
        if (opening.skipped()) {
            out.add("[跳] 开场已跳过——未放拍不补放");
        }
        if (opening.finished()) {
            out.add("[完] 开场序列已结束");
        }
        return Collections.unmodifiableList(out);
    }
}