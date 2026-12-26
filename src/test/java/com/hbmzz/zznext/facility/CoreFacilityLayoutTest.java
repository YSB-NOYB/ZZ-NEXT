/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.facility;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CoreFacilityLayoutTest — 核心区设施布局的 headless 守卫。
 *
 * <p>锁住四条事实：①所有方块 ID 在已核实的 NTM 26.3 清单内；②DFC 五件套
 * 按 NTM 26.3 真实光束拓扑摆放、通道无遮挡；③坐标不重复、七部门齐全；
 * ④维护通道床连续、y=1..2 净空无阻挡、检修平台与踏步不侵入光束轴。
 * 不碰会话数值裁定（DFC 基线数 / scram 时序 / skip 策略），也不依赖 MC 类。
 */
class CoreFacilityLayoutTest {

    @Test
    void coreLayoutCoversEveryDepartmentWithoutDuplicatePositions() {
        List<FacilityBlock> layout = CoreFacilityLayout.core();
        Set<FacilityDepartment> depts = new HashSet<FacilityDepartment>();
        Set<String> positions = new HashSet<String>();
        for (FacilityBlock b : layout) {
            depts.add(b.department());
            assertTrue(positions.add(b.dx() + "," + b.dy() + "," + b.dz()),
                    "duplicate position: " + b);
        }
        assertEquals(7, depts.size(), "七部门齐全（含维护通道）");
        assertEquals(FacilityDepartment.values().length, depts.size());
        assertTrue(layout.size() > 400, "核心区含地坪与围护，格数应成规模: " + layout.size());
    }

    @Test
    void everyBlockIdIsInVerifiedNtmceInventoryOrOwnTerminal() {
        for (FacilityBlock b : CoreFacilityLayout.core()) {
            if (CoreFacilityLayout.NTM.equals(b.namespace())) {
                assertTrue(CoreFacilityLayout.KNOWN_NTM_BLOCKS.contains(b.path()),
                        "unverified NTM block: " + b.id());
            } else {
                assertEquals(CoreFacilityLayout.ZZ, b.namespace());
                assertEquals(CoreFacilityLayout.TERMINAL, b.path());
            }
        }
        assertEquals(79, CoreFacilityLayout.KNOWN_NTM_BLOCKS.size(),
                "清单 79 个方块与 _tmp/zzcore-ntmce/MANIFEST.md 一致");
    }

    @Test
    void dfcArrayFollowsNtm263BeamTopology() {
        List<FacilityBlock> dfc = CoreFacilityLayout.dfcArray();
        assertEquals(5, dfc.size(), "DFC 五件套完整");
        FacilityBlock core = one(dfc, "dfc_core");
        FacilityBlock emitter = one(dfc, "dfc_emitter");
        FacilityBlock receiver = one(dfc, "dfc_receiver");
        FacilityBlock injector = one(dfc, "dfc_injector");
        FacilityBlock stabilizer = one(dfc, "dfc_stabilizer");

        assertEquals(core.dy(), emitter.dy());
        assertEquals(core.dy(), receiver.dy());
        assertEquals(core.dy(), injector.dy());
        assertEquals(core.dy(), stabilizer.dy());

        // emitter 沿 SOUTH(+Z) 射向 core
        assertEquals(core.dx(), emitter.dx());
        assertEquals(core.dz() - CoreFacilityLayout.DFC_ARM, emitter.dz());
        assertEquals("SOUTH", emitter.facing());
        // receiver 在 core 另一侧，FACING=NORTH（与 travel=SOUTH 相反，符合源码校验）
        assertEquals(core.dx(), receiver.dx());
        assertEquals(core.dz() + CoreFacilityLayout.DFC_ARM, receiver.dz());
        assertEquals("NORTH", receiver.facing());
        // injector 沿 EAST(+X) 找 core（DfcBeamPath.chamber）
        assertEquals(core.dx() - CoreFacilityLayout.DFC_ARM, injector.dx());
        assertEquals(core.dz(), injector.dz());
        assertEquals("EAST", injector.facing());
        // stabilizer 沿 WEST(-X) 找 core
        assertEquals(core.dx() + CoreFacilityLayout.DFC_ARM, stabilizer.dx());
        assertEquals(core.dz(), stabilizer.dz());
        assertEquals("WEST", stabilizer.facing());
    }

    @Test
    void openingHasTerminalAndDebrisControlRoomHasThreeNodes() {
        List<FacilityBlock> layout = CoreFacilityLayout.core();
        assertTrue(layout.stream().anyMatch(b -> b.department() == FacilityDepartment.OPENING
                && (CoreFacilityLayout.ZZ + ":" + CoreFacilityLayout.TERMINAL).equals(b.id())),
                "开场区必须有右键开界面的终端电脑");
        assertTrue(layout.stream().anyMatch(b -> b.department() == FacilityDepartment.OPENING
                && "rbmk_debris".equals(b.path())), "开场区必须有爆炸残骸");
        long nodes = layout.stream().filter(b -> b.department() == FacilityDepartment.CONTROL_ROOM
                && (b.path().equals("rbmk_console") || b.path().equals("rbmk_terminal")
                    || b.path().equals("rbmk_display"))).count();
        assertEquals(3, nodes, "控制室对应配置 control.room.nodes 三节点（不声明 DFC 基线数）");
    }

    @Test
    void pumpsAndBackupPowerDepartmentsArePresent() {
        List<FacilityBlock> layout = CoreFacilityLayout.core();
        assertTrue(layout.stream().anyMatch(b -> b.department() == FacilityDepartment.PUMPS
                && "flow_control_pump".equals(b.path())), "主泵");
        assertTrue(layout.stream().anyMatch(b -> b.department() == FacilityDepartment.PUMPS
                && "fluid_pump".equals(b.path())), "辅泵");
        assertTrue(layout.stream().anyMatch(b -> b.department() == FacilityDepartment.BACKUP_POWER
                && "machine_battery".equals(b.path())), "备电电池");
        assertTrue(layout.stream().anyMatch(b -> b.department() == FacilityDepartment.BACKUP_POWER
                && "cable_switch".equals(b.path())), "配电切换");
    }

    @Test
    void maintenanceCorridorsAreContinuousAndClear() {
        List<FacilityBlock> layout = CoreFacilityLayout.core();
        Set<String> positions = new HashSet<String>();
        for (FacilityBlock b : layout) {
            positions.add(b.dx() + "," + b.dy() + "," + b.dz());
        }
        Set<String> bed = CoreFacilityLayout.maintenanceFloor();
        assertTrue(bed.size() > 100, "主通道 + 环廊 + 支带成规模: " + bed.size());
        for (String p : bed) {
            assertTrue(positions.contains(p.replace(",", ",0,")), "通道床缺格: " + p);
        }
        for (FacilityBlock b : layout) {
            if (b.dy() == 0 && bed.contains(b.dx() + "," + b.dz())) {
                assertEquals("concrete_ext_hazard", b.path(), "通道床用警示地坪标识: " + b);
            }
        }
        for (String p : CoreFacilityLayout.maintenanceClearance()) {
            assertFalse(positions.contains(p.replace(",", ",1,")), "净空 y=1 被挡: " + p);
            assertFalse(positions.contains(p.replace(",", ",2,")), "净空 y=2 被挡: " + p);
        }
        // 维护通道实体元素齐全：门框立柱 / 管线 / 顶灯 / 读数点
        long pillars = layout.stream().filter(b -> b.department() == FacilityDepartment.MAINTENANCE
                && "concrete_pillar".equals(b.path())).count();
        long pipes = layout.stream().filter(b -> b.department() == FacilityDepartment.MAINTENANCE
                && b.path().startsWith("deco_pipe_framed")).count();
        long lamps = layout.stream().filter(b -> b.department() == FacilityDepartment.MAINTENANCE
                && (b.path().endsWith("lamp") || b.path().startsWith("lamp_"))).count();
        assertEquals(24, pillars, "四处入口门框各两根立柱、每根 3 格");
        assertEquals(32, pipes, "环廊外侧四边管线桥架");
        assertEquals(10, lamps, "维护通道顶灯");
    }

    @Test
    void dfcMaintenancePlatformAndStairsReachUpperDeck() {
        List<FacilityBlock> layout = CoreFacilityLayout.core();
        long deck = layout.stream().filter(b -> b.department() == FacilityDepartment.MAINTENANCE
                && b.dy() == 3 && "block_steel".equals(b.path())).count();
        assertEquals(36, deck, "y=3 钢格栅检修平台环绕五件套外侧");
        long steps = layout.stream().filter(b -> b.department() == FacilityDepartment.MAINTENANCE
                && "concrete_ext_hazard".equals(b.path()) && b.dy() >= 1 && b.dy() <= 3).count();
        assertEquals(12, steps, "四角踏步 y=1..3 上检修平台");
        long gauges = layout.stream().filter(b -> b.department() == FacilityDepartment.MAINTENANCE
                && b.dy() == 4 && ("rbmk_gauge".equals(b.path())
                || "rbmk_indicator".equals(b.path()))).count();
        assertEquals(4, gauges, "平台旁四处检修读数点");
        // 平台与踏步绝不侵入 y=4 光束通道
        for (FacilityBlock b : layout) {
            if (b.department() == FacilityDepartment.MAINTENANCE
                    && (b.dy() == 3 || b.dy() == 4)) {
                assertFalse((b.dx() == 0 && Math.abs(b.dz()) <= CoreFacilityLayout.DFC_ARM)
                                || (b.dz() == 0 && Math.abs(b.dx()) <= CoreFacilityLayout.DFC_ARM),
                        "维护结构挡住 DFC 光束轴: " + b);
            }
        }
    }

    @Test
    void guardsRejectBadShapesAndObstructedBeamPath() {
        assertThrows(IllegalArgumentException.class, () -> CoreFacilityLayout.validate(null));
        assertThrows(IllegalArgumentException.class, () -> new FacilityBlock(
                FacilityDepartment.SHELL, 0, 0, 0, "hbm", "dfc_core", "SIDEWAYS"));

        // 在光束通道塞一格 → 必须拒（DFC 光束会被挡断）
        List<FacilityBlock> obstructed = new ArrayList<FacilityBlock>(CoreFacilityLayout.core());
        obstructed.add(new FacilityBlock(FacilityDepartment.SHELL, 0, CoreFacilityLayout.DFC_Y,
                CoreFacilityLayout.DFC_CORE_Z - 1, CoreFacilityLayout.NTM, "block_steel", null));
        assertThrows(IllegalArgumentException.class, () -> CoreFacilityLayout.validate(obstructed));

        // 未核实方块 → 必须拒
        List<FacilityBlock> unknown = new ArrayList<FacilityBlock>(CoreFacilityLayout.core());
        unknown.add(new FacilityBlock(FacilityDepartment.SHELL, 0, 9, 0,
                CoreFacilityLayout.NTM, "made_up_block", null));
        assertThrows(IllegalArgumentException.class, () -> CoreFacilityLayout.validate(unknown));

        // 堵住维护通道净空 → 必须拒
        List<FacilityBlock> blocked = new ArrayList<FacilityBlock>(CoreFacilityLayout.core());
        blocked.add(new FacilityBlock(FacilityDepartment.SHELL, 0, 1, -3,
                CoreFacilityLayout.NTM, "block_steel", null));
        assertThrows(IllegalArgumentException.class, () -> CoreFacilityLayout.validate(blocked));

        // 抽掉一格通道床 → 必须拒
        List<FacilityBlock> gap = new ArrayList<FacilityBlock>();
        for (FacilityBlock b : CoreFacilityLayout.core()) {
            if (!(b.dx() == 0 && b.dy() == 0 && b.dz() == -3)) {
                gap.add(b);
            }
        }
        assertThrows(IllegalArgumentException.class, () -> CoreFacilityLayout.validate(gap));
    }

    @Test
    void layoutIsImmutableAndFacingNamesAreSixDirections() {
        List<FacilityBlock> layout = CoreFacilityLayout.core();
        assertThrows(UnsupportedOperationException.class, () -> layout.clear());
        assertTrue(FacilityBlock.isValidFacing("NORTH"));
        assertTrue(FacilityBlock.isValidFacing("DOWN"));
        assertFalse(FacilityBlock.isValidFacing("UPWARD"));
        assertFalse(layout.stream().anyMatch(b -> b.facing() != null
                && !FacilityBlock.isValidFacing(b.facing())));
    }

    private static FacilityBlock one(List<FacilityBlock> list, String path) {
        return list.stream().filter(b -> path.equals(b.path())).findFirst()
                .orElseThrow(() -> new AssertionError("missing " + path));
    }
}
