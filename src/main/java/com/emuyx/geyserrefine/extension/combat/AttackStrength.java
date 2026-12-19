package com.emuyx.geyserrefine.extension.combat;

import org.geysermc.geyser.session.GeyserSession;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Java-style attack strength helpers derived from Geyser's cooldown state.
 *
 * <p>The fraction formula mirrors {@code org.geysermc.geyser.util.CooldownUtils#tickCooldown}
 * so the indicator matches Geyser's own cooldown bar.</p>
 */
public final class AttackStrength {

    /** Mirrors Java's "strong hit" threshold (attack strength > 0.9). */
    public static final double STRONG_THRESHOLD = 0.9;

    /**
     * Per-session timestamp of the last normal attack packet we observed. Used only for
     * sound gating because Geyser may reset {@code lastHitTime} from the client's attack
     * sound packet before the inventory transaction arrives.
     */
    private static final Map<GeyserSession, Long> LAST_ATTACK_MILLIS = new ConcurrentHashMap<>();

    private AttackStrength() {
    }

    public static boolean hasCooldown(GeyserSession session) {
        if (session == null) {
            return false;
        }
        double attackSpeed = session.getAttackSpeed();
        return attackSpeed > 0.0 && attackSpeed <= 20.0;
    }

    public static double fraction(GeyserSession session) {
        if (!hasCooldown(session)) {
            return 1.0;
        }
        long elapsed = System.currentTimeMillis() - session.getLastHitTime();
        if (elapsed <= 0) {
            return 0.0;
        }
        double tickrateMultiplier = Math.max(session.getMillisecondsPerTick() / 50.0f, 1.0);
        double value = (double) elapsed * session.getAttackSpeed() / (tickrateMultiplier * 1000.0);
        return Math.max(0.0, Math.min(1.0, value));
    }

    public static boolean isFull(GeyserSession session) {
        return fraction(session) >= 1.0;
    }

    /** Java {@code getCurrentItemAttackStrengthDelay()} in ticks. */
    public static double attackDelayTicks(GeyserSession session) {
        if (session == null) {
            return 0.0;
        }
        double attackSpeed = session.getAttackSpeed();
        return attackSpeed > 0.0 ? 20.0 / attackSpeed : Double.POSITIVE_INFINITY;
    }

    /**
     * Attack strength at the moment of a normal attack click, measured against the previous
     * click we observed and the current attack speed. Must be called before Geyser processes
     * the attack.
     */
    public static double attackStrengthBeforeHit(GeyserSession session) {
        if (session == null) {
            return 1.0;
        }
        long now = System.currentTimeMillis();
        Long previous = LAST_ATTACK_MILLIS.put(session, now);
        if (previous == null) {
            return 1.0;
        }
        if (!hasCooldown(session)) {
            return 1.0;
        }
        double tickrateMultiplier = Math.max(session.getMillisecondsPerTick() / 50.0f, 1.0);
        long elapsed = Math.max(0L, now - previous);
        double value = (double) elapsed * session.getAttackSpeed() / (tickrateMultiplier * 1000.0);
        return Math.max(0.0, Math.min(1.0, value));
    }

    public static void clear(GeyserSession session) {
        if (session != null) {
            LAST_ATTACK_MILLIS.remove(session);
        }
    }
}
