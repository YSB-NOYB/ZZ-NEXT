/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.config;

import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;

import java.util.List;

/**
 * ZZConfigLoaders — 配置变成本 mod 接线对象的唯一入口（对齐 zz-core ConfigLoaders）。
 *
 * <p>zz-core 那边 ConfigSource 解析完由 ConfigLoaders 喂给 ControlRoom /
 * BackupPowerController / OpeningSequence；本 mod 的对应物是把配置喂给
 * SessionEventFan（事件挂哪些呈现面）和 CommandPort（命令路由到哪些目标）。
 *
 * <p>刻意限制（与 zz-core 同口径）：
 * <ul>
 *   <li>无默认。缺失键大声失败，而不是交一个能过测试、游戏里却空转的空注册表。</li>
 *   <li>不转发会话键。control.room.nodes / power.load.priority / opening.script
 *       归会话层，本层只认 {@link ZZConfigKeys} 的 zz.* 键，不碰会话键的语义。</li>
 * </ul>
 */
public final class ZZConfigLoaders {

    private ZZConfigLoaders() {
    }

    /**
     * 按 {@link ZZConfigKeys#EVENT_SINKS} 给事件扇出面挂订阅。
     *
     * <p>每个 sink 名订阅到 fan 上：sink 名就是事件名（zz-core 的 SessionEvents
     * 名字原样进来），handler 收到的是"这个名字有订阅者"的接线信号。
     *
     * @throws IllegalStateException 键缺失或为空时
     */
    public static void wireEventSinks(SessionEventFan fan, ZZConfigSource config) {
        if (fan == null) {
            throw new IllegalArgumentException("fan must not be null");
        }
        for (String sink : require(config, ZZConfigKeys.EVENT_SINKS)) {
            fan.subscribe(sink, new LoggingSink(sink));
        }
    }

    /**
     * 按 {@link ZZConfigKeys#COMMAND_TARGETS} 给命令口挂路由。
     *
     * @throws IllegalStateException 键缺失或为空时
     */
    public static void wireCommandTargets(CommandPort port, ZZConfigSource config) {
        if (port == null) {
            throw new IllegalArgumentException("port must not be null");
        }
        for (String target : require(config, ZZConfigKeys.COMMAND_TARGETS)) {
            port.addHandler(new LoggingHandler(target));
        }
    }

    // ------------------------------------------------------------- raw lists

    /** 事件呈现面 sink 名，按配置文件顺序。 */
    public static List<String> eventSinks(ZZConfigSource config) {
        return require(config, ZZConfigKeys.EVENT_SINKS);
    }

    /** 命令路由目标，按配置文件顺序。 */
    public static List<String> commandTargets(ZZConfigSource config) {
        return require(config, ZZConfigKeys.COMMAND_TARGETS);
    }

    private static List<String> require(ZZConfigSource config, String key) {
        if (config == null) {
            throw new IllegalArgumentException("config must not be null");
        }
        // require() 已经对缺失/空大声失败；声明了键但没值，和漏键是同一个错误。
        return config.require(key);
    }

    // ------------------------------------------------------- wiring sinks

    /** 事件落地点占位实现：接线步换成真实方块/终端呈现面。 */
    private static final class LoggingSink implements SessionEventFan.Listener {
        private final String name;

        LoggingSink(String name) {
            this.name = name;
        }

        @Override
        public void onEvent(String eventName, java.util.Map<String, String> payload) {
            // v1 骨架：只确认名字到达，呈现面在接线步落地
        }

        String sinkName() {
            return name;
        }
    }

    /** 命令落地点占位实现：接线步换成真实会话调用。 */
    private static final class LoggingHandler implements CommandPort.CommandHandler {
        private final String name;

        LoggingHandler(String name) {
            this.name = name;
        }

        @Override
        public void onCommand(String commandName, java.util.Map<String, String> payload) {
            // v1 骨架：只确认命令到达，会话调用在接线步落地
        }

        String targetName() {
            return name;
        }
    }
}