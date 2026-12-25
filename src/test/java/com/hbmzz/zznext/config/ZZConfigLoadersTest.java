/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.config;

import com.hbmzz.zznext.kernel.CommandPort;
import com.hbmzz.zznext.kernel.SessionEventFan;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 配置装载测试（26.3 移植）：ZZConfigLoaders 把 zz.* 配置键喂给事件扇出面和命令口，
 * 缺失键大声失败，且只认本模块的键表。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 ZZConfigLoadersTest 同语义，JUnit 5 写法。
 */
class ZZConfigLoadersTest {

    private static ZZConfigSource sample() {
        return ZZConfigSource.parse(
                "zz.event.sinks = panel-a, panel-b\n"
                        + "zz.command.targets = session, terminal\n");
    }

    @Test
    void wiresEveryConfiguredSink() {
        SessionEventFan fan = new SessionEventFan();
        ZZConfigLoaders.wireEventSinks(fan, sample());

        assertEquals(1, fan.listenerCount("panel-a"));
        assertEquals(1, fan.listenerCount("panel-b"));
    }

    @Test
    void wiresEveryConfiguredTarget() {
        CommandPort port = new CommandPort();
        ZZConfigLoaders.wireCommandTargets(port, sample());

        assertEquals(2, port.handlerCount());
    }

    @Test
    void rawListsFollowConfigOrder() {
        List<String> sinks = ZZConfigLoaders.eventSinks(sample());
        List<String> targets = ZZConfigLoaders.commandTargets(sample());

        assertEquals(Arrays.asList("panel-a", "panel-b"), sinks);
        assertEquals(Arrays.asList("session", "terminal"), targets);
    }

    @Test
    void missingKeyFailsLoudly() {
        assertThrows(IllegalStateException.class,
                () -> ZZConfigLoaders.wireEventSinks(new SessionEventFan(),
                        ZZConfigSource.parse("zz.command.targets = t\n")));
    }

    @Test
    void nullConfigRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ZZConfigLoaders.eventSinks(null));
    }

    @Test
    void onlyAdapterKeysAreKnown() {
        // 守卫：会话键归会话层，转接层键表只认 zz.* 前缀，不替会话层背书
        for (String key : ZZConfigKeys.ALL) {
            assertTrue(key.startsWith("zz."),
                    "adapter key must be zz.*: " + key);
        }
        assertTrue(ZZConfigKeys.isKnown(ZZConfigKeys.EVENT_SINKS));
        assertTrue(ZZConfigKeys.isKnown(ZZConfigKeys.COMMAND_TARGETS));
        assertTrue(!ZZConfigKeys.isKnown("control.room.nodes"));
    }
}