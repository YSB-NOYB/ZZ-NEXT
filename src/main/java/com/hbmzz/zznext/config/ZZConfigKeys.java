/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * ZZConfigKeys — 本 mod 自己的配置键名表（ConfigSource 键的转接层镜像）。
 *
 * <p>zz-core 的 ConfigKeys 钉的是会话模块自己的键（control.room.nodes /
 * power.load.priority / opening.script），那些键归会话层，本层不碰也不转发语义。
 * 本类钉的是转接层自己的键：zz-core 的会话事件挂到哪些呈现面、终端命令进哪个
 * 会话。形状与 ConfigKeys 一致——只钉键名，不带值、不带默认、不带计数；
 * 值都是待裁/待定内容，裁定落地后进配置文件，本类不改。
 *
 * <p>转接层键以 {@code zz.} 前缀开头，避免与会话键撞名。
 */
public final class ZZConfigKeys {

    /** 会话事件挂到的呈现面 sink 名（对应 SessionEventFan 的订阅）。 */
    public static final String EVENT_SINKS = "zz.event.sinks";

    /** 终端命令的路由目标（对应 CommandPort 的 handler 名）。 */
    public static final String COMMAND_TARGETS = "zz.command.targets";

    /**
     * 本模块读的全部键。测试迭代它检查没有读者自造键。
     */
    public static final List<String> ALL;

    static {
        ALL = Collections.unmodifiableList(Arrays.asList(
                EVENT_SINKS, COMMAND_TARGETS));
    }

    private ZZConfigKeys() {
    }

    /** 键是否属于本模块的表。 */
    public static boolean isKnown(String key) {
        return ALL.contains(key);
    }
}