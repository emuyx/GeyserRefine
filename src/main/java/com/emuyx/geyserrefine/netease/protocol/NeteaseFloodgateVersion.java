/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.netease.protocol;

import com.emuyx.geyserrefine.netease.NeteaseModule;
import com.emuyx.geyserrefine.api.NeteasePlayerInfo;
import com.emuyx.geyserrefine.api.NeteasePlayerRegistry;
import org.geysermc.geyser.session.auth.BedrockClientData;
import org.geysermc.geyser.api.network.AuthType;
import org.geysermc.geyser.registry.Registries;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.PacketTranslator;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundLoginPacket;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes Floodgate see the NetEase client version (3.9 / 3.10) while Geyser keeps the original
 * Bedrock version string.
 *
 * <p>Geyser builds the Floodgate {@code BedrockData} from
 * {@code session.getClientData().getGameVersion()} when the Java {@code ClientIntentionPacket}
 * is sent (inside {@code GeyserSessionAdapter}). The original Bedrock string is also used by
 * Geyser for skin geometry and version checks, so it must not be replaced permanently.</p>
 *
 * <p>We temporarily replace the value on {@code SessionLoginEvent}, which fires immediately
 * before the downstream Java session is created and the handshake is sent, and restore it at the
 * start of the {@code ClientboundLoginPacket} translator - i.e. after the handshake, before
 * Geyser processes the Java join and sends skins.</p>
 */
public final class NeteaseFloodgateVersion {

    private static final Map<GeyserSession, String> ORIGINAL_VERSIONS = new ConcurrentHashMap<>();
    private static final Field GAME_VERSION_FIELD = findGameVersionField();

    private NeteaseFloodgateVersion() {
    }

    private static Field findGameVersionField() {
        try {
            Field field = BedrockClientData.class.getDeclaredField("gameVersion");
            field.setAccessible(true);
            return field;
        } catch (Throwable e) {
            if (NeteaseModule.LOG != null) {
                NeteaseModule.LOG.warning(
                    "NetEase Floodgate version bridge disabled: BedrockClientData.gameVersion is inaccessible: "
                        + e.getMessage());
            }
            return null;
        }
    }

    private static boolean setGameVersion(BedrockClientData clientData, String version) {
        if (clientData == null || GAME_VERSION_FIELD == null) {
            return false;
        }
        try {
            GAME_VERSION_FIELD.set(clientData, version);
            return true;
        } catch (Throwable e) {
            if (NeteaseModule.LOG != null) {
                NeteaseModule.LOG.warning(
                    "Could not set the Floodgate client version: " + e.getMessage());
            }
            return false;
        }
    }

    /**
     * Wraps Geyser's {@code ClientboundLoginPacket} translator once so the original Bedrock
     * version can be restored as soon as the Java handshake has completed.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void installTranslator() {
        Class<ClientboundLoginPacket> packetClass = ClientboundLoginPacket.class;
        PacketTranslator<? extends Packet> current = Registries.JAVA_PACKET_TRANSLATORS.get(packetClass);
        if (current instanceof VersionRestoreTranslator) {
            return;
        }
        if (current == null) {
            if (NeteaseModule.LOG != null) {
                NeteaseModule.LOG.warning(
                    "Could not install the NetEase Floodgate version bridge: translator not registered");
            }
            return;
        }
        try {
            Registries.JAVA_PACKET_TRANSLATORS.register(packetClass,
                new VersionRestoreTranslator((PacketTranslator<ClientboundLoginPacket>) current));
        } catch (Throwable e) {
            if (NeteaseModule.LOG != null) {
                NeteaseModule.LOG.warning(
                    "Could not install the NetEase Floodgate version bridge: " + e.getMessage());
            }
        }
    }

    /**
     * Called from {@code SessionLoginEvent}, immediately before Geyser creates the downstream
     * session and sends the Floodgate handshake.
     */
    public static void applyForSession(GeyserSession session) {
        if (session == null || session.getClientData() == null) {
            return;
        }
        NeteasePlayerInfo info = NeteasePlayerRegistry.info(session);
        if (info == null) {
            return;
        }
        if (session.remoteServer() == null
            || session.remoteServer().authType() != AuthType.FLOODGATE) {
            return;
        }
        String neteaseVersion = reportedVersion(info.protocolVersion());
        if (neteaseVersion == null) {
            return;
        }
        String original = session.getClientData().getGameVersion();
        if (original == null || original.equals(neteaseVersion)) {
            return;
        }
        if (!setGameVersion(session.getClientData(), neteaseVersion)) {
            return;
        }
        ORIGINAL_VERSIONS.put(session, original);
        if (debug()) {
            NeteaseModule.debugInfo("[NETEASE-FLOODGATE] reporting client version "
                + neteaseVersion + " (was " + original + ") for protocol " + info.protocolVersion());
        }
    }

    /**
     * Restores the original Bedrock version string, if it was replaced for this session.
     */
    public static void restore(GeyserSession session) {
        if (session == null) {
            return;
        }
        String original = ORIGINAL_VERSIONS.remove(session);
        if (original != null && session.getClientData() != null) {
            setGameVersion(session.getClientData(), original);
        }
    }

    /**
     * 配置了 {@code floodgate-client-version} 时始终使用该值；
     * 填 {@code auto} 或留空时回退到按协议号的默认映射。
     */
    private static String reportedVersion(int protocolVersion) {
        String configured = NeteaseModule.CONFIG == null
            ? null : NeteaseModule.CONFIG.floodgateClientVersion();
        if (configured == null || configured.isBlank()
            || "auto".equalsIgnoreCase(configured.trim())) {
            return neteaseVersion(protocolVersion);
        }
        return configured.trim();
    }

    private static String neteaseVersion(int protocolVersion) {
        return switch (protocolVersion) {
            case 860 -> "3.9";
            case 898 -> "3.10";
            // 819 has no confirmed NetEase launcher version yet; leave the Bedrock string.
            default -> null;
        };
    }

    private static boolean debug() {
        return com.emuyx.geyserrefine.netease.NeteaseModule.debugEnabled();
    }

    private static final class VersionRestoreTranslator
        extends PacketTranslator<ClientboundLoginPacket> {

        private final PacketTranslator<ClientboundLoginPacket> delegate;

        private VersionRestoreTranslator(PacketTranslator<ClientboundLoginPacket> delegate) {
            this.delegate = delegate;
        }

        @Override
        public void translate(GeyserSession session, ClientboundLoginPacket packet) {
            // The Floodgate handshake has already been sent; restore before Geyser handles the
            // Java join and starts using the version for skins/version-gated behaviour.
            restore(session);
            delegate.translate(session, packet);
        }
    }
}
