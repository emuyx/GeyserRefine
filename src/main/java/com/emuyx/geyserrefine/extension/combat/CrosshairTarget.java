package com.emuyx.geyserrefine.extension.combat;

import org.cloudburstmc.math.vector.Vector3f;
import org.geysermc.geyser.entity.type.Entity;
import org.geysermc.geyser.entity.type.LivingEntity;
import org.geysermc.geyser.entity.type.player.SessionPlayerEntity;
import org.geysermc.geyser.session.GeyserSession;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * Checks whether the player's crosshair currently points at a living entity within vanilla
 * Java attack reach. Must be called on the session's event loop thread.
 */
public final class CrosshairTarget {

    /** Vanilla Java entity attack reach. */
    private static final double REACH = 3.0;

    /** Approximate standing eye height, matching other GeyserRefine sound positioning. */
    private static final double EYE_HEIGHT = 1.62;

    /**
     * Resolved reflectively because Geyser-Spigot builds can expose a different fastutil
     * {@code Long2ObjectMap} type than the compile-time snapshot, which would otherwise cause
     * a {@link NoSuchMethodError}. The returned object always implements {@link Map}.
     */
    private static final Method GET_ENTITIES_UNSAFE = resolveGetEntitiesUnsafe();

    private CrosshairTarget() {
    }

    private static Method resolveGetEntitiesUnsafe() {
        try {
            Class<?> cacheClass = Class.forName("org.geysermc.geyser.session.cache.EntityCache");
            return cacheClass.getMethod("getEntitiesUnsafe");
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean hasLivingTarget(GeyserSession session) {
        SessionPlayerEntity player = session.getPlayerEntity();
        if (player == null) {
            return false;
        }
        Vector3f feet = player.position();
        if (feet == null) {
            return false;
        }

        double yaw = Math.toRadians(player.getYaw());
        double pitch = Math.toRadians(player.getPitch());
        double cosPitch = Math.cos(pitch);
        double dirX = -Math.sin(yaw) * cosPitch;
        double dirY = -Math.sin(pitch);
        double dirZ = Math.cos(yaw) * cosPitch;

        double originX = feet.getX();
        double originY = feet.getY() + EYE_HEIGHT;
        double originZ = feet.getZ();

        if (GET_ENTITIES_UNSAFE == null) {
            return false;
        }
        Object rawEntities;
        try {
            rawEntities = GET_ENTITIES_UNSAFE.invoke(session.getEntityCache());
        } catch (Throwable ignored) {
            return false;
        }
        if (!(rawEntities instanceof Map<?, ?> entities)) {
            return false;
        }

        for (Object value : entities.values()) {
            if (!(value instanceof Entity entity) || entity == player
                    || !(entity instanceof LivingEntity living) || !living.isAlive()) {
                continue;
            }
            Vector3f pos = living.position();
            if (pos == null) {
                continue;
            }
            double halfWidth = living.getBoundingBoxWidth() / 2.0;
            double height = living.getBoundingBoxHeight();
            if (halfWidth <= 0.0 || height <= 0.0) {
                continue;
            }
            double t = rayBoxDistance(originX, originY, originZ, dirX, dirY, dirZ,
                    pos.getX() - halfWidth, pos.getY(), pos.getZ() - halfWidth,
                    pos.getX() + halfWidth, pos.getY() + height, pos.getZ() + halfWidth);
            if (t <= REACH) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the ray entry distance, or {@link Double#POSITIVE_INFINITY} when the ray misses.
     */
    private static double rayBoxDistance(double ox, double oy, double oz,
                                         double dx, double dy, double dz,
                                         double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        double tMin = 0.0;
        double tMax = REACH;

        double[] result = slab(ox, dx, minX, maxX, tMin, tMax);
        if (result == null) {
            return Double.POSITIVE_INFINITY;
        }
        tMin = result[0];
        tMax = result[1];

        result = slab(oy, dy, minY, maxY, tMin, tMax);
        if (result == null) {
            return Double.POSITIVE_INFINITY;
        }
        tMin = result[0];
        tMax = result[1];

        result = slab(oz, dz, minZ, maxZ, tMin, tMax);
        if (result == null) {
            return Double.POSITIVE_INFINITY;
        }
        tMin = result[0];
        tMax = result[1];

        return tMin <= tMax ? tMin : Double.POSITIVE_INFINITY;
    }

    private static double[] slab(double origin, double direction,
                                 double min, double max, double tMin, double tMax) {
        if (Math.abs(direction) < 1e-8) {
            if (origin < min || origin > max) {
                return null;
            }
            return new double[]{tMin, tMax};
        }
        double t1 = (min - origin) / direction;
        double t2 = (max - origin) / direction;
        if (t1 > t2) {
            double swap = t1;
            t1 = t2;
            t2 = swap;
        }
        tMin = Math.max(tMin, t1);
        tMax = Math.min(tMax, t2);
        if (tMin > tMax) {
            return null;
        }
        return new double[]{tMin, tMax};
    }
}
