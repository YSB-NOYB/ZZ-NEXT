/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.config;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 配置源测试（26.3 移植）：ZZConfigSource 是 zz-core ConfigSource 的转接层镜像，
 * 解析语义与守卫（重复键、UTF-8、无默认）对齐 zz-core ConfigSourceTest。
 *
 * <p>与 1.12.2 侧 HBMZZ-ZZ 的 ZZConfigSourceTest 同语义，JUnit 5 写法。
 */
class ZZConfigSourceTest {

    @Test
    void parsesKeyValueLines() {
        ZZConfigSource c = ZZConfigSource.parse(
                "zz.event.sinks = panel-a, panel-b\n"
                        + "# comment line\n"
                        + "\n"
                        + "zz.command.targets = session\n");

        assertEquals(Arrays.asList("panel-a", "panel-b"),
                c.values("zz.event.sinks"));
        assertEquals(Arrays.asList("session"), c.values("zz.command.targets"));
        assertEquals(2, c.keys().size());
    }

    @Test
    void roundTripsToCanonicalText() {
        String text = "zz.event.sinks = a, b\nzz.command.targets = c\n";
        assertEquals(text, ZZConfigSource.parse(text).toText());
    }

    @Test
    void missingKeyYieldsEmptyList() {
        ZZConfigSource c = ZZConfigSource.parse("zz.event.sinks = a");
        assertTrue(c.values("nope").isEmpty());
        assertFalse(c.has("nope"));
    }

    @Test
    void requireFailsLoudlyOnMissingKey() {
        assertThrows(IllegalStateException.class,
                () -> ZZConfigSource.parse("zz.event.sinks = a").require("zz.command.targets"));
    }

    @Test
    void requireFailsLoudlyOnEmptyValueList() {
        assertThrows(IllegalStateException.class,
                () -> ZZConfigSource.parse("zz.event.sinks =").require("zz.event.sinks"));
    }

    @Test
    void duplicateKeyRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ZZConfigSource.parse("zz.event.sinks = a\nzz.event.sinks = b"));
    }

    @Test
    void lineWithoutSeparatorRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ZZConfigSource.parse("zz.event.sinks = a\nbroken line"));
    }

    @Test
    void parsesAsUtf8FromBytes() throws UnsupportedEncodingException {
        byte[] bytes = "zz.event.sinks = 方块面板\n"
                .getBytes("UTF-8");
        ZZConfigSource c = ZZConfigSource.parseBytes(bytes);
        assertEquals(Arrays.asList("方块面板"), c.values("zz.event.sinks"));
    }

    @Test
    void parsesStreamAndClosesIt() throws Exception {
        ZZConfigSource c = ZZConfigSource.parseStream(
                new ByteArrayInputStream("zz.command.targets = t\n".getBytes("UTF-8")));
        assertEquals(Arrays.asList("t"), c.values("zz.command.targets"));
    }

    @Test
    void nullTextRejected() {
        assertThrows(IllegalArgumentException.class, () -> ZZConfigSource.parse(null));
    }
}