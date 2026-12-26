/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zzcorenext.opening.OpeningSequence;
import com.hbmzz.zznext.terminal.TerminalSession;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * OpeningOverlay — 开场动画覆盖层（TerminalScreen 内叠加）。
 *
 * <p>三拍覆盖：EXPLOSION_SFX → 爆炸音（GENERIC_EXPLODE）；COVERUP_MESSAGE
 * → 掩盖剧情文案；DFC_FORCED_START → DFC 接管画面。拍序与文案来自
 * {@link OpeningLayer}（headless 模型），本类只负责"按拍子播/画"。
 *
 * <p>触发时机：每次渲染比对会话的 openingBeats()——已放拍数每 +1，对
 * 新放的一拍做一次"播放"（音/画面），并标记该拍已处理。播放是客户端
 * 一次性动作（爆炸音不重复），会话状态（放了几拍）才是真相源。
 *
 * <p>skip 立场：开场被跳过时覆盖层如实显示"已跳过——未放拍不补放"
 * （OpeningLayer.overlayLines 的行），不假装有进度。skip 本身走命令口
 * （opening skip）落到词表拒绝行——界面不绕过词表直接调 skip()。
 */
@OnlyIn(Dist.CLIENT)
public class OpeningOverlay {

    private final TerminalSession session;

    /** 已处理过的拍数（播放去重）：渲染每帧比对，只对新拍播一次。 */
    private int handledBeats = 0;

    /** 最近一次播放的拍（画面停留用）。null = 无画面。 */
    private OpeningSequence.Event lastPlayed = null;

    /** 画面停留剩余帧数（DFC 画面等，播完衰减）。 */
    private int lingerTicks = 0;

    public OpeningOverlay(TerminalSession session) {
        if (session == null) {
            throw new IllegalArgumentException("session mirror must not be null");
        }
        this.session = session;
    }

    /** 每帧调用：对未处理的新播放拍做一次播放，并绘制当前画面。 */
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a,
                                   net.minecraft.client.gui.Font font, int screenWidth) {
        int beats = session.openingBeats();
        while (handledBeats < beats) {
            OpeningSequence.Event beat = beatAt(handledBeats);
            handledBeats++;
            if (beat == null) {
                continue;
            }
            play(beat);
        }

        List<String> lines = OpeningLayer.overlayLines(session);
        if (lines.isEmpty()) {
            return;
        }
        // 覆盖层：居中偏上，压暗背景
        int panelWidth = 300;
        int panelX = (screenWidth - panelWidth) / 2;
        int panelY = 40;
        int panelHeight = 20 + lines.size() * 12 + 10;
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xD0100A0A);
        graphics.outline(panelX, panelY, panelWidth, panelHeight, 0xFF7A2222);
        int y = panelY + 12;
        graphics.text(font, "—— 开场序列 ——", panelX + 10, y, 0xFFE0A0A0);
        y += 16;
        for (String line : lines) {
            graphics.text(font, line, panelX + 10, y, 0xFFE8D0C8);
            y += 12;
        }
        // DFC 画面停留提示
        if (lingerTicks > 0 && lastPlayed == OpeningSequence.Event.DFC_FORCED_START) {
            graphics.text(font, "应急堆芯已接管（DFC）", panelX + 10, panelY + panelHeight + 6,
                    0xFF70E0A0);
            lingerTicks--;
        }
    }

    /** 播放一拍：音（EXPLOSION_SFX）或画面（DFC 停留）。 */
    private void play(OpeningSequence.Event beat) {
        lastPlayed = beat;
        switch (beat) {
            case EXPLOSION_SFX:
                // 爆炸音：GENERIC_EXPLODE（Holder.Reference 有 forUI 重载）
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 1.0F));
                break;
            case COVERUP_MESSAGE:
                // 掩盖文案：只上覆盖层文案（画在 lines 里），无额外动作
                break;
            case DFC_FORCED_START:
                lingerTicks = 40; // 画面停留 ~40 帧
                break;
        }
    }

    /** 第 i 拍的脚本拍（越界返回 null）。 */
    private OpeningSequence.Event beatAt(int i) {
        List<OpeningSequence.Event> script = session.opening().script();
        return i < script.size() ? script.get(i) : null;
    }

    /** 已处理拍数（诊断/测试）。 */
    public int handledBeats() {
        return handledBeats;
    }
}