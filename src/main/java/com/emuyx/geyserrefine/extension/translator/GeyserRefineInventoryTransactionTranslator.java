package com.emuyx.geyserrefine.extension.translator;

import com.emuyx.geyserrefine.extension.GeyserRefineConfig;
import com.emuyx.geyserrefine.extension.GeyserRefineExtension;
import com.emuyx.geyserrefine.extension.PvpReach;
import com.emuyx.geyserrefine.extension.SprintAssist;
import com.emuyx.geyserrefine.extension.combat.AttackStrength;
import com.emuyx.geyserrefine.extension.combat.CombatPackSupport;
import com.emuyx.geyserrefine.extension.spear.SpearSounds;
import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.InventoryTransactionType;
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket;
import org.cloudburstmc.protocol.bedrock.packet.PlaySoundPacket;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.Translator;
import org.geysermc.geyser.translator.protocol.bedrock.BedrockInventoryTransactionTranslator;

/**
 * 包裹 Geyser 的 {@link BedrockInventoryTransactionTranslator}，承担两件事：
 *
 * <h3>1. 命中音效（无冷却）</h3>
 * 基岩版<b>普通攻击</b>不经过 {@code InteractPacket}，而是走本包的
 * {@code ITEM_USE_ON_ENTITY} + {@code actionType == 1}（Geyser 在此发送
 * {@code ServerboundAttackPacket}）。因此命中音必须挂在这里：
 * 每次击中实体都播放 {@code game.player.attack.strong}，不做任何间隔限流。
 * 持矛时改为播放矛的专属命中音。
 *
 * <h3>2. 矛的戳刺冷却</h3>
 * 矛的戳刺走 {@code ITEM_USE} + {@code actionType == 3}（STAB）。Geyser 原版在此
 * <b>不检查任何冷却</b>，每次点击都会发送 {@code ServerboundPlayerActionPacket(STAB)}
 * 与 {@code ServerboundSwingPacket}，导致他人按点击频率看到戳刺。
 */
@Translator(packet = InventoryTransactionPacket.class)
public class GeyserRefineInventoryTransactionTranslator extends BedrockInventoryTransactionTranslator {

    /** 基岩版命中音（基岩命名空间）。 */
    private static final String STRONG_SOUND = "game.player.attack.strong";

    /** ITEM_USE_ON_ENTITY 的 actionType：1 = 攻击实体。 */
    private static final int ACTION_ATTACK = 1;

    /** ITEM_USE 的 actionType：3 = 刺击（矛）。 */
    private static final int ACTION_STAB = 3;

    @Override
    public void translate(GeyserSession session, InventoryTransactionPacket packet) {
        boolean spearFix = GeyserRefineConfig.isSpearFixEnabled();
        boolean hitSound = hitSoundEnabled(session);
        String spearId = spearFix ? SpearSounds.heldSpearId(session) : null;

        boolean attackPacket = packet.getTransactionType() == InventoryTransactionType.ITEM_USE_ON_ENTITY
                && packet.getActionType() == ACTION_ATTACK;
        boolean combatPack = CombatPackSupport.isActive(session);
        boolean strongHit = true;
        // Measure attack strength BEFORE super.translate: Geyser resets lastHitTime while
        // processing the hit. With the combat pack, only full-strength attacks get the
        // supplementary immediate strong sound; the server's Java sound packets handle the rest.
        if (attackPacket && combatPack) {
            strongHit = AttackStrength.attackStrengthBeforeHit(session) >= AttackStrength.STRONG_THRESHOLD;
        }

        // ---- 命中音效：普通攻击 ----
        if (attackPacket) {
            if (spearFix && spearId != null && SpearSounds.wasRecentThrust(session)) {
                if (hitSound) {
                    SpearSounds.playHit(session, spearId);   // 矛：专属命中音
                }
            } else if (hitSound && (!combatPack || strongHit)) {
                playStrong(session);                         // 其它：未装战斗包时每次都播；装包后按攻击强度门控
            }
        }

        // ---- 矛的戳刺冷却（攻速修复） ----
        if (spearFix && spearId != null) {
            boolean stab = packet.getTransactionType() == InventoryTransactionType.ITEM_USE
                    && packet.getActionType() == ACTION_STAB;
            boolean useOnEntity = packet.getTransactionType() == InventoryTransactionType.ITEM_USE_ON_ENTITY;
            if (stab || useOnEntity) {
                if (!SpearSounds.tryBeginThrust(session, spearId)) {
                    return; // 冷却内：不转发 STAB/attack/swing
                }
                if (stab) {
                    // 冷却外：播放未击中音（若随即命中，则由命中音覆盖）
                    SpearSounds.playMiss(session, spearId);
                }
            }
        }

        Runnable reachRestore = PvpReach.begin(session, packet);
        try {
            super.translate(session, packet);
        } finally {
            if (reachRestore != null) {
                reachRestore.run();
            }
        }

        // Java cancels sprint after a sprint attack. Re-assert forced sprint so the next hit
        // keeps its sprint knockback.
        if (packet.getTransactionType() == InventoryTransactionType.ITEM_USE_ON_ENTITY
                && packet.getActionType() == ACTION_ATTACK) {
            SprintAssist.reassertAfterCombat(session);
        }
    }

    private static boolean hitSoundEnabled(GeyserSession session) {
        ToastSettingsStorage storage = GeyserRefineExtension.getToastStorage();
        return storage == null || storage.getHitEntitySound(session.xuid());
    }

    /** 每次击中实体都播放，不做冷却限流。 */
    private static void playStrong(GeyserSession session) {
        try {
            PlaySoundPacket sound = new PlaySoundPacket();
            sound.setSound(STRONG_SOUND);
            sound.setPosition(session.getPlayerEntity().getPosition().add(0, 1.62f, 0));
            sound.setVolume(1.0f);
            sound.setPitch(1.0f);
            session.sendUpstreamPacket(sound);
        } catch (Exception ignored) {
        }
    }
}
