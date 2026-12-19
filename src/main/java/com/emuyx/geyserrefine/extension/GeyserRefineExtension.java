package com.emuyx.geyserrefine.extension;

import com.emuyx.geyserrefine.extension.combat.AttackStrength;
import com.emuyx.geyserrefine.extension.combat.CombatIndicatorManager;
import com.emuyx.geyserrefine.extension.combat.CombatPackSupport;
import com.emuyx.geyserrefine.extension.handler.CustomBlockBreakHandler;
import com.emuyx.geyserrefine.extension.loader.OptionalPackLoader;
import com.emuyx.geyserrefine.extension.spear.SpearSounds;
import com.emuyx.geyserrefine.extension.storage.ToastSettingsStorage;
import com.emuyx.geyserrefine.extension.translator.GeyserRefineBedrockPlayerAuthInputTranslator;
import com.emuyx.geyserrefine.extension.translator.GeyserRefineInteractTranslator;
import com.emuyx.geyserrefine.extension.translator.GeyserRefineInventoryTransactionTranslator;
import com.emuyx.geyserrefine.extension.translator.GeyserRefineServerSettingsTranslator;
import com.emuyx.geyserrefine.extension.translator.GeyserRefineSetHealthTranslator;
import com.emuyx.geyserrefine.extension.translator.GeyserRefineSetTimeTranslator;
import com.emuyx.geyserrefine.netease.NeteaseModule;
import org.cloudburstmc.protocol.bedrock.data.GameRuleData;
import org.cloudburstmc.protocol.bedrock.packet.GameRulesChangedPacket;
import org.cloudburstmc.protocol.bedrock.packet.InteractPacket;
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket;
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket;
import org.cloudburstmc.protocol.bedrock.packet.ServerSettingsRequestPacket;
import org.cloudburstmc.protocol.bedrock.packet.ToastRequestPacket;
import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.GeyserImpl;
import org.geysermc.geyser.api.command.Command;
import org.geysermc.geyser.api.command.CommandSource;
import org.geysermc.geyser.api.connection.GeyserConnection;
import org.geysermc.geyser.api.event.bedrock.SessionDisconnectEvent;
import org.geysermc.geyser.api.event.bedrock.SessionJoinEvent;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.bedrock.SessionLoginEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCommandsEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserPostInitializeEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserPostReloadEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserShutdownEvent;
import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.api.extension.ExtensionLogger;
import org.geysermc.geyser.api.pack.ResourcePack;
import org.geysermc.geyser.api.pack.option.PriorityOption;
import org.geysermc.geyser.registry.Registries;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.PacketTranslator;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundSetHealthPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundSetTimePacket;

import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * GeyserRefine 的唯一扩展入口。
 *
 * <p>负责初始化 GeyserRefine 自身的界面/辅助功能，并把网易协议支持作为内部模块
 * {@link NeteaseModule} 启动。两个模块共享同一个类加载器和同一套事件分发，避免
 * 旧版双扩展之间的注册表覆盖与事件顺序不确定问题。</p>
 */
public class GeyserRefineExtension implements Extension {
    private static ToastSettingsStorage toastStorage;
    private static ToastSettingsForm toastSettingsForm;
    private static InterfaceSettingsForm interfaceSettingsForm;
    private static SettingsForm settingsForm;
    private static OptionalPackLoader optionalPackLoader;
    private static final ConcurrentHashMap<UUID, Boolean> toastSent = new ConcurrentHashMap<>();
    private static ExtensionLogger staticLogger;

    // ---------- 静态日志访问器 ----------
    public static ExtensionLogger getLogger() {
        return staticLogger;
    }

    @Subscribe
    public void onEnable(GeyserPostInitializeEvent event) {
        staticLogger = this.logger();

        try {
            Files.createDirectories(dataFolder());
        } catch (IOException e) {
            logger().warning("Failed to create the extension data folder: " + e.getMessage());
        }

        GeyserRefineConfig.load(this);
        ToastConfig.load(this);

        // 网易模块先初始化：注册 819/860/898 的方块/物品/标签注册表并接管 RakNet 监听器。
        // 之后注册的 Bedrock 翻译器会同时作用于国际版和网易版会话。
        NeteaseModule.start(this, "startup");

        registerTranslators();

        toastStorage = new ToastSettingsStorage(this);
        toastSettingsForm = new ToastSettingsForm(toastStorage);
        interfaceSettingsForm = new InterfaceSettingsForm(toastStorage);
        settingsForm = new SettingsForm(toastStorage);
        GeyserRefineBedrockPlayerAuthInputTranslator.setStorage(toastStorage);

        optionalPackLoader = new OptionalPackLoader(this.dataFolder().resolve("opt_packs"), logger());

        // Geyser 会自动把扩展实例注册为 EventRegistrar；不要再次手动注册，
        // 否则启动之后的事件（SessionJoin、Reload 等）会被触发两次。
        logger().info("GeyserRefine enabled.");
    }

    @Subscribe
    public void onReload(GeyserPostReloadEvent event) {
        // Geyser 自身的 reload 事件：刷新扩展配置与网易模块。
        reloadConfiguration("geyser-reload");
    }

    @Subscribe
    public void onDefineCommands(GeyserDefineCommandsEvent event) {
        // 根指令是扩展 id，因此注册后为 /geyserrefine reload。
        event.register(Command.builder(this)
                .source(CommandSource.class)
                .name("reload")
                .description("Reload GeyserRefine configuration")
                .permission("geyserrefine.command.reload")
                .executor((source, command, args) -> {
                    reloadConfiguration("command");
                    source.sendMessage("GeyserRefine configuration reloaded.");
                })
                .build());
    }

    /**
     * 热重载扩展配置：config.yml、toast.yml、可选资源包、netease.yml。
     * 翻译器不需要重新注册；网易模块会自行重建监听器与注册表。
     */
    private void reloadConfiguration(String reason) {
        GeyserRefineConfig.load(this);
        ToastConfig.load(this);
        if (optionalPackLoader != null) {
            optionalPackLoader.reload();
        }
        NeteaseModule.start(this, reason);

        // 立即刷新在线玩家的夜视状态，使 night-vision-enabled 的改动生效。
        if (toastStorage != null) {
            for (GeyserSession session : GeyserImpl.getInstance().getSessionManager().getAllSessions()) {
                if (!session.isClosed()) {
                    NightVisionManager.refresh(session, toastStorage);
                }
            }
        }
        logger().info("GeyserRefine configuration reloaded (" + reason + ").");
    }

    private void registerTranslators() {
        // PlayerAuthInput：包装最新 vanilla 翻译器，而不是复制整段输入逻辑。
        PacketTranslator<?> inputTranslator = Registries.BEDROCK_PACKET_TRANSLATORS.get(PlayerAuthInputPacket.class);
        if (inputTranslator instanceof GeyserRefineBedrockPlayerAuthInputTranslator) {
            // 防止未来 reload 时重复包装。
            staticLogger.debug("PlayerAuthInput translator is already wrapped.");
        } else if (inputTranslator != null) {
            @SuppressWarnings("unchecked")
            PacketTranslator<PlayerAuthInputPacket> vanillaInput =
                    (PacketTranslator<PlayerAuthInputPacket>) inputTranslator;
            Registries.BEDROCK_PACKET_TRANSLATORS.register(
                    PlayerAuthInputPacket.class,
                    new GeyserRefineBedrockPlayerAuthInputTranslator(vanillaInput)
            );
        } else {
            staticLogger.warning("Could not find the vanilla PlayerAuthInput translator.");
        }

        // 替换 Geyser 默认"服务器设置"为综合设置表单（仅 CustomForm 可在此入口显示）。
        Registries.BEDROCK_PACKET_TRANSLATORS.register(
                ServerSettingsRequestPacket.class,
                new GeyserRefineServerSettingsTranslator()
        );

        // 矛命中音效：包装 Geyser 的 Interact 翻译器。
        Registries.BEDROCK_PACKET_TRANSLATORS.register(
                InteractPacket.class,
                new GeyserRefineInteractTranslator()
        );

        // 矛戳刺（ITEM_USE/STAB）：包装 InventoryTransaction 翻译器做冷却拦截与音效。
        Registries.BEDROCK_PACKET_TRANSLATORS.register(
                InventoryTransactionPacket.class,
                new GeyserRefineInventoryTransactionTranslator()
        );

        // 修复游玩天数每 8 天重置：包裹 vanilla 的 SetTime 翻译器。
        PacketTranslator<?> timeOriginal = Registries.JAVA_PACKET_TRANSLATORS.get(ClientboundSetTimePacket.class);
        if (timeOriginal instanceof GeyserRefineSetTimeTranslator) {
            staticLogger.debug("SetTime translator is already wrapped.");
        } else if (timeOriginal != null) {
            @SuppressWarnings("unchecked")
            PacketTranslator<ClientboundSetTimePacket> timeCast =
                    (PacketTranslator<ClientboundSetTimePacket>) timeOriginal;
            Registries.JAVA_PACKET_TRANSLATORS.register(
                    ClientboundSetTimePacket.class,
                    new GeyserRefineSetTimeTranslator(timeCast)
            );
        } else {
            logger().warning("Could not find the vanilla SetTime translator.");
        }

        // Restore sprint after damage for force sprint / PvP compensation.
        PacketTranslator<?> healthOriginal =
                Registries.JAVA_PACKET_TRANSLATORS.get(ClientboundSetHealthPacket.class);
        if (healthOriginal instanceof GeyserRefineSetHealthTranslator) {
            staticLogger.debug("SetHealth translator is already wrapped.");
        } else if (healthOriginal != null) {
            @SuppressWarnings("unchecked")
            PacketTranslator<ClientboundSetHealthPacket> healthCast =
                    (PacketTranslator<ClientboundSetHealthPacket>) healthOriginal;
            Registries.JAVA_PACKET_TRANSLATORS.register(
                    ClientboundSetHealthPacket.class,
                    new GeyserRefineSetHealthTranslator(healthCast)
            );
        } else {
            logger().warning("Could not find the vanilla SetHealth translator.");
        }
    }

    @Subscribe
    public void onSessionLogin(SessionLoginEvent event) {
        NeteaseModule.onSessionLogin(event);
    }

    @Subscribe
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        NeteaseModule.onSessionDisconnect(event);

        if (event.connection() instanceof GeyserSession session) {
            CombatIndicatorManager.stop(session);
            CombatPackSupport.clear(session);
            AttackStrength.clear(session);
            UUID javaUuid = session.javaUuid();
            if (javaUuid != null) {
                toastSent.remove(javaUuid);
            }
            NightVisionManager.cleanup(session);
            SpearSounds.cleanup(session);
        }
    }

    @Subscribe
    public void onShutdown(GeyserShutdownEvent event) {
        toastSent.clear();
    }

    @Subscribe
    public void onSessionJoin(SessionJoinEvent event) {
        // 网易模块先恢复 Floodgate 版本并请求 locator_bar gamerule。
        NeteaseModule.onSessionJoin(event);

        GeyserConnection connection = event.connection();
        if (!(connection instanceof GeyserSession session)) return;

        // Starts a lightweight tick loop; it only does work when the combat resource pack
        // is loaded for this session.
        CombatIndicatorManager.start(session);

        String xuid = session.xuid();
        UUID javaUuid = session.javaUuid();
        String playerName = session.javaUsername();
        if (xuid == null || javaUuid == null) {
            logger().warning("Skipping onSessionJoin — name=" + playerName
                    + ", xuid=" + xuid + ", javaUuid=" + javaUuid);
            return;
        }

        replaceBlockBreakHandler(session);

        // 应用持久化显示设置：游玩天数 / 显示坐标 / 夜视。
        applySessionDisplaySettings(session, xuid);

        // Toast 逻辑：toast.yml 与 config.yml 的总开关都开启时才发送。
        if (!ToastConfig.isEnabled() || !GeyserRefineConfig.isToastEnabled()) {
            return;
        }
        if (toastSent.putIfAbsent(javaUuid, true) != null) {
            return;
        }
        String toastTitle = ToastConfig.getTitle();
        String toastContent = ToastConfig.getContent();
        session.scheduleInEventLoop(() -> {
            if (!toastSent.containsKey(javaUuid)) return;
            ToastRequestPacket packet = new ToastRequestPacket();
            packet.setTitle(toastTitle);
            packet.setContent(toastContent);
            session.sendUpstreamPacket(packet);
            logger().info("Sent Toast to " + playerName);
        }, 2000, TimeUnit.MILLISECONDS);
    }

    @Subscribe
    public void onResourcePackLoad(SessionLoadResourcePacksEvent event) {
        // 先让网易模块注册按客户端类型分流的资源包，再追加可选的通用资源包。
        NeteaseModule.onSessionLoadResourcePacks(event);

        GeyserConnection connection = event.connection();
        if (!(connection instanceof GeyserSession session)) return;
        String xuid = session.xuid();
        if (xuid != null && toastStorage.getOptionalPackEnabled(xuid)) {
            boolean netease = NeteaseModule.isNetease(session);
            for (ResourcePack pack : optionalPackLoader.getPacks(netease)) {
                boolean alreadyRegistered = event.resourcePacks().stream()
                        .anyMatch(rp -> rp.manifest().header().uuid().equals(pack.manifest().header().uuid()));
                if (!alreadyRegistered) {
                    try {
                        event.register(pack, PriorityOption.NORMAL);
                    } catch (Exception e) {
                        logger().debug("Failed to register optional pack "
                                + pack.manifest().header().uuid() + ": " + e.getMessage());
                    }
                }
            }
            logger().debug("Registered optional packs for " + session.javaUsername()
                    + " (netease=" + netease + ")");
        }

        // Must run after all pack registration so routed/optional packs are included.
        CombatPackSupport.detectAndRemember(event, session);
    }

    /**
     * 应用加入时的持久化显示设置：显示游玩天数（默认开）、显示坐标（默认开）、夜视。
     */
    private void applySessionDisplaySettings(GeyserSession session, String xuid) {
        boolean showDays = toastStorage.getShowDaysPlayed(xuid);
        setShowDaysPlayed(session, showDays);

        boolean showCoords = toastStorage.getShowCoordinates(xuid);
        try {
            session.getPreferencesCache().setPrefersShowCoordinates(showCoords);
            session.getPreferencesCache().updateShowCoordinates();
        } catch (Exception e) {
            logger().debug("Failed to apply coordinates for "
                    + session.javaUsername() + ": " + e.getMessage());
        }

        scheduleNightVisionLoop(session);
    }

    /** 基岩 1.19.30+：showDaysPlayed 游戏规则让暂停菜单显示真实"游玩天数"。 */
    public static void setShowDaysPlayed(GeyserSession session, boolean show) {
        try {
            GameRulesChangedPacket packet = new GameRulesChangedPacket();
            packet.getGameRules().add(new GameRuleData<>("showDaysPlayed", show));
            session.sendUpstreamPacket(packet);
        } catch (Exception ignored) {
        }
    }

    /** 每 30 秒刷新一次夜视伪造，使持久夜视持续生效。 */
    private void scheduleNightVisionLoop(GeyserSession session) {
        session.scheduleInEventLoop(new Runnable() {
            @Override
            public void run() {
                if (session.isClosed()) return;
                NightVisionManager.refresh(session, toastStorage);
                session.scheduleInEventLoop(this, 30, TimeUnit.SECONDS);
            }
        }, 3, TimeUnit.SECONDS);
    }

    private void replaceBlockBreakHandler(GeyserSession session) {
        try {
            var field = GeyserSession.class.getDeclaredField("blockBreakHandler");
            field.setAccessible(true);
            Object current = field.get(session);
            if (current instanceof CustomBlockBreakHandler) {
                return;
            }
            CustomBlockBreakHandler customHandler = new CustomBlockBreakHandler(session, toastStorage);
            field.set(session, customHandler);
            logger().debug("Replaced BlockBreakHandler for " + session.javaUsername());
        } catch (Exception e) {
            logger().warning("Failed to replace BlockBreakHandler: " + e.getMessage());
        }
    }

    public static ToastSettingsForm getToastSettingsForm() {
        return toastSettingsForm;
    }

    public static InterfaceSettingsForm getInterfaceSettingsForm() {
        return interfaceSettingsForm;
    }

    public static SettingsForm getSettingsForm() {
        return settingsForm;
    }

    public static ToastSettingsStorage getToastStorage() {
        return toastStorage;
    }
}
