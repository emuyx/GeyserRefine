package com.emuyx.geyserrefine.extension.combat;

import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.pack.ResourcePack;
import org.geysermc.geyser.session.GeyserSession;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks sessions that actually load the standalone GeyserRefine combat resource pack.
 *
 * <p>The pack is distributed separately (not bundled into the extension jar), so all
 * state-driven features (the full-cooldown crosshair indicator and the strong-hit sound
 * gating) only apply when this UUID is present in the session's resource pack list.</p>
 */
public final class CombatPackSupport {

    /** Fixed UUID of the standalone combat pack's manifest header. */
    public static final UUID COMBAT_PACK_UUID = UUID.fromString("6a1f3c9e-2b7d-4e5a-9c8f-1d2e3f4a5b6c");

    private static final Set<GeyserSession> ACTIVE_SESSIONS = ConcurrentHashMap.newKeySet();

    private CombatPackSupport() {
    }

    public static void detectAndRemember(SessionLoadResourcePacksEvent event, GeyserSession session) {
        if (event == null || session == null) {
            return;
        }
        boolean present = false;
        for (ResourcePack pack : event.resourcePacks()) {
            try {
                if (COMBAT_PACK_UUID.equals(pack.uuid())) {
                    present = true;
                    break;
                }
            } catch (Exception ignored) {
            }
        }
        if (present) {
            ACTIVE_SESSIONS.add(session);
        } else {
            ACTIVE_SESSIONS.remove(session);
        }
    }

    public static boolean isActive(GeyserSession session) {
        return session != null && ACTIVE_SESSIONS.contains(session);
    }

    public static void clear(GeyserSession session) {
        if (session != null) {
            ACTIVE_SESSIONS.remove(session);
        }
    }
}
