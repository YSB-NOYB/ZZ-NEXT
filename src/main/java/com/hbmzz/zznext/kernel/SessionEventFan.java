/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.kernel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SessionEventFan — zz-core EventBus 的事件扇出面（转接层专用）。
 *
 * <p>zz-core 的 EventBus 是"会话逻辑 → 渲染器"的发布/订阅接缝：事件名是纯
 * 字符串，payload 是字符串 map，同步分发、坏监听器吞掉不连累别人。本 mod 的
 * 职责是把这条总线接到方块侧/终端侧的呈现面，所以这里只保留那个"形状"——
 * 订阅、退订、扇出、坏 sink 不致盲其他。事件名和 payload 原样转发，
 * NTMCE 改名落地时跟随而非重裁。
 *
 * <p>不重造 EventBus 的语义：会话层的事件名仍由 zz-core 的 SessionEvents 决定，
 * 本类只是转接层手里的一个"总线形状"，ZZCORE-NEXT 接线步接上 zz-core jar 后与
 * {@code com.hbmzz.zzcore.event.EventBus} 按 Listener 形状对齐。
 */
public final class SessionEventFan {

    /** 一个订阅的回调。与 zz-core EventBus.Listener 同形。 */
    public interface Listener {
        void onEvent(String name, Map<String, String> payload);
    }

    private final Map<String, List<Listener>> listeners =
            new LinkedHashMap<String, List<Listener>>();

    /** 累计分发的事件数（遥测 / 测试用）。 */
    private int dispatched = 0;

    /**
     * 订阅单个事件名。同一 listener 重复订阅同名事件是 no-op（不重复分发）。
     */
    public void subscribe(String name, Listener listener) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("event name must not be empty");
        }
        if (listener == null) {
            throw new IllegalArgumentException("listener must not be null");
        }
        List<Listener> forName = listeners.get(name);
        if (forName == null) {
            forName = new ArrayList<Listener>();
            listeners.put(name, forName);
        }
        if (!forName.contains(listener)) {
            forName.add(listener);
        }
    }

    public void unsubscribe(String name, Listener listener) {
        List<Listener> forName = listeners.get(name);
        if (forName != null) {
            forName.remove(listener);
        }
    }

    /**
     * 分发一个事件（无 payload）。null payload 视为空。
     */
    public void emit(String name) {
        emit(name, null);
    }

    /**
     * 分发一个事件。payload 做防御性拷贝并以只读快照交给监听器，
     * 分发途中订阅者改不了共享状态。坏监听器逐个吞掉，不破坏分发循环。
     */
    public void emit(String name, Map<String, String> payload) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("event name must not be empty");
        }
        dispatched++;
        List<Listener> forName = listeners.get(name);
        if (forName == null || forName.isEmpty()) {
            return;
        }
        final Map<String, String> snapshot = payload == null
                ? Collections.<String, String>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<String, String>(payload));
        // 迭代副本：监听器可能在分发途中退订
        for (Listener l : new ArrayList<Listener>(forName)) {
            try {
                l.onEvent(name, snapshot);
            } catch (RuntimeException e) {
                // 坏监听器不破坏会话逻辑
            }
        }
    }

    public boolean hasListeners(String name) {
        List<Listener> forName = listeners.get(name);
        return forName != null && !forName.isEmpty();
    }

    public int listenerCount(String name) {
        List<Listener> forName = listeners.get(name);
        return forName == null ? 0 : forName.size();
    }

    public int dispatchedCount() {
        return dispatched;
    }

    /** 丢弃全部订阅（测试和会话拆除时用）。 */
    public void clear() {
        listeners.clear();
    }
}