/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 事件扇出面测试（26.3 移植）：SessionEventFan 是 zz-core EventBus 的转接层镜像，
 * 这里钉住分发语义与"只走字符串"的形状守卫（对齐 EventBusTest）。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 SessionEventFanTest 同语义，JUnit 5 写法。
 */
class SessionEventFanTest {

    /** 记录收到什么。 */
    private static final class Recorder implements SessionEventFan.Listener {
        final List<String> seen = new ArrayList<String>();

        @Override
        public void onEvent(String name, Map<String, String> payload) {
            seen.add(name + ":" + payload.size());
        }
    }

    @Test
    void listenerReceivesEmittedEvent() {
        SessionEventFan fan = new SessionEventFan();
        Recorder r = new Recorder();
        fan.subscribe("session.opening.started", r);

        fan.emit("session.opening.started");

        assertEquals(1, r.seen.size());
        assertEquals("session.opening.started:0", r.seen.get(0));
        assertEquals(1, fan.dispatchedCount());
    }

    @Test
    void payloadIsDelivered() {
        SessionEventFan fan = new SessionEventFan();
        final Map<String, String> got = new HashMap<String, String>();
        fan.subscribe("x", (name, payload) -> got.putAll(payload));

        Map<String, String> payload = new HashMap<String, String>();
        payload.put("node", "dfc-1");
        fan.emit("x", payload);

        assertEquals("dfc-1", got.get("node"));
    }

    @Test
    void payloadIsDefensiveCopy() {
        SessionEventFan fan = new SessionEventFan();
        final Map<String, String> captured = new HashMap<String, String>();
        fan.subscribe("x", (name, payload) -> captured.put("v", payload.get("v")));

        Map<String, String> payload = new HashMap<String, String>();
        payload.put("v", "before");
        fan.emit("x", payload);
        payload.put("v", "after");
        fan.emit("x", payload);

        // 第二次 emit 必须看到新值：第一次的快照没有被别名进长寿命状态
        assertEquals("after", captured.get("v"));
    }

    @Test
    void duplicateSubscribeIsNoOp() {
        SessionEventFan fan = new SessionEventFan();
        Recorder r = new Recorder();
        fan.subscribe("x", r);
        fan.subscribe("x", r);

        assertEquals(1, fan.listenerCount("x"));
        fan.emit("x");
        assertEquals(1, r.seen.size());
    }

    @Test
    void unsubscribeStopsDelivery() {
        SessionEventFan fan = new SessionEventFan();
        Recorder r = new Recorder();
        fan.subscribe("x", r);
        fan.unsubscribe("x", r);

        fan.emit("x");

        assertTrue(r.seen.isEmpty());
        assertFalse(fan.hasListeners("x"));
    }

    @Test
    void emitWithoutListenersIsHarmless() {
        SessionEventFan fan = new SessionEventFan();
        fan.emit("nobody.listening");
        assertEquals(1, fan.dispatchedCount());
    }

    @Test
    void brokenListenerDoesNotBreakOthers() {
        SessionEventFan fan = new SessionEventFan();
        final List<String> order = new ArrayList<String>();
        fan.subscribe("x", (name, payload) -> {
            throw new IllegalStateException("boom");
        });
        fan.subscribe("x", (name, payload) -> order.add("survivor"));

        fan.emit("x");

        assertEquals(Arrays.asList("survivor"), order);
    }

    @Test
    void listenerMayUnsubscribeDuringDispatch() {
        SessionEventFan fan = new SessionEventFan();
        final SessionEventFan.Listener self = new SessionEventFan.Listener() {
            boolean done = false;

            @Override
            public void onEvent(String name, Map<String, String> payload) {
                if (!done) {
                    done = true;
                    fan.unsubscribe("x", this);
                    throw new IllegalStateException("ignored");
                }
            }
        };
        Recorder r = new Recorder();
        fan.subscribe("x", self);
        fan.subscribe("x", r);

        fan.emit("x");
        fan.emit("x");

        // r 在自退订监听器之后订阅，所以两次 emit 都收到；坏监听器第一次后就退出了
        assertEquals(2, r.seen.size());
        assertEquals(1, fan.listenerCount("x"));
    }

    @Test
    void emptyNameRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SessionEventFan().emit(""));
    }

    @Test
    void nullListenerRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SessionEventFan().subscribe("x", null));
    }

    @Test
    void clearDropsAllSubscriptions() {
        SessionEventFan fan = new SessionEventFan();
        fan.subscribe("a", new Recorder());
        fan.subscribe("b", new Recorder());
        fan.clear();

        assertFalse(fan.hasListeners("a"));
        assertFalse(fan.hasListeners("b"));
        assertEquals(0, fan.listenerCount("a"));
    }

    @Test
    void noNumericParametersCarried() throws NoSuchMethodException {
        // 守卫：总线只走字符串。任何数值旋钮都是待定决策，
        // 不许从 payload 类型里偷渡进来。
        Method onEvent = SessionEventFan.Listener.class
                .getMethod("onEvent", String.class, Map.class);
        assertEquals(String.class, onEvent.getParameterTypes()[0]);
        assertEquals(Map.class, onEvent.getParameterTypes()[1]);
        // payload 值是字符串不是数字：没有数值旋钮搭车
        assertEquals(String.class,
                ((ParameterizedType) onEvent.getGenericParameterTypes()[1])
                        .getActualTypeArguments()[0]);
    }
}