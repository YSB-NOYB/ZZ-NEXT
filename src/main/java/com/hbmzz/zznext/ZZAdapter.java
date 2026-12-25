/*
 * ZZ-NEXT - adapter between the zz-series buildings and zz-core logic,
 * ported to Minecraft 26.3 / NeoForge.
 * Copyright (C) 2026 Yang Sibo (ysb-discowave)
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, version 3.
 *
 * See NOTICE.md / LICENSE for details.
 */

package com.hbmzz.zznext;

import com.hbmzz.zznext.kernel.ZZKernelBridge;
import com.hbmzz.zznext.kernel.ZZKernelClock;

/**
 * ZZAdapter — the middle layer's front door (26.3 / NeoForge port).
 *
 * <p>Division of labour (director's ruling, 2026-12-24):
 * <ul>
 *   <li>zz (building line) owns blocks;</li>
 *   <li>zz-core owns logic plus the tablet and computer terminals;</li>
 *   <li>this mod owns ONLY the hand-off between them.</li>
 * </ul>
 *
 * <p>Seams mirror zz-core's four seams rather than inventing a new set
 * (director, 2026-12-24): {@code KernelBridge} / {@code KernelClock} /
 * {@code EventBus} / {@code ConfigSource}. The bridge is deliberately
 * thin (director: "桥接口先做薄一点") — v1 just has to connect zz blocks
 * to zz-core logic; the real kernel adapter lands with ZZCORE-NEXT.
 *
 * <p>This class is the 26.3 port of HBMZZ-ZZ's ZZAdapter (1.12.2 Forge):
 * same contract, same shape, verbatim seam names. It exists as the
 * prerequisite that ZZCORE-NEXT (the zz-core port) plugs into: the seams
 * are defined here first so the ported core has something stable to wire
 * against, and so tests can run headless before any Minecraft code moves.
 *
 * <p>Structure lives in:
 * <ul>
 *   <li>{@code com.hbmzz.zznext.kernel} — ZZKernelBridge / ZZKernelClock
 *       (zz-core kernel seam mirrors), SessionEventFan (EventBus mirror),
 *       CommandPort (tablet/computer command route-in);</li>
 *   <li>{@code com.hbmzz.zznext.config} — ZZConfigSource / ZZConfigKeys /
 *       ZZConfigLoaders (ConfigSource mirror, adapter-side keys only).</li>
 * </ul>
 *
 * <p>v1 shape: the adapter is a pair of ports — the block side subscribes to
 * session events it cares about, and the terminal side forwards operator
 * commands into the session. It holds no state machine of its own: the
 * state lives in zz-core's GameSession, and duplicating any of it here
 * would give two sources of truth.
 *
 * <p>STRUCTURE ONLY. No numeric constants, no tick lengths, no event-name
 * inventing: event names arrive from zz-core's SessionEvents, and this layer
 * forwards them verbatim so a pending NTMCE rename propagates by following,
 * not by re-deciding.
 */
public final class ZZAdapter {

    private ZZAdapter() {
        // front door, not instantiable on its own
    }

    /**
     * The kernel seam this adapter exposes to block-side code. v1 is a
     * typed window only — the concrete bridge (zz-core wired in as an
     * external jar) is supplied by the wiring program, never invented here.
     *
     * @throws IllegalArgumentException when the bridge is null
     */
    public static void requireKernelBridge(ZZKernelBridge bridge) {
        if (bridge == null) {
            throw new IllegalArgumentException("kernel bridge must not be null");
        }
        // the clock seam must travel with the bridge; a null clock would
        // force every caller to special-case "no time"
        if (bridge.clock() == null) {
            throw new IllegalArgumentException("kernel clock must not be null");
        }
    }
}