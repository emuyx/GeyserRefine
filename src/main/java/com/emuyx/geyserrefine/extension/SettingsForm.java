package com.emuyx.geyserrefine.extension;

import com.emuyx.geyserrefine.extension.i18n.Lang;
import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.util.CooldownUtils;

import java.util.List;

/**
 * 综合设置表单（服务器设置入口用）。多语言，最前为语言选择与一次性"快速重连"。
 * <p>Paper 配对相关功能已移除；保留的均为扩展自身可独立生效的客户端设置。
 * 读取统一用 response.next()，顺序须与控件添加顺序一致。
 */
public class SettingsForm {

    private final ToastSettingsStorage storage;

    public SettingsForm(ToastSettingsStorage storage) {
        this.storage = storage;
    }

    public void open(GeyserSession session) {
        session.sendForm(buildForm(session));
    }

    public CustomForm buildForm(GeyserSession session) {
        String xuid = session.xuid();

        // 当前语言：下拉默认按存储的选择显示（auto 则显示"自动"）
        String savedLang = storage.getLanguage(xuid);
        String lang = Lang.resolve(session, storage);
        int langDropdownDefault = Lang.langIndex(savedLang == null ? "auto" : savedLang);

        boolean hitSound = storage.getHitEntitySound(xuid);
        boolean touchSwing = storage.getTouchSwing(xuid);
        boolean muteSound = storage.getMuteNodamageSound(xuid);
        boolean optionalPack = storage.getOptionalPackEnabled(xuid);
        boolean pvpCompensationAvailable = GeyserRefineConfig.isPvpCompensationEnabled();
        boolean pvpCompensation = storage.getPvpCompensation(xuid);
        boolean nightVisionAvailable = GeyserRefineConfig.isNightVisionEnabled();

        boolean nightVision = storage.getNightVision(xuid);
        boolean showCoordinates = storage.getShowCoordinates(xuid);
        boolean showDaysPlayed = storage.getShowDaysPlayed(xuid);
        boolean reduceParticles = storage.getReduceMiningParticles(xuid);
        boolean advancedTooltips = storage.getAdvancedTooltips(xuid);
        boolean customSkulls = storage.getCustomSkulls(xuid);
        boolean promptOnLinks = storage.getPromptOnLinks(xuid);
        boolean forceSprint = storage.getForceSprint(xuid);

        CooldownUtils.CooldownType cooldown = session.getPreferencesCache().getCooldownPreference();
        List<String> cooldownOptions = List.of(
                Lang.tr(lang, "cooldown.crosshair"),
                Lang.tr(lang, "cooldown.hotbar"),
                Lang.tr(lang, "cooldown.disabled"));
        int cooldownIndex = switch (cooldown) {
            case HOTBAR -> 1;
            case DISABLED -> 2;
            default -> 0;
        };

        CustomForm.Builder builder = CustomForm.builder()
                .title("§l§6" + Lang.tr(lang, "settings.title"))
                .dropdown(Lang.tr(lang, "settings.lang"),
                        List.of(Lang.langNames()), langDropdownDefault)
                .toggle(Lang.tr(lang, "quick.reconnect")
                        + "｜" + Lang.tr(lang, "quick.reconnect.desc"), false);

        // 客户端侧可独立生效的设置。Paper 配对相关的 preset/java-attack 已移除。
        builder.label("§6━ " + Lang.tr(lang, "sec.attack") + " ━")
                .toggle(Lang.tr(lang, "opt.hitsound") + "｜" + Lang.tr(lang, "opt.hitsound.desc"), hitSound)
                .toggle(Lang.tr(lang, "opt.touchswing") + "｜" + Lang.tr(lang, "opt.touchswing.desc"), touchSwing)
                .toggle(Lang.tr(lang, "opt.mutesound") + "｜" + Lang.tr(lang, "opt.mutesound.desc"), muteSound)
                .toggle(Lang.tr(lang, "opt.optionalpack") + "｜" + Lang.tr(lang, "opt.optionalpack.desc"), optionalPack);
        if (pvpCompensationAvailable) {
            builder.toggle(Lang.tr(lang, "opt.pvpcomp") + "｜" + Lang.tr(lang, "opt.pvpcomp.desc"), pvpCompensation);
        }
        builder.dropdown(Lang.tr(lang, "cooldown.indicator"), cooldownOptions, cooldownIndex);

        builder.label("§b━ " + Lang.tr(lang, "sec.aux") + " ━");
        // 夜视在 config.yml 中被禁用时不显示该项，读取顺序也相应跳过。
        if (nightVisionAvailable) {
            builder.toggle(Lang.tr(lang, "opt.nightvision") + "｜" + Lang.tr(lang, "opt.nightvision.desc"), nightVision);
        }
        builder.toggle(Lang.tr(lang, "opt.coords") + "｜" + Lang.tr(lang, "opt.coords.desc"), showCoordinates)
                .toggle(Lang.tr(lang, "opt.daysplayed") + "｜" + Lang.tr(lang, "opt.daysplayed.desc"), showDaysPlayed)
                .toggle(Lang.tr(lang, "opt.mining") + "｜" + Lang.tr(lang, "opt.mining.desc"), reduceParticles)
                .toggle(Lang.tr(lang, "opt.tooltips") + "｜" + Lang.tr(lang, "opt.tooltips.desc"), advancedTooltips)
                .toggle(Lang.tr(lang, "opt.skulls") + "｜" + Lang.tr(lang, "opt.skulls.desc"), customSkulls)
                .toggle(Lang.tr(lang, "opt.links") + "｜" + Lang.tr(lang, "opt.links.desc"), promptOnLinks)
                .toggle(Lang.tr(lang, "opt.forcesprint") + "｜" + Lang.tr(lang, "opt.forcesprint.desc"), forceSprint);

        return builder.validResultHandler(response -> {
            // 语言下拉（下标）
            int langChoice = ((Number) response.next()).intValue();
            String newLang = Lang.LANG_CODES[langChoice];
            boolean quickReconnect = response.next();

            // 攻击区
            boolean newHitSound = response.next();
            boolean newTouchSwing = response.next();
            boolean newMuteSound = response.next();
            boolean newOptionalPack = response.next();
            boolean newPvpCompensation = pvpCompensationAvailable ? response.next() : pvpCompensation;
            int cooldownIndexNew = ((Number) response.next()).intValue();

            // 辅助
            boolean newNightVision = nightVisionAvailable ? response.next() : nightVision;
            boolean newShowCoordinates = response.next();
            boolean newShowDaysPlayed = response.next();
            boolean newReduceParticles = response.next();
            boolean newAdvancedTooltips = response.next();
            boolean newCustomSkulls = response.next();
            boolean newPromptOnLinks = response.next();
            boolean newForceSprint = response.next();

            // 语言可能已改变 → 用新语言发消息
            String msgLang = Lang.resolve(session, storage);
            storage.setLanguage(xuid, newLang);
            msgLang = Lang.resolve(session, storage);

            if (nightVisionAvailable) {
                storage.setNightVision(xuid, newNightVision);
            }
            storage.setShowCoordinates(xuid, newShowCoordinates);
            storage.setShowDaysPlayed(xuid, newShowDaysPlayed);
            storage.setSetting(xuid, "reduce-mining-particles", newReduceParticles);
            storage.setAdvancedTooltips(xuid, newAdvancedTooltips);
            storage.setCustomSkulls(xuid, newCustomSkulls);
            storage.setPromptOnLinks(xuid, newPromptOnLinks);
            storage.setForceSprint(xuid, newForceSprint);

            storage.setHitEntitySound(xuid, newHitSound);
            storage.setTouchSwing(xuid, newTouchSwing);
            storage.setMuteNodamageSound(xuid, newMuteSound);
            storage.setOptionalPackEnabled(xuid, newOptionalPack);
            if (pvpCompensationAvailable) {
                storage.setPvpCompensation(xuid, newPvpCompensation);
            }

            try {
                session.getPreferencesCache().setPrefersShowCoordinates(newShowCoordinates);
                session.getPreferencesCache().updateShowCoordinates();
                session.setAdvancedTooltips(newAdvancedTooltips);
                session.getPreferencesCache().setPrefersCustomSkulls(newCustomSkulls);
            } catch (Exception ignored) {}
            GeyserRefineExtension.setShowDaysPlayed(session, newShowDaysPlayed);
            NightVisionManager.refresh(session, storage);

            try {
                session.getPreferencesCache().setCooldownPreference(switch (cooldownIndexNew) {
                    case 1 -> CooldownUtils.CooldownType.HOTBAR;
                    case 2 -> CooldownUtils.CooldownType.DISABLED;
                    default -> CooldownUtils.CooldownType.CROSSHAIR;
                });
            } catch (Exception ignored) {}

            if (quickReconnect) {
                session.sendMessage("§e" + Lang.tr(msgLang, "msg.reconnecting"));
                session.transfer(session.joinAddress(), session.joinPort());
                return;
            }
            session.sendMessage("§a" + Lang.tr(msgLang, "msg.saved"));
        })
        .closedOrInvalidResultHandler(() -> {})
        .build();
    }
}
