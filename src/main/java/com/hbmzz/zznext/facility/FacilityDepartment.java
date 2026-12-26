/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.facility;

/**
 * FacilityDepartment — zzcore 核心区设施部门（开场与 DFC 及其附属部门）。
 *
 * <p>部门划分照 zz-core 需求四条与配置三键对齐，不发明新的会话部门：
 * <ul>
 *   <li>{@link #OPENING} — 开场区：爆炸点、瞒报终端、电脑（对应三拍开场脚本）；</li>
 *   <li>{@link #DFC_CORE} — DFC 核心厅：五件套按 NTM 26.3 真实光束拓扑摆放；</li>
 *   <li>{@link #CONTROL_ROOM} — 控制室：{@code control.room.nodes} 的节点；</li>
 *   <li>{@link #PUMPS} — 主/辅泵（对应 mainpump / auxpump）；</li>
 *   <li>{@link #BACKUP_POWER} — 备电与配电切换；</li>
 *   <li>{@link #MAINTENANCE} — 维护通道：主通道、环廊、DFC 检修平台与管线照明；</li>
 *   <li>{@link #SHELL} — 围护、地坪、照明（纯建筑，不承载会话语义）。</li>
 * </ul>
 *
 * <p>THIN ON PURPOSE：部门名是建筑布局的分组标签，不是事件名或命令名，
 * 不进 SessionEvents，也不进 TerminalCommands 词表。
 */
public enum FacilityDepartment {
    OPENING,
    DFC_CORE,
    CONTROL_ROOM,
    PUMPS,
    BACKUP_POWER,
    MAINTENANCE,
    SHELL
}
