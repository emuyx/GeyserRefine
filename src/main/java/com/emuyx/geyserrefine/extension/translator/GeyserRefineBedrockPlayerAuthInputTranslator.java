package com.emuyx.geyserrefine.extension.translator;

import com.emuyx.geyserrefine.extension.SprintAssist;
import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.InputMode;
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData;
import org.cloudburstmc.protocol.bedrock.packet.PlaySoundPacket;
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket;
import org.geysermc.geyser.entity.EntitySpectateHelper;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.PacketTranslator;
import org.geysermc.geyser.translator.protocol.Translator;
import org.geysermc.geyser.util.CooldownUtils;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.GameMode;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerState;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundPlayerCommandPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundPunchPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundSpectatorActionPacket;

import java.util.OptionalInt;
import java.util.Set;

/**
 * 包装最新 Geyser 的 {@code BedrockPlayerAuthInputTranslator}，只追加 GeyserRefine
 * 的客户端体验逻辑：
 *
 * <ul>
 *     <li>空挥音效：{@code MISSED_SWING} 时的基岩版 {@code game.player.attack.nodamage}；</li>
 *     <li>触屏击空挥手：默认关闭，关闭时拦截 Geyser 为触屏玩家补发的挥手动画；</li>
 *     <li>强制疾跑：前进且未潜行时自动发送疾跑状态。</li>
 * </ul>
 *
 * <p>其余移动、载具、游泳、滑翔、spectator 等逻辑全部由 vanilla 翻译器处理，避免
 * 以前整段复制 2.12.0 输入逻辑后与新版 Geyser 分叉。</p>
 */
@Translator(packet = PlayerAuthInputPacket.class)
public final class GeyserRefineBedrockPlayerAuthInputTranslator extends PacketTranslator<PlayerAuthInputPacket> {

    private static ToastSettingsStorage storage;

    private final PacketTranslator<PlayerAuthInputPacket> delegate;

    public GeyserRefineBedrockPlayerAuthInputTranslator(PacketTranslator<PlayerAuthInputPacket> delegate) {
        this.delegate = delegate;
    }

    public static void setStorage(ToastSettingsStorage s) {
        storage = s;
    }

    @Override
    public boolean shouldExecuteInEventLoop() {
        return delegate.shouldExecuteInEventLoop();
    }

    @Override
    public void translate(GeyserSession session, PlayerAuthInputPacket packet) {
        boolean missedSwing = packet.getInputData().contains(PlayerAuthInputData.MISSED_SWING);

        // Geyser 会为触屏玩家在击空时补发一次挥手动画，原版 BDS 不会。
        // 个人设置默认关闭：关闭时先摘掉 MISSED_SWING 再交给 vanilla，
        // 避免 vanilla 发送 AnimatePacket，随后补回 Java 侧的击空处理。
        boolean suppressTouchSwing = missedSwing
                && packet.getInputMode() == InputMode.TOUCH
                && !touchSwingEnabled(session);

        // Force sprint / PvP compensation: do not let the client's local STOP_SPRINTING
        // (for example after taking damage) cancel an active sprint while still moving.
        boolean keepSprint = SprintAssist.keepSprint(session, packet);
        if (SprintAssist.shouldSprint(packet)
                && (SprintAssist.forceSprintEnabled(session) || keepSprint)) {
            SprintAssist.suppressStop(packet);
        }

        if (suppressTouchSwing) {
            packet.getInputData().remove(PlayerAuthInputData.MISSED_SWING);
            try {
                delegate.translate(session, packet);
            } finally {
                packet.getInputData().add(PlayerAuthInputData.MISSED_SWING);
            }
            replayMissedSwingActions(session);
        } else {
            delegate.translate(session, packet);
        }

        if (missedSwing) {
            playMissSoundIfEnabled(session);
        }

        applySprintAssist(session, packet);
    }

    private static boolean touchSwingEnabled(GeyserSession session) {
        return storage != null && session.xuid() != null
                && storage.getTouchSwing(session.xuid());
    }

    /**
     * 与最新 vanilla {@code BedrockPlayerAuthInputTranslator} 的 MISSED_SWING 分支保持一致，
     * 但不发送只针对触屏客户端的 AnimatePacket。升级 Geyser 时需要同步检查这一段。
     */
    private static void replayMissedSwingActions(GeyserSession session) {
        session.setLastAirHitTick(session.getTicks());

        if (session.getGameMode() == GameMode.SPECTATOR) {
            session.sendDownstreamGamePacket(new ServerboundSpectatorActionPacket(OptionalInt.empty()));
        } else if (session.getArmAnimationTicks() != 0 && session.getArmAnimationTicks() != 1) {
            session.sendDownstreamGamePacket(ServerboundPunchPacket.INSTANCE);
            session.activateArmAnimationTicking();
        }

        CooldownUtils.setCooldownHitTime(session);
    }

    private static void playMissSoundIfEnabled(GeyserSession session) {
        if (storage == null || session.isClosed() || EntitySpectateHelper.isSpectating(session)) {
            return;
        }
        if (storage.getMuteNodamageSound(session.xuid())) {
            return;
        }
        try {
            PlaySoundPacket nodamageSound = new PlaySoundPacket();
            nodamageSound.setSound("game.player.attack.nodamage");
            Vector3f headPos = session.getPlayerEntity().getPosition().add(0, 1.62f, 0);
            nodamageSound.setPosition(headPos);
            nodamageSound.setVolume(1.5f);
            nodamageSound.setPitch(1.0f);
            session.sendUpstreamPacket(nodamageSound);
        } catch (Exception ignored) {
        }
    }

    /**
     * 强制疾跑：前进时自动疾跑，停止前进或潜行时停止疾跑。
     * 在 vanilla 处理完输入后执行，确保最终状态以此为准。
     */
    private static void applySprintAssist(GeyserSession session, PlayerAuthInputPacket packet) {
        if (session.isClosed() || EntitySpectateHelper.isSpectating(session)) {
            return;
        }

        boolean forceSprint = SprintAssist.forceSprintEnabled(session);
        boolean pvpCompensation = SprintAssist.pvpCompensationEnabled();
        if (!forceSprint && !pvpCompensation) {
            return;
        }

        boolean shouldSprint = SprintAssist.shouldSprint(packet);
        if (forceSprint) {
            if (shouldSprint) {
                if (SprintAssist.shouldReassertNow(session)) {
                    SprintAssist.reassert(session);
                }
            } else if (session.isSprinting()) {
                SprintAssist.stop(session);
            }
            return;
        }

        // PvP compensation only sustains a sprint the player already had; it never starts one.
        if (session.isSprinting() && shouldSprint && SprintAssist.shouldReassertNow(session)) {
            SprintAssist.reassert(session);
        }
    }
}
