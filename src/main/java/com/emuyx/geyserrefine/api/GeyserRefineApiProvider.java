/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.api;

import org.geysermc.geyser.api.connection.GeyserConnection;
import org.geysermc.geyser.session.GeyserSession;

import java.util.Collection;
import java.util.UUID;

/**
 * Internal holder for the singleton {@link GeyserRefineApi} instance.
 *
 * <p>Consumers should use {@link GeyserRefineApi#get()} and {@link GeyserRefineApi#isAvailable()}.
 * This class is public only so NeteaseModule can install the implementation; it is not
 * part of the stable consumer API.</p>
 *
 * @since API 1
 */
public final class GeyserRefineApiProvider {

    private static volatile GeyserRefineApi instance;

    private GeyserRefineApiProvider() {
    }

    public static boolean isAvailable() {
        return instance != null;
    }

    public static GeyserRefineApi get() {
        GeyserRefineApi api = instance;
        if (api == null) {
            throw new IllegalStateException("NeteaseModule is not installed");
        }
        return api;
    }

    /**
     * Installs the default implementation. Safe to call repeatedly (startup and reload).
     */
    public static synchronized void installDefault() {
        if (instance == null) {
            instance = new NeteaseApiImpl();
        }
    }

    private static final class NeteaseApiImpl implements GeyserRefineApi {

        @Override
        public boolean isNetease(GeyserSession session) {
            return NeteasePlayerRegistry.info(session) != null;
        }

        @Override
        public boolean isNetease(GeyserConnection connection) {
            return getPlayerInfo(connection) != null;
        }

        @Override
        public NeteasePlayerInfo getPlayerInfo(GeyserSession session) {
            return NeteasePlayerRegistry.info(session);
        }

        @Override
        public NeteasePlayerInfo getPlayerInfo(GeyserConnection connection) {
            if (connection instanceof GeyserSession session) {
                return NeteasePlayerRegistry.info(session);
            }
            return connection == null ? null : NeteasePlayerRegistry.info(connection.playerUuid());
        }

        @Override
        public NeteasePlayerInfo getPlayerInfo(UUID uuid) {
            return NeteasePlayerRegistry.info(uuid);
        }

        @Override
        public Collection<NeteasePlayerInfo> getOnlinePlayers() {
            return NeteasePlayerRegistry.online();
        }
    }
}
