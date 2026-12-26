/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zznext.terminal.TerminalSession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TerminalPresentation — 终端呈现模型的 headless 层：会话状态 → 状态行。
 *
 * <p>THIN ON PURPOSE：本类只把"会话现在是什么"格式化成行，不发明任何
 * 数值或状态语义（真相源在 zz-core 的 GameSession，转接层零状态）。
 * 枚举一律显示 zz-core 原名——DFC 基线数等未裁定项没有值可显示，
 * 显示 UNDECIDED 而不是编一个。
 *
 * <p>Screen 只负责"画这些行"；拼装逻辑放这里，headless 可测。
 */
public final class TerminalPresentation {

    private TerminalPresentation() {
    }

    /**
     * 状态面板行（按固定顺序）。输入为 null 时抛 IllegalArgumentException——
     * 面板没有"会话未知"的形态，宁可不画也不画假的。
     */
    public static List<String> statusLines(TerminalSession ts) {
        if (ts == null) {
            throw new IllegalArgumentException("session mirror must not be null");
        }
        List<String> out = new ArrayList<String>();
        // 世界时间：zz-core 口径的会话秒（tick 步长 0.05 是接线口径，这里只镜像）
        out.add("世界时间 " + fmt(ts.session().worldSeconds()) + "s");
        out.add("反应堆功率 " + fmt(ts.session().reactorPowerMw()) + " MW");
        out.add("DFC " + ts.session().dfcPhase().name());
        out.add("电源 " + ts.session().powerState().name());
        out.add("scram时序 " + ts.session().scramEmitTiming().name());
        out.add("主泵 " + (ts.session().mainPumpRunning() ? "运行" : "停止")
                + " | 辅泵 " + (ts.session().auxPumpRunning() ? "运行" : "停止"));
        // 开场进度：已放 n / 共 m 拍（脚本长度问 OpeningSequence）
        int played = ts.openingBeats();
        int total = ts.opening().script().size();
        out.add("开场进度 " + played + "/" + total + " 拍"
                + (ts.opening().skipped() ? "（已跳过）"
                        : ts.opening().finished() ? "（已结束）" : ""));
        return Collections.unmodifiableList(out);
    }

    /** 两位小数的定点格式（呈现层数字，不做科学计数）。 */
    static String fmt(double v) {
        return String.format("%.2f", v);
    }
}