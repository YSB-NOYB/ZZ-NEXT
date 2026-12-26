/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.facility;

/**
 * FacilityBlock — 核心区布局中的一格（headless 不可变数据）。
 *
 * <p>坐标以设施原点为基准的相对偏移 (dx, dy, dz)；方块身份用
 * {@code namespace:path} 字符串（不用 NTM 的 Java 类，保持转接层零耦合、
 * 缺方块时大声失败而不是 ClassNotFoundError）；朝向为六向英文大写名或 null
 * （null = 用方块默认状态）。
 *
 * <p>THIN ON PURPOSE：本类只描述"哪个相对坐标放哪个方块、朝哪"，不存
 * 任何会话数值（功率/DFC 基线数/scram 时序/skip 策略一概不在这里）。
 */
public final class FacilityBlock {

    private final FacilityDepartment department;
    private final int dx;
    private final int dy;
    private final int dz;
    private final String namespace;
    private final String path;
    private final String facing;

    public FacilityBlock(FacilityDepartment department, int dx, int dy, int dz,
                         String namespace, String path, String facing) {
        if (department == null) {
            throw new IllegalArgumentException("department must not be null");
        }
        if (namespace == null || path == null || namespace.isEmpty() || path.isEmpty()) {
            throw new IllegalArgumentException("block id must not be null or empty");
        }
        if (facing != null && !isValidFacing(facing)) {
            throw new IllegalArgumentException("unknown facing: " + facing);
        }
        this.department = department;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.namespace = namespace;
        this.path = path;
        this.facing = facing;
    }

    /** 六向合法名（与 Minecraft Direction 名一致）。 */
    public static boolean isValidFacing(String value) {
        return "NORTH".equals(value) || "SOUTH".equals(value)
                || "EAST".equals(value) || "WEST".equals(value)
                || "UP".equals(value) || "DOWN".equals(value);
    }

    public FacilityDepartment department() {
        return department;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    public int dz() {
        return dz;
    }

    public String namespace() {
        return namespace;
    }

    public String path() {
        return path;
    }

    /** 方块注册名（namespace:path）。 */
    public String id() {
        return namespace + ":" + path;
    }

    /** 朝向名；null 表示用默认状态。 */
    public String facing() {
        return facing;
    }

    @Override
    public String toString() {
        return "(" + dx + "," + dy + "," + dz + ") " + id()
                + (facing == null ? "" : " facing=" + facing)
                + " [" + department + "]";
    }
}
