package com.emuyx.geyserrefine.extension.combat;

import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.util.CooldownUtils;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.GameMode;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Drives the Java-style full attack indicator in the standalone combat resource pack.
 *
 * <p>The pack's UI listens on the shared {@code #tip_text} channel for
 * {@code geyseropt:combat:full} / {@code geyseropt:combat:none}. While Geyser's own
 * cooldown bar is charging, this manager stays quiet so Geyser's {@code geyseropt:cooldown:}
 * updates keep driving the progress bar. Once the cooldown is full and a living entity is
 * under the crosshair, {@code full} is re-sent every tick so it is not lost to Geyser's
 * one-off {@code geyseropt:cooldown:non} clear packet.</p>
 */
public final class CombatIndicatorManager {

    private static final long INTERVAL_MS = 50L;

    private static final Set<GeyserSession> RUNNING = ConcurrentHashMap.newKeySet();
    private static final Set<GeyserSession> VISIBLE = ConcurrentHashMap.newKeySet();

    private CombatIndicatorManager() {
    }

    public static void start(GeyserSession session) {
        if (session == null || !RUNNING.add(session)) {
            return;
        }
        session.scheduleInEventLoop(new Runnable() {
            @Override
            public void run() {
                if (session.isClosed() || !RUNNING.contains(session)) {
                    RUNNING.remove(session);
                    VISIBLE.remove(session);
                    return;
                }
                tick(session);
                session.scheduleInEventLoop(this, INTERVAL_MS, TimeUnit.MILLISECONDS);
            }
        }, 200L, TimeUnit.MILLISECONDS);
    }

    private static void tick(GeyserSession session) {
        boolean show = false;
        try {
            if (CombatPackSupport.isActive(session)
                    && !session.isClosed()
                    && session.getGameMode() != GameMode.SPECTATOR
                    && session.getPreferencesCache().getCooldownPreference() == CooldownUtils.CooldownType.CROSSHAIR
                    && AttackStrength.hasCooldown(session)
                    && AttackStrength.attackDelayTicks(session) > 5.0
                    && AttackStrength.isFull(session)) {
                show = CrosshairTarget.hasLivingTarget(session);
            }
        } catch (Exception ignored) {
        }

        if (show) {
            send(session, "full");
            VISIBLE.add(session);
        } else if (VISIBLE.remove(session)) {
            send(session, "none");
        }
    }

    public static void stop(GeyserSession session) {
        if (session == null) {
            return;
        }
        RUNNING.remove(session);
        if (VISIBLE.remove(session) && !session.isClosed()) {
            send(session, "none");
        }
    }

    private static void send(GeyserSession session, String value) {
        try {
            session.sendJsonUIData("combat", value);
        } catch (Exception ignored) {
        }
    }
}
