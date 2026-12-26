/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zznext.terminal.TerminalSession;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * TerminalScreen — 终端方块打开的界面（26.3 客户端 Screen）。
 *
 * <p>布局：上半滚动日志（TerminalSession.logLines 镜像）、下半状态面板
 * （TerminalPresentation.statusLines）、底部输入框 + 执行按钮。开场拍
 * 播放时叠加 {@link OpeningOverlay}（爆炸音/掩盖文案/DFC 画面）。
 *
 * <p>回车提交走 {@code event.isConfirmation()}（主回车 40 / 小键盘 88，
 * 照原版 ChatScreen 范本）；ESC 走默认关闭。命令一律经
 * {@link TerminalSession#handleInput}（命令口 → 词表 handler → 回显进
 * 滚动日志）——界面不直接调会话，不绕过词表。
 *
 * <p>THIN ON PURPOSE：拼装逻辑在 TerminalPresentation / OpeningLayer
 * （headless 可测），本类只画。未裁定项（scram UNDECIDED / skip
 * UNDECIDED）的 [拒绝] 行原样显示，界面不吞不改写。
 */
@OnlyIn(Dist.CLIENT)
public class TerminalScreen extends Screen {

    private static final int PANEL_HEIGHT = 110;

    private final TerminalSession session;

    /** 输入框（maxLength 覆盖默认 32：命令行可以长一点）。 */
    private EditBox input;

    /** 开场覆盖层（会话开场事件驱动）。 */
    private OpeningOverlay overlay;

    public TerminalScreen(TerminalSession session) {
        super(Component.literal("终端"));
        if (session == null) {
            throw new IllegalArgumentException("session mirror must not be null");
        }
        this.session = session;
    }

    @Override
    protected void init() {
        this.input = new EditBox(this.font, 0, 0, 0, 0,
                Component.literal("输入命令（help 看列表）"));
        this.input.setMaxLength(64);
        this.input.setHint(Component.literal("输入命令（help 看列表）"));
        this.addRenderableWidget(this.input);

        this.addRenderableWidget(Button.builder(Component.literal("执行"), button -> submit())
                .build());

        this.overlay = new OpeningOverlay(session);
        this.updateLayout();
    }

    /** 布局：输入框贴底，按钮在输入框右侧。 */
    private void updateLayout() {
        if (this.input == null) {
            return;
        }
        int margin = 8;
        int boxWidth = this.width - margin * 2 - 64;
        this.input.setX(margin);
        this.input.setY(this.height - 24);
        this.input.setWidth(boxWidth);
        this.input.setHeight(20);
        Button submitButton = this.submitButton();
        if (submitButton != null) {
            submitButton.setX(margin + boxWidth + 4);
            submitButton.setY(this.height - 24);
            submitButton.setWidth(60);
            submitButton.setHeight(20);
        }
    }

    /** 提交按钮（widget 列表里唯一的 Button；找不到返回 null 不画）。 */
    private Button submitButton() {
        for (Object w : this.children()) {
            if (w instanceof Button b) {
                return b;
            }
        }
        return null;
    }

    /** 提交输入框内容：经会话命令口路由，回显进滚动日志。 */
    private void submit() {
        if (this.input == null) {
            return;
        }
        String line = this.input.getValue();
        this.input.setValue("");
        this.session.handleInput(line);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // 背景
        graphics.fill(0, 0, this.width, this.height, 0xC0101018);

        // 状态面板（右侧）
        int panelWidth = 190;
        int panelX = this.width - panelWidth - 8;
        graphics.fill(panelX, 8, this.width - 8, 8 + PANEL_HEIGHT, 0x90181820);
        graphics.outline(panelX, 8, panelWidth, PANEL_HEIGHT, 0xFF3A3A4A);
        int y = 14;
        for (String line : TerminalPresentation.statusLines(session)) {
            graphics.text(this.font, line, panelX + 6, y, 0xFFC8C8D0);
            y += 11;
        }

        // 滚动日志（左侧）：只显示最近 N 行
        int logX = 8;
        int logWidth = panelX - 16;
        List<String> log = session.logLines();
        int maxLines = Math.max(1, (this.height - 24 - 34) / 11);
        int from = Math.max(0, log.size() - maxLines);
        int ly = 10;
        for (int i = from; i < log.size(); i++) {
            graphics.text(this.font, log.get(i), logX, ly, 0xFFB8B8C0);
            ly += 11;
        }

        // 标题
        graphics.text(this.font, "ZZ 终端", 8, this.height - 34, 0xFFFFFFFF);

        super.extractRenderState(graphics, mouseX, mouseY, a);

        // 开场覆盖层（压在界面上）
        if (this.overlay != null) {
            this.overlay.extractRenderState(graphics, mouseX, mouseY, a, this.font, this.width);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        // 回车提交：主回车(40)/小键盘回车(88)，照 ChatScreen 范本用
        // isConfirmation() 而不是猜键码（257 是 mode 键不是 Enter）。
        if (event.isConfirmation()) {
            this.submit();
            return true;
        }
        return false;
    }

    /** 会话镜像（测试与诊断）。 */
    public TerminalSession getSession() {
        return session;
    }

    /** 开场覆盖层（诊断用；无则 null）。 */
    public OpeningOverlay getOverlay() {
        return overlay;
    }
}