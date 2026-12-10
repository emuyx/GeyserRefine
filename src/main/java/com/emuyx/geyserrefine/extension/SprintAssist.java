package com.emuyx.geyserrefine.extension;

import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData;
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket;
import org.geysermc.geyser.entity.type.player.SessionPlayerEntity;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerState;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundPlayerCommandPacket;

/**
 * Sustains sprint state for Bedrock players.
 *
 * <p>Force sprint keeps the player sprinting while moving. The optional PvP compensation
 * additionally re-asserts an already-active sprint after damage or an attack, so latency and
 * Bedrock's local sprint cancellation do not drop the Java server's sprint state.</p>
 *
 * <p>This is client-side input compensation only. Damage, reach and knockback remain fully
 * server-authoritative and cannot be changed by a Geyser extension.</p>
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

    public static boolean pvpCompensationEnabled() {
        return GeyserRefineConfig.isPvpCompensationEnabled();
    }

    public static boolean shouldSprint(PlayerAuthInputPacket packet) {
        return packet.getMotion().getY() > 0.1f
                && !packet.getInputData().contains(PlayerAuthInputData.SNEAKING);
    }

    /**
     * @return whether PvP compensation should preserve an already-active sprint on this input.
     */
    public static boolean keepSprint(GeyserSession session, PlayerAuthInputPacket packet) {
        return pvpCompensationEnabled() && session.isSprinting() && shouldSprint(packet);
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

    /**
     * Called after a damage or attack packet was forwarded to Java. Force sprint always
     * re-asserts; PvP compensation only restores a sprint the player already had.
     */
    public static void reassertAfterCombat(GeyserSession session, boolean wasSprinting) {
        if (forceSprintEnabled(session) || (pvpCompensationEnabled() && wasSprinting)) {
            reassert(session);
        }
    }

    /** Periodic re-assert used by PlayerAuthInput to recover from server-side cancellation. */
    public static boolean shouldReassertNow(GeyserSession session) {
        return !session.isSprinting()
                || Math.floorMod(session.getTicks(), REASSERT_INTERVAL_TICKS) == 0;
    }
}
