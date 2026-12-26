/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.facility;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CoreFacilityLayout — zzcore 核心区设施布局（开场区 + DFC 及其附属部门）。
 *
 * <p>坐标以设施原点为基准（y=0 为地坪），部门按 {@link FacilityDepartment}
 * 分组。方块 ID 全部来自 NTM 26.3 已核实的 79 个方块清单
 * （{@code _tmp/zzcore-ntmce/MANIFEST.md}，源自 ModBlocks.java 与资产闭包）
 * 加本 mod 自建的 {@code hbmzz_zz:zz_terminal}。
 *
 * <p><b>DFC 五件套拓扑来自 NTM 26.3 源码事实，不是自造数值：</b>
 * <ul>
 *   <li>{@code dfc_emitter} 沿 FACING 发射激光，途中经 {@code dfc_core}
 *       （DfcChamberBlockEntity.amplify）放大，最后打到 {@code dfc_receiver}；</li>
 *   <li>{@code dfc_receiver} 要求 {@code travel.getOpposite() == FACING}，
 *       即 FACING 指向光束来向（指向 core/emitter）；</li>
 *   <li>{@code dfc_injector} / {@code dfc_stabilizer} 经
 *       {@code DfcBeamPath.chamber} 沿 FACING 在 15 格内找 core，
 *       且路径上除 core 外必须全空气。</li>
 * </ul>
 *
 * <p>THIN ON PURPOSE：本类只描述"哪个相对坐标放哪个方块、朝哪"，
 * <b>不触碰任何未裁定会话数值</b>（DFC 基线数、scram 发射时序、
 * OpeningSequence.SkipPolicy、tick 步长一概不在此处）。坐标与房间尺寸是
 * 地形设计事实，不进会话状态机，也不发明事件名或命令语义。
 */
public final class CoreFacilityLayout {

    public static final String NTM = "hbm";
    public static final String ZZ = "hbmzz_zz";
    public static final String TERMINAL = "zz_terminal";

    /** DFC 五件套相对坐标与朝向（y=4，光束通道需保持空气）。 */
    public static final int DFC_Y = 4;
    public static final int DFC_CORE_X = 0;
    public static final int DFC_CORE_Z = 0;
    public static final int DFC_ARM = 4;

    /** 已核实的 NTM 26.3 方块 ID（79 个，照 MANIFEST 清单）。 */
    public static final Set<String> KNOWN_NTM_BLOCKS = Collections.unmodifiableSet(new HashSet<>(List.of(
            "asphalt", "asphalt_light", "block_steel", "brick_concrete", "cable_switch",
            "cm_block_steel", "cm_sheet_steel", "concrete", "concrete_ext_hazard",
            "concrete_ext_machine", "concrete_ext_machine_stripe", "concrete_pillar",
            "concrete_rebar", "concrete_smooth", "concrete_super", "deco_computer",
            "deco_pipe_framed", "deco_pipe_framed_green", "deco_pipe_framed_marked",
            "deco_pipe_framed_red", "deco_pipe_framed_rusted", "deco_steel",
            "dfc_core", "dfc_emitter", "dfc_injector", "dfc_receiver", "dfc_stabilizer",
            "floodlight", "flow_control_pump", "fluid_pump", "fluid_switch",
            "lamp_tritium_blue", "lamp_tritium_green", "machine_battery",
            "machine_battery_redd", "machine_battery_socket", "machine_boiler",
            "machine_combustion_engine", "machine_condenser", "machine_controller",
            "machine_diesel", "machine_fluidtank", "machine_supercomputer",
            "pwr_control", "pwr_controller", "radar_screen", "rbmk_absorber",
            "rbmk_autoloader", "rbmk_blank", "rbmk_boiler", "rbmk_console",
            "rbmk_control", "rbmk_control_auto", "rbmk_control_mod", "rbmk_cooler",
            "rbmk_crane_console", "rbmk_debris", "rbmk_display", "rbmk_display_blank",
            "rbmk_fuel_rod", "rbmk_fuel_rod_moderated", "rbmk_gauge", "rbmk_graph",
            "rbmk_heater", "rbmk_indicator", "rbmk_key_pad", "rbmk_lever", "rbmk_loader",
            "rbmk_moderator", "rbmk_numitron", "rbmk_outgasser", "rbmk_reflector",
            "rbmk_steam_inlet", "rbmk_steam_outlet", "rbmk_storage", "rbmk_terminal",
            "reinforced_lamp", "reinforced_light", "spotlight_halogen")));

    private CoreFacilityLayout() {
    }

    /** 核心区完整布局（不可变；坐标不重复）。 */
    public static List<FacilityBlock> core() {
        List<FacilityBlock> out = new ArrayList<FacilityBlock>();
        addShell(out);
        addOpening(out);
        addDfcArray(out);
        addControlRoom(out);
        addPumps(out);
        addBackupPower(out);
        return validate(out);
    }

    /** DFC 五件套（单独可查，供放置器与测试核对拓扑）。 */
    public static List<FacilityBlock> dfcArray() {
        List<FacilityBlock> out = new ArrayList<FacilityBlock>();
        addDfcArray(out);
        return Collections.unmodifiableList(out);
    }

    // ------------------------------------------------------------- 部门布局

    /** 开场区：爆炸残骸 + 瞒报终端 + 主控台（对应开场三拍的场景锚点）。 */
    private static void addOpening(List<FacilityBlock> out) {
        out.add(ntm(FacilityDepartment.OPENING, 0, 1, -12, "rbmk_debris", null));
        out.add(ntm(FacilityDepartment.OPENING, -4, 1, -12, "concrete_ext_hazard", null));
        out.add(ntm(FacilityDepartment.OPENING, 4, 1, -12, "concrete_ext_hazard", null));
        // 右键开 TerminalScreen 的"电脑"——本 mod 注册的终端方块
        out.add(new FacilityBlock(FacilityDepartment.OPENING, 0, 1, -10, ZZ, TERMINAL, null));
        out.add(ntm(FacilityDepartment.OPENING, 2, 1, -10, "rbmk_console", null));
        out.add(ntm(FacilityDepartment.OPENING, -2, 1, -10, "deco_computer", null));
        out.add(ntm(FacilityDepartment.OPENING, -6, 1, -12, "reinforced_lamp", null));
        out.add(ntm(FacilityDepartment.OPENING, 6, 1, -12, "reinforced_lamp", null));
    }

    /**
     * DFC 核心厅：五件套按 NTM 26.3 真实光束拓扑摆放。
     *
     * <p>emitter(0,4,-4) SOUTH → core(0,4,0) → receiver(0,4,4) NORTH；
     * injector(-4,4,0) EAST → core；stabilizer(4,4,0) WEST → core。
     * 四条光束通道上除 core 外不放任何方块（validate 会校验）。
     */
    private static void addDfcArray(List<FacilityBlock> out) {
        int y = DFC_Y;
        out.add(ntm(FacilityDepartment.DFC_CORE, DFC_CORE_X, y, DFC_CORE_Z, "dfc_core", null));
        out.add(ntm(FacilityDepartment.DFC_CORE, DFC_CORE_X, y, DFC_CORE_Z - DFC_ARM,
                "dfc_emitter", "SOUTH"));
        out.add(ntm(FacilityDepartment.DFC_CORE, DFC_CORE_X, y, DFC_CORE_Z + DFC_ARM,
                "dfc_receiver", "NORTH"));
        out.add(ntm(FacilityDepartment.DFC_CORE, DFC_CORE_X - DFC_ARM, y, DFC_CORE_Z,
                "dfc_injector", "EAST"));
        out.add(ntm(FacilityDepartment.DFC_CORE, DFC_CORE_X + DFC_ARM, y, DFC_CORE_Z,
                "dfc_stabilizer", "WEST"));
    }

    /** 控制室：配置 control.room.nodes 的三节点 + 仪表（不声明 DFC 基线数）。 */
    private static void addControlRoom(List<FacilityBlock> out) {
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -12, 1, -4, "rbmk_console", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -12, 1, 0, "rbmk_terminal", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -12, 1, 4, "rbmk_display", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -12, 2, -4, "rbmk_gauge", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -12, 2, 0, "rbmk_indicator", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -12, 2, 4, "rbmk_graph", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -10, 1, -2, "rbmk_key_pad", null));
        out.add(ntm(FacilityDepartment.CONTROL_ROOM, -10, 1, 2, "rbmk_lever", null));
    }

    /** 泵房：主泵（flow_control_pump）与辅泵（fluid_pump）+ 管路。 */
    private static void addPumps(List<FacilityBlock> out) {
        out.add(ntm(FacilityDepartment.PUMPS, 12, 1, -4, "flow_control_pump", null));
        out.add(ntm(FacilityDepartment.PUMPS, 12, 1, 0, "fluid_pump", null));
        out.add(ntm(FacilityDepartment.PUMPS, 12, 1, 4, "machine_condenser", null));
        out.add(ntm(FacilityDepartment.PUMPS, 10, 1, -4, "deco_pipe_framed", null));
        out.add(ntm(FacilityDepartment.PUMPS, 10, 1, 0, "deco_pipe_framed_green", null));
        out.add(ntm(FacilityDepartment.PUMPS, 10, 1, 4, "fluid_switch", null));
    }

    /** 备电间：电池、插座、切换与配电（对应备用电源与断电切换）。 */
    private static void addBackupPower(List<FacilityBlock> out) {
        out.add(ntm(FacilityDepartment.BACKUP_POWER, 8, 1, 3, "machine_battery", null));
        out.add(ntm(FacilityDepartment.BACKUP_POWER, 8, 2, 3, "machine_battery_socket", null));
        out.add(ntm(FacilityDepartment.BACKUP_POWER, 8, 1, 5, "machine_battery_redd", null));
        out.add(ntm(FacilityDepartment.BACKUP_POWER, 10, 1, 3, "cable_switch", null));
        out.add(ntm(FacilityDepartment.BACKUP_POWER, 12, 1, 3, "pwr_control", null));
        out.add(ntm(FacilityDepartment.BACKUP_POWER, 12, 1, 5, "pwr_controller", null));
    }

    /** 围护：四区地坪 + 四角高柱 + 顶灯（纯建筑，不承载会话语义）。 */
    private static void addShell(List<FacilityBlock> out) {
        // 中央 DFC 厅 + 南侧开场区
        for (int x = -7; x <= 7; x++) {
            for (int z = -15; z <= 7; z++) {
                out.add(ntm(FacilityDepartment.SHELL, x, 0, z, "concrete_ext_machine", null));
            }
        }
        // 西侧控制室
        for (int x = -15; x <= -8; x++) {
            for (int z = -7; z <= 7; z++) {
                out.add(ntm(FacilityDepartment.SHELL, x, 0, z, "concrete_smooth", null));
            }
        }
        // 东侧泵房与备电间
        for (int x = 8; x <= 15; x++) {
            for (int z = -7; z <= 7; z++) {
                out.add(ntm(FacilityDepartment.SHELL, x, 0, z, "concrete_ext_machine_stripe", null));
            }
        }
        // DFC 厅四角支撑柱（不进光束通道）
        out.add(ntm(FacilityDepartment.SHELL, -6, 1, -6, "concrete_pillar", null));
        out.add(ntm(FacilityDepartment.SHELL, 6, 1, -6, "concrete_pillar", null));
        out.add(ntm(FacilityDepartment.SHELL, -6, 1, 6, "concrete_pillar", null));
        out.add(ntm(FacilityDepartment.SHELL, 6, 1, 6, "concrete_pillar", null));
        // 四角高柱
        int[][] corners = {{-15, -15}, {15, -15}, {-15, 7}, {15, 7}};
        for (int[] c : corners) {
            for (int y = 1; y <= 5; y++) {
                out.add(ntm(FacilityDepartment.SHELL, c[0], y, c[1], "concrete_pillar", null));
            }
        }
        // 顶灯（y=5，不挡 y=4 光束）
        out.add(ntm(FacilityDepartment.SHELL, -6, 5, -12, "reinforced_lamp", null));
        out.add(ntm(FacilityDepartment.SHELL, 6, 5, -12, "reinforced_lamp", null));
        out.add(ntm(FacilityDepartment.SHELL, -12, 5, 0, "reinforced_lamp", null));
        out.add(ntm(FacilityDepartment.SHELL, 12, 5, 0, "reinforced_lamp", null));
    }

    private static FacilityBlock ntm(FacilityDepartment dept, int dx, int dy, int dz,
                                     String path, String facing) {
        return new FacilityBlock(dept, dx, dy, dz, NTM, path, facing);
    }

    // ------------------------------------------------------------- 守卫

    /**
     * 布局守卫：坐标不重复、方块 ID 在已核实清单内、部门齐全、
     * DFC 五件套拓扑正确且光束通道无遮挡。失败大声抛 IAE。
     */
    public static List<FacilityBlock> validate(List<FacilityBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("facility layout must not be empty");
        }
        Set<String> positions = new HashSet<String>();
        Set<String> dfcParts = new HashSet<String>();
        Set<FacilityDepartment> depts = new HashSet<FacilityDepartment>();
        for (FacilityBlock b : blocks) {
            if (b == null) {
                throw new IllegalArgumentException("null block in facility layout");
            }
            String key = b.dx() + "," + b.dy() + "," + b.dz();
            if (!positions.add(key)) {
                throw new IllegalArgumentException("duplicate facility position: " + key);
            }
            if (NTM.equals(b.namespace()) && !KNOWN_NTM_BLOCKS.contains(b.path())) {
                throw new IllegalArgumentException("unverified NTM block: " + b.id());
            }
            if (!NTM.equals(b.namespace()) && !(ZZ.equals(b.namespace()) && TERMINAL.equals(b.path()))) {
                throw new IllegalArgumentException("unverified block id: " + b.id());
            }
            depts.add(b.department());
            if (b.department() == FacilityDepartment.DFC_CORE && b.namespace().equals(NTM)
                    && b.path().startsWith("dfc_")) {
                dfcParts.add(b.path());
            }
        }
        for (String required : List.of("dfc_core", "dfc_emitter", "dfc_injector",
                "dfc_receiver", "dfc_stabilizer")) {
            if (!dfcParts.contains(required)) {
                throw new IllegalArgumentException("DFC array missing " + required);
            }
        }
        if (depts.size() != FacilityDepartment.values().length) {
            throw new IllegalArgumentException("facility departments incomplete: " + depts);
        }
        // 光束通道：emitter→core→receiver 与 injector/stabilizer→core 之间除 core 外全空
        Set<String> beamPath = new HashSet<String>();
        for (int i = 1; i < DFC_ARM; i++) {
            beamPath.add((DFC_CORE_X) + "," + DFC_Y + "," + (DFC_CORE_Z - i));
            beamPath.add((DFC_CORE_X) + "," + DFC_Y + "," + (DFC_CORE_Z + i));
            beamPath.add((DFC_CORE_X - i) + "," + DFC_Y + "," + (DFC_CORE_Z));
            beamPath.add((DFC_CORE_X + i) + "," + DFC_Y + "," + (DFC_CORE_Z));
        }
        for (String p : beamPath) {
            if (positions.contains(p)) {
                throw new IllegalArgumentException("DFC beam path obstructed at " + p);
            }
        }
        return Collections.unmodifiableList(new ArrayList<FacilityBlock>(blocks));
    }
}
