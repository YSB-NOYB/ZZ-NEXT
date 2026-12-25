/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * CommandPort — 平板/电脑终端侧命令进入会话的路由口。
 *
 * <p>zz-core 同时持有平板和电脑两种终端，终端 UI 要命令会话（泵需求、scram、
 * 开场流程）时，命令经这里转给已注册的 handler。本口只验形状（命令名非空），
 * 不验语义：哪些命令存在是 zz-core 的事，本层不发明任何命令名。
 *
 * <p>COMMANDS ARE NAMES ONLY：payload 是字符串 map，和事件 payload 同形——
 * 没有数值穿过这条边界，待裁的数值口径不会从这里溜进来。
 *
 * <p>与 SessionEventFan 同构（订阅/扇出/坏 handler 不卡死别人），但方向相反：
 * SessionEventFan 是事件出（会话→呈现面），CommandPort 是命令入（终端→会话）。
 */
public final class CommandPort {

    /** 一个终端命令 handler。 */
    public interface CommandHandler {
        void onCommand(String name, Map<String, String> payload);
    }

    private final List<CommandHandler> handlers = new ArrayList<CommandHandler>();

    public void addHandler(CommandHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("handler must not be null");
        }
        if (!handlers.contains(handler)) {
            handlers.add(handler);
        }
    }

    public void removeHandler(CommandHandler handler) {
        handlers.remove(handler);
    }

    /**
     * 路由一条命令。坏 handler 逐个跳过，一个坏终端不卡死其他。
     */
    public void route(String name, Map<String, String> payload) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("command name must not be empty");
        }
        Map<String, String> snapshot = payload == null
                ? Collections.<String, String>emptyMap()
                : Collections.unmodifiableMap(payload);
        for (CommandHandler h : new ArrayList<CommandHandler>(handlers)) {
            try {
                h.onCommand(name, snapshot);
            } catch (RuntimeException e) {
                // 一个坏 handler 不卡死端口
            }
        }
    }

    public int handlerCount() {
        return handlers.size();
    }
}