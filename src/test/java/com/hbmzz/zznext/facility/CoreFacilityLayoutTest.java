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
 * <p>锁住三条事实：①所有方块 ID 在已核实的 NTM 26.3 清单内；②DFC 五件套
 * 按 NTM 26.3 真实光束拓扑摆放、通道无遮挡；③坐标不重复、六部门齐全。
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
        assertEquals(6, depts.size(), "六部门齐全");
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
