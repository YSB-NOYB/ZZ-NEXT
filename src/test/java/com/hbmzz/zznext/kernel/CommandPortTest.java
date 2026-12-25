/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 命令口测试（26.3 移植）：CommandPort 是平板/电脑命令进入会话的路由口，
 * 只验形状不验语义，坏 handler 不卡死端口。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 CommandPortTest 同语义，JUnit 5 写法。
 */
class CommandPortTest {

    @Test
    void handlerReceivesRoutedCommands() {
        CommandPort port = new CommandPort();
        final List<String> seen = new ArrayList<String>();
        port.addHandler((name, payload) -> seen.add(name));

        port.route("pump.demand", Collections.<String, String>emptyMap());

        assertEquals(1, seen.size());
        assertEquals("pump.demand", seen.get(0));
    }

    @Test
    void sameHandlerTwiceIsNoOp() {
        CommandPort port = new CommandPort();
        CommandPort.CommandHandler h = (name, payload) -> {
        };
        port.addHandler(h);
        port.addHandler(h);

        assertEquals(1, port.handlerCount());
    }

    @Test
    void throwingHandlerDoesNotJamThePort() {
        CommandPort port = new CommandPort();
        port.addHandler((name, payload) -> {
            throw new RuntimeException("broken handler");
        });
        final List<String> order = new ArrayList<String>();
        port.addHandler((name, payload) -> order.add(name));

        port.route("scram", Collections.<String, String>emptyMap());

        assertEquals(1, order.size());
    }

    @Test
    void emptyCommandRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new CommandPort().route(null, Collections.<String, String>emptyMap()));
    }

    @Test
    void nullHandlerRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new CommandPort().addHandler(null));
    }
}