package com.emuyx.geyserrefine.extension;

import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.InventoryTransactionType;
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket;
import org.geysermc.geyser.entity.type.Entity;
import org.geysermc.geyser.entity.type.player.SessionPlayerEntity;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundMovePlayerPosPacket;

/**
 * Optional reach-style latency compensation.
 *
 * <p>Bedrock↔Java latency can make the client attack just outside the Java server's reach even
 * though it looks valid locally. When enabled, an attack that is only slightly out of range sends
 * a temporary serverbound position closer to the target, then restores the real position. This is
 * deliberately limited to a small extra distance, and is off by default because movement
 * validation/anti-cheat may flag it.</p>
 *
 * <p>This does not change damage, knockback or the server's authoritative target position.</p>
 */
public final class PvpReach {

    /** Vanilla Java entity interaction distance. */
    private static final double BASE_REACH = 3.0;
    private static final int ACTION_ATTACK = 1;

    private PvpReach() {
    }

    /**
     * @return a restore action if a temporary position was sent, otherwise {@code null}.
     */
    public static Runnable begin(GeyserSession session, InventoryTransactionPacket packet) {
        if (!GeyserRefineConfig.isPvpCompensationEnabled() || session.isClosed()) {
            return null;
        }
        var storage = GeyserRefineExtension.getToastStorage();
        if (storage == null || session.xuid() == null
                || !storage.getPvpCompensation(session.xuid())) {
            return null;
        }
        if (packet.getTransactionType() != InventoryTransactionType.ITEM_USE_ON_ENTITY
                || packet.getActionType() != ACTION_ATTACK) {
            return null;
        }

        double extra = GeyserRefineConfig.getPvpReachExtra();
        if (extra <= 0) {
            return null;
        }

        SessionPlayerEntity player = session.getPlayerEntity();
        Entity target = session.getEntityCache().getEntityByGeyserId(packet.getRuntimeEntityId());
        if (player == null || target == null || target == player) {
            return null;
        }

        Vector3f playerPos = player.position();
        Vector3f targetPos = target.position();
        double dx = targetPos.getX() - playerPos.getX();
        double dy = targetPos.getY() - playerPos.getY();
        double dz = targetPos.getZ() - playerPos.getZ();
        double horizontal = Math.hypot(dx, dz);

        if (horizontal <= BASE_REACH || horizontal > BASE_REACH + extra || Math.abs(dy) > 2.5) {
            return null;
        }

        // Put the player just inside vanilla reach of the target, then restore immediately after
        // the attack packet has been forwarded. Capture the original values before sending.
        double fakeDistance = BASE_REACH - 0.15;
        double scale = fakeDistance / horizontal;
        double fakeX = playerPos.getX() + dx * scale;
        double fakeZ = playerPos.getZ() + dz * scale;
        double fakeY = playerPos.getY();
        boolean onGround = player.isOnGround();

        session.sendDownstreamGamePacket(new ServerboundMovePlayerPosPacket(
                onGround, false, fakeX, fakeY, fakeZ));
        if (GeyserRefineConfig.isDebug()) {
            GeyserRefineExtension.getLogger().info("[PVP-REACH] spoof attack distance="
                    + String.format(java.util.Locale.ROOT, "%.2f", horizontal)
                    + " (max=" + BASE_REACH + "+" + extra + ")");
        }

        final double originalX = playerPos.getX();
        final double originalY = playerPos.getY();
        final double originalZ = playerPos.getZ();
        return () -> {
            if (!session.isClosed()) {
                session.sendDownstreamGamePacket(new ServerboundMovePlayerPosPacket(
                        onGround, false, originalX, originalY, originalZ));
            }
        };
    }
}
