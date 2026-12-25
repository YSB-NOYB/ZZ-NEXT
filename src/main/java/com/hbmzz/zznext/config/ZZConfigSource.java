/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ZZConfigSource — zz-core ConfigSource 的转接层镜像：读"key = value, value"
 * 键值文本，供给本 mod 的待定清单（事件呈现面、命令路由目标）。
 *
 * <p>为什么手搓解析器：和 zz-core 同一理由——待定项恰好是活在这些配置里的东西，
 * 格式保持易读易 diff，无依赖、无 schema、无版本协商。行格式
 * {@code key = v1, v2, ...}；{@code #} 起注释；空行跳过。
 *
 * <p>每次读都强制 UTF-8。中文节点名按 GBK 读会变成乱码键，然后名字查找静默失败——
 * 这是构建层对 javac 防的同一个坑，这里把字符集钉死，调用方没法漏。
 *
 * <p>本类不持任何默认值：未知键不发明，缺失键上报而不是猜。
 * 与 zz-core ConfigSource 形状一致，ZZCORE-NEXT 接线步接上 zz-core jar 后
 * 二者可按形状对齐。
 */
public final class ZZConfigSource {

    private static final Charset CHARSET = Charset.forName("UTF-8");

    private final Map<String, List<String>> values;

    private ZZConfigSource(Map<String, List<String>> values) {
        this.values = values;
    }

    /**
     * 解析配置文本。重复键是硬错误——静默保留最后一个会掩盖配置失误。
     *
     * @throws IllegalArgumentException 重复键，或没有分隔符的行
     */
    public static ZZConfigSource parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("config text must not be null");
        }
        Map<String, List<String>> out = new LinkedHashMap<String, List<String>>();
        int lineNo = 0;
        for (String raw : text.split("\n", -1)) {
            lineNo++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                throw new IllegalArgumentException(
                        "line " + lineNo + ": expected 'key = value', got: " + line);
            }
            String key = line.substring(0, eq).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("line " + lineNo + ": empty key");
            }
            if (out.containsKey(key)) {
                throw new IllegalArgumentException(
                        "line " + lineNo + ": duplicate key '" + key + "'");
            }
            List<String> vals = new ArrayList<String>();
            String tail = line.substring(eq + 1).trim();
            if (!tail.isEmpty()) {
                for (String v : tail.split(",")) {
                    String t = v.trim();
                    if (!t.isEmpty()) {
                        vals.add(t);
                    }
                }
            }
            out.put(key, Collections.unmodifiableList(vals));
        }
        return new ZZConfigSource(out);
    }

    /** 读取并解析 InputStream。由本方法关闭。 */
    public static ZZConfigSource parseStream(InputStream in) throws IOException {
        if (in == null) {
            throw new IllegalArgumentException("input stream must not be null");
        }
        try {
            BufferedReader r = new BufferedReader(
                    new InputStreamReader(in, CHARSET));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return parse(sb.toString());
        } finally {
            in.close();
        }
    }

    /** 从字节解析配置文本，按 UTF-8 解码。字节级入口：磁盘读出的文件编码保留到这里。 */
    public static ZZConfigSource parseBytes(byte[] bytes) {
        if (bytes == null) {
            throw new IllegalArgumentException("bytes must not be null");
        }
        return parse(new String(bytes, CHARSET));
    }

    /**
     * 一个键的值。缺失的键返回空列表，绝不给猜的值——调用方显式校验存在性。
     */
    public List<String> values(String key) {
        List<String> v = values.get(key);
        return v == null ? Collections.<String>emptyList() : v;
    }

    /** 键存在（即使值列表为空）时为 true。 */
    public boolean has(String key) {
        return values.containsKey(key);
    }

    /**
     * 要求键存在且非空。
     *
     * @throws IllegalStateException 键缺失或为空时
     */
    public List<String> require(String key) {
        List<String> v = values(key);
        if (v.isEmpty()) {
            throw new IllegalStateException("required config key missing or empty: " + key);
        }
        return v;
    }

    /** 单值键，缺失时为空串。 */
    public String firstOrEmpty(String key) {
        List<String> v = values(key);
        return v.isEmpty() ? "" : v.get(0);
    }

    /** 全部键，按文件顺序（遥测 / 调试）。 */
    public List<String> keys() {
        return Collections.unmodifiableList(
                new ArrayList<String>(values.keySet()));
    }

    /** 测试用的往返助手：重新序列化为规范文本。 */
    public String toText() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, List<String>> e : values.entrySet()) {
            sb.append(e.getKey()).append(" = ");
            for (int i = 0; i < e.getValue().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(e.getValue().get(i));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}