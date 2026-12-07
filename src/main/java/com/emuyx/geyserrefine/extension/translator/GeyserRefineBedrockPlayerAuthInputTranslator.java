package com.emuyx.geyserrefine.extension.translator;

import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData;
import org.cloudburstmc.protocol.bedrock.packet.PlaySoundPacket;
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket;
import org.geysermc.geyser.entity.EntitySpectateHelper;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.PacketTranslator;
import org.geysermc.geyser.translator.protocol.Translator;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerState;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundPlayerCommandPacket;

import java.util.Set;

/**
 * 包装最新 Geyser 的 {@code BedrockPlayerAuthInputTranslator}，只追加 GeyserRefine
 * 的客户端体验逻辑：
 *
 * <ul>
 *     <li>空挥音效：{@code MISSED_SWING} 时的基岩版 {@code game.player.attack.nodamage}；</li>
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

        // 最新 vanilla 已处理 MISSED_SWING 的 Java 侧动作与触屏挥手动画，
        // 这里只追加 GeyserRefine 的空挥音。
        delegate.translate(session, packet);

        if (missedSwing) {
            playMissSoundIfEnabled(session);
        }

        applyForceSprint(session, packet);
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
    private static void applyForceSprint(GeyserSession session, PlayerAuthInputPacket packet) {
        if (storage == null || session.isClosed() || EntitySpectateHelper.isSpectating(session)) {
            return;
        }
        if (!storage.getForceSprint(session.xuid())) {
            return;
        }

        Set<PlayerAuthInputData> inputData = packet.getInputData();
        boolean sneaking = inputData.contains(PlayerAuthInputData.SNEAKING);
        boolean shouldSprint = packet.getMotion().getY() > 0.1f && !sneaking;
        if (shouldSprint == session.isSprinting()) {
            return;
        }

        session.sendDownstreamGamePacket(new ServerboundPlayerCommandPacket(
                session.getPlayerEntity().javaId(),
                shouldSprint ? PlayerState.START_SPRINTING : PlayerState.STOP_SPRINTING
        ));
        session.setSprinting(shouldSprint);
    }
}
