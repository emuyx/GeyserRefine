package com.emuyx.geyserrefine.extension;

import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData;
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket;
import org.geysermc.geyser.entity.type.player.SessionPlayerEntity;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerState;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundPlayerCommandPacket;

/**
 * Sustains force-sprint state for Bedrock players.
 *
 * <p>While moving, force sprint suppresses client-side STOP_SPRINTING and periodically
 * re-asserts START_SPRINTING so server-side damage/attack cancellation does not drop it.</p>
 */
public final class SprintAssist {

    /** How often an active forced sprint is re-sent to the Java server (ticks). */
    private static final int REASSERT_INTERVAL_TICKS = 10;

    private SprintAssist() {
    }

    public static boolean forceSprintEnabled(GeyserSession session) {
        ToastSettingsStorage storage = GeyserRefineExtension.getToastStorage();
        return storage != null && session.xuid() != null && storage.getForceSprint(session.xuid());
    }

    public static boolean shouldSprint(PlayerAuthInputPacket packet) {
        return packet.getMotion().getY() > 0.1f
                && !packet.getInputData().contains(PlayerAuthInputData.SNEAKING);
    }

    /** Suppress a client-initiated STOP_SPRINTING packet before vanilla handles it. */
    public static void suppressStop(PlayerAuthInputPacket packet) {
        packet.getInputData().remove(PlayerAuthInputData.STOP_SPRINTING);
    }

    public static void reassert(GeyserSession session) {
        if (session.isClosed()) {
            return;
        }
        SessionPlayerEntity entity = session.getPlayerEntity();
        if (entity == null) {
            return;
        }
        session.sendDownstreamGamePacket(new ServerboundPlayerCommandPacket(
                entity.javaId(), PlayerState.START_SPRINTING));
        session.setSprinting(true);
    }

    public static void stop(GeyserSession session) {
        if (session.isClosed()) {
            return;
        }
        SessionPlayerEntity entity = session.getPlayerEntity();
        if (entity == null) {
            return;
        }
        session.sendDownstreamGamePacket(new ServerboundPlayerCommandPacket(
                entity.javaId(), PlayerState.STOP_SPRINTING));
        session.setSprinting(false);
    }

    /** Re-assert force sprint after damage or an attack was forwarded to Java. */
    public static void reassertAfterCombat(GeyserSession session) {
        if (forceSprintEnabled(session)) {
            reassert(session);
        }
    }

    /** Periodic re-assert used by PlayerAuthInput to recover from server-side cancellation. */
    public static boolean shouldReassertNow(GeyserSession session) {
        return !session.isSprinting()
                || Math.floorMod(session.getTicks(), REASSERT_INTERVAL_TICKS) == 0;
    }
}
