/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.netease;

import com.emuyx.geyserrefine.api.GeyserRefineApiProvider;
import com.emuyx.geyserrefine.api.NeteasePlayerRegistry;
import com.emuyx.geyserrefine.extension.GeyserRefineConfig;
import com.emuyx.geyserrefine.netease.config.NeteaseConfig;
import com.emuyx.geyserrefine.netease.config.NeteaseConfigLoader;
import com.emuyx.geyserrefine.netease.network.ListenerRestarter;
import com.emuyx.geyserrefine.netease.protocol.NeteaseFallbacks;
import com.emuyx.geyserrefine.netease.protocol.NeteaseFloodgateVersion;
import com.emuyx.geyserrefine.netease.protocol.NeteaseGameRules;
import com.emuyx.geyserrefine.netease.protocol.NeteaseRegistries;
import com.emuyx.geyserrefine.netease.protocol.NeteaseResourcePacks;
import com.emuyx.geyserrefine.netease.protocol.SpoofedUpstream;
import org.geysermc.geyser.GeyserImpl;
import org.geysermc.geyser.api.event.bedrock.SessionDisconnectEvent;
import org.geysermc.geyser.api.event.bedrock.SessionJoinEvent;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.bedrock.SessionLoginEvent;
import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.api.extension.ExtensionLogger;
import org.geysermc.geyser.session.GeyserSession;

/**
 * NetEase protocol support for GeyserRefine.
 *
 * <p>The main {@code GeyserRefineExtension} owns the extension lifetime and calls the
 * {@code start}/{@code onSession*} methods here in a deterministic order.</p>
 */
public final class NeteaseModule {

    public static ExtensionLogger LOG;
    public static NeteaseConfig CONFIG;

    private static volatile boolean enabled;
    private static volatile boolean installed;

    private NeteaseModule() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /**
     * @return whether the NetEase-aware listener and registries are currently installed.
     */
    public static boolean isInstalled() {
        return installed;
    }

    public static boolean isNeteaseSession(GeyserSession session) {
        return session != null && session.getUpstream() instanceof SpoofedUpstream;
    }

    /**
     * 总调试开关：config.yml 的 debug 或 netease.yml 的 debug-mode 任一开启即输出诊断日志。
     */
    public static boolean debugEnabled() {
        return GeyserRefineConfig.isDebug() || (CONFIG != null && CONFIG.debugMode());
    }

    /**
     * 诊断日志：只在调试开启时输出，避免网易资源包/方块/物品等高频日志刷屏。
     */
    public static void debugInfo(String message) {
        if (debugEnabled() && LOG != null) {
            LOG.info(message);
        }
    }

    /**
     * @return whether this session is a NetEase session and NetEase support is enabled.
     */
    public static boolean isNetease(GeyserSession session) {
        return enabled && session != null && session.getUpstream() instanceof SpoofedUpstream;
    }

    public static void start(Extension extension, String reason) {
        LOG = extension.logger();
        CONFIG = NeteaseConfigLoader.load(extension);

        boolean wasEnabled = enabled;
        enabled = CONFIG.neteaseEnabled();
        boolean commandReload = "command".equals(reason);

        LOG.info("GeyserRefine NetEase module is starting (" + reason
                + ", enabled=" + enabled + ").");

        if (!enabled) {
            // 总开关关闭：不安装监听器、注册表、翻译器和资源包。
            // 如果之前在运行中关闭，主动断开现有网易会话；旧监听器仍存在，但
            // NeteaseServerInitializer 会依据 isEnabled() 拒绝新的网易连接。
            if (commandReload) {
                if (wasEnabled) {
                    disconnectNeteaseSessions();
                }
            } else {
                // 完整 reload/启动时 Geyser 会重建自己的监听器，不再具备网易支持。
                installed = false;
            }
            LOG.info("NetEase support is disabled by netease.yml (netease-enabled: false).");
            return;
        }

        debugInfo("[NETEASE] verbose logging is enabled.");
        GeyserRefineApiProvider.installDefault();

        if (commandReload && installed) {
            // 扩展指令热重载：配置项和分流资源包会立即更新，但不重建监听器、
            // 不 invalidate 注册表，在线网易会话无需断开。
            try {
                NeteaseResourcePacks.reload(extension.dataFolder());
            } catch (Throwable e) {
                LOG.warning("Could not load the routed resource packs: " + e.getMessage());
            }
            LOG.info("NetEase configuration hot-reloaded without restarting the listener.");
            return;
        }

        if (!"startup".equals(reason)) {
            NeteaseRegistries.invalidate();
        }

        try {
            NeteaseGameRules.install();
        } catch (Throwable e) {
            LOG.warning("Could not install the locator_bar gamerule bridge: " + e.getMessage());
        }

        try {
            NeteaseFloodgateVersion.installTranslator();
        } catch (Throwable e) {
            LOG.warning("Could not install the NetEase Floodgate version bridge: " + e.getMessage());
        }

        try {
            NeteaseResourcePacks.reload(extension.dataFolder());
        } catch (Throwable e) {
            LOG.warning("Could not load the routed resource packs: " + e.getMessage());
        }

        // Register the NetEase protocol versions before any session can log in. This mutates
        // Geyser's shared versioned registries, so do it synchronously rather than racing with
        // sessions that are iterating them.
        try {
            NeteaseRegistries.ensureInitialized();
        } catch (Throwable e) {
            LOG.error("Could not register the NetEase protocol registries. NetEase clients "
                + "cannot connect until this is fixed.", e);
        }

        // Preload fallback item names off the session thread. Doing this lazily during packet
        // translation can stall the login long enough for the client to time out.
        NeteaseFallbacks.preloadNames("en_us", "zh_cn");

        try {
            ListenerRestarter.restart(CONFIG);
            installed = true;
        } catch (Throwable e) {
            installed = false;
            LOG.error("Could not install the NetEase-aware Bedrock listener. "
                + "Regular Bedrock clients keep working, but NetEase clients cannot connect.", e);
        }
    }

    /** Disconnect online NetEase sessions before the module is disabled or fully rebound. */
    private static void disconnectNeteaseSessions() {
        for (GeyserSession session : GeyserImpl.getInstance().getSessionManager().getAllSessions()) {
            if (!session.isClosed() && isNeteaseSession(session)) {
                session.disconnect("GeyserRefine: NetEase support is being reloaded; please reconnect.");
            }
        }
    }

    public static void onSessionLogin(SessionLoginEvent event) {
        if (!enabled) {
            return;
        }
        if (event.connection() instanceof GeyserSession session) {
            // Fires just before the Java downstream session and the Floodgate handshake.
            NeteaseFloodgateVersion.applyForSession(session);
        }
    }

    public static void onSessionJoin(SessionJoinEvent event) {
        if (!enabled) {
            return;
        }
        if (event.connection() instanceof GeyserSession session) {
            // Fallback in case the Java login translator bridge could not be installed.
            NeteaseFloodgateVersion.restore(session);
            NeteaseGameRules.requestOnJoin(session);
        }
    }

    public static void onSessionLoadResourcePacks(SessionLoadResourcePacksEvent event) {
        if (!enabled) {
            return;
        }
        NeteaseResourcePacks.apply(event);
    }

    public static void onSessionDisconnect(SessionDisconnectEvent event) {
        // Clean up NetEase sessions even if the master switch was just disabled.
        if (event.connection() instanceof GeyserSession session && isNeteaseSession(session)) {
            NeteaseFloodgateVersion.restore(session);
            NeteasePlayerRegistry.unregister(session);
        }
    }
}
