package com.emuyx.geyserrefine.extension.translator;

import com.emuyx.geyserrefine.extension.GeyserRefineConfig;
import com.emuyx.geyserrefine.extension.GeyserRefineExtension;
import com.emuyx.geyserrefine.extension.SprintAssist;
import com.emuyx.geyserrefine.extension.spear.SpearSounds;
import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.cloudburstmc.protocol.bedrock.packet.InteractPacket;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.Translator;
import org.geysermc.geyser.translator.protocol.bedrock.entity.player.BedrockInteractTranslator;

/**
 * 包裹 Geyser 的 {@link BedrockInteractTranslator}：持矛戳刺命中时播放矛的专属命中音。
 * <p>
 * 普通攻击的命中音（{@code game.player.attack.strong}）不在此处理——基岩普通攻击走
 * {@code InventoryTransactionPacket} 的 {@code ITEM_USE_ON_ENTITY}，见
 * {@link GeyserRefineInventoryTransactionTranslator}。其余交互仍交由原翻译器处理。
 */
@Translator(packet = InteractPacket.class)
public class GeyserRefineInteractTranslator extends BedrockInteractTranslator {

    @Override
    public void translate(GeyserSession session, InteractPacket packet) {
        boolean wasSprinting = session.isSprinting();
        if (packet.getAction() == InteractPacket.Action.DAMAGE) {
            // 用"最近是否戳刺过"判定矛，而非手持物品（换手后手持状态可能滞后）
            // 注意：普通攻击的命中音在 GeyserRefineInventoryTransactionTranslator 中处理
            // （基岩普通攻击走 ITEM_USE_ON_ENTITY，不经过本包），此处只负责矛。
            if (GeyserRefineConfig.isSpearFixEnabled()
                    && hitSoundEnabled(session)
                    && SpearSounds.wasRecentThrust(session)) {
                SpearSounds.playHit(session, SpearSounds.heldSpearId(session));
            }
        }
        super.translate(session, packet);

        if (packet.getAction() == InteractPacket.Action.DAMAGE) {
            SprintAssist.reassertAfterCombat(session, wasSprinting);
        }
    }

    private static boolean hitSoundEnabled(GeyserSession session) {
        ToastSettingsStorage storage = GeyserRefineExtension.getToastStorage();
        return storage == null || storage.getHitEntitySound(session.xuid());
    }
}
