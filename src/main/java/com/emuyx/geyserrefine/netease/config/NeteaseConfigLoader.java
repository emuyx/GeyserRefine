/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.netease.config;

import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.api.extension.ExtensionLogger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads the flat {@code netease.yml} used by this extension without pulling in a YAML library.
 * Only simple {@code key: value} entries and comments are supported, which is all this extension
 * needs. GeyserRefine currently has no separate general config file.
 */
public final class NeteaseConfigLoader {

    private static final String MASTER_SWITCH_BLOCK = """
            # 网易功能总开关。false 时完全禁用网易协议支持，只保留国际版功能。
            # Master switch for NetEase support. When false, NetEase protocol support is
            # disabled entirely and only international Bedrock clients are served.
            netease-enabled: true
            """;

    private static final String FLOODGATE_VERSION_BLOCK = """
            # 向 Floodgate 报告的网易客户端版本。默认 "3.10"。
            # 填 "auto" 时按协议自动选择（860 -> 3.9，898 -> 3.10；819 保留原 Bedrock 版本）。
            # NetEase client version reported to Floodgate. Default "3.10".
            # Set to "auto" to use the per-protocol defaults (860 -> 3.9, 898 -> 3.10;
            # 819 keeps the original Bedrock version string).
            floodgate-client-version: "3.10"
            """;

    private static final String TEXT_DISPLAY_HEIGHT_BLOCK = """
            # 网易文本展示实体转换为命名牌时的回退高度，仅在文本位置不可用时使用。
            # 正常情况下会使用文本展示实体自身的 Y 位置，自动适配站立/坐下/载具高度。
            # Fallback nametag height when the text position is unavailable. Normally the
            # text display's own Y offset is used, adapting to pose/vehicle height.
            text-display-name-height: 1.4
            """;

    private static final String DEFAULT_CONFIG = MASTER_SWITCH_BLOCK + "\n" + FLOODGATE_VERSION_BLOCK
            + "\n" + TEXT_DISPLAY_HEIGHT_BLOCK + """

            # 是否只允许网易客户端连接。
            # false（默认）：国际版、网易版、Java 玩家都可以进入。
            # Whether only NetEase clients may connect.
            # false (default): regular Bedrock, NetEase and Java players can all join.
            only-netease-clients: false

            # only-netease-clients 为 true 时，向国际版客户端显示的消息。
            # Message shown to international Bedrock clients when only-netease-clients is true.
            disconnect-message: "This server only accepts NetEase clients."

            # 输出网易登录/数据包调试日志。
            # Verbose logging for NetEase login and packet handling.
            debug-mode: false

            # 要求网易登录证书的 environment 为 "obt"。一般保持 false。
            # Require the NetEase login profile environment to be "obt".
            # Leave false unless your server only accepts production NetEase clients.
            require-obt-environment: false

            # 接受单段自签名网易证书链（网易房间/跨服中转）。仅在受信任中转后开启。
            # Accept a single-entry, self-signed NetEase certificate chain. Some NetEase room
            # (cross-server) relays terminate the login and forward only the last JWT. Only
            # enable this when players join through such a trusted relay.
            allow-single-chain: false

            # 允许发送单段链的来源 IP，逗号分隔，例如 "10.0.0.5"。
            # 为空时接受任意来源并输出警告；此时不要把基岩端口直接暴露公网。
            # Comma-separated source IPs allowed to send single-chain logins, e.g. "10.0.0.5".
            # When empty, every source is accepted (a warning is logged). Never expose the
            # Bedrock port directly to the public internet while this is empty.
            trusted-relay-addresses: ""

            # 单段链会话在已请求分片全部发送完后，等待多久再发送 ResourcePackStack（毫秒）。
            # How long to wait after all requested resource pack chunks are sent before sending
            # the resource pack stack for single-chain room sessions, in milliseconds.
            single-chain-pack-stack-delay-ms: 2000

            # 发送 DataInfo 后若在该时间内没有分片请求，视为所有包已缓存并直接发送 Stack（毫秒）。
            # If no chunk request arrives within this time after ResourcePackDataInfo was sent,
            # treat every advertised pack as already cached and send the stack. In milliseconds.
            single-chain-pack-fallback-ms: 3000

            # 等待已请求分片的最长时间；超时后即使仍有包未完成也发送 Stack（毫秒）。
            # Upper bound for waiting on requested chunks before sending the stack anyway.
            # In milliseconds. Prevents a stuck/slow client from blocking login forever.
            single-chain-pack-max-wait-ms: 10000

            # 对单段链客户端重复请求的同一分片重新发送。
            # Resend a chunk if the single-chain client requests the same index again.
            single-chain-resend-chunks: true

            # 网易客户端资源包分片之间的延迟（毫秒）。0 关闭。
            # Delay between resource pack chunks sent to NetEase clients, in milliseconds.
            # NetEase clients are slower at downloading packs. 0 disables the delay.
            resource-pack-chunk-delay-ms: 200

            # 预留：允许网易 PC 客户端。目前不支持，保持 false。
            # Reserved for future NetEase PC client support. NetEase PC uses a separate
            # protocol revision and is not supported; keep false.
            allow-pc-clients: false

            # 过滤网易客户端版本中不存在的物品定义和创造栏条目。
            # Remove item definitions and creative-menu entries that do not exist in the
            # connecting client's own item registry. Prevents the client from crashing on
            # items/components introduced after its version.
            filter-unknown-items: true

            # false：完整透传物品 NBT（书、染料、潜影盒、纹饰、耐久、附魔等）。
            # true：只保留 display + extra-item-nbt 中的键（保守模式）。
            # false: pass item stack NBT through unchanged. true: keep only display +
            # extra-item-nbt keys.
            strip-item-nbt: false

            # strip-item-nbt 为 true 时额外保留的组件/标签，逗号分隔，例如 "Damage,ench"。
            # Extra item stack NBT/components to keep when strip-item-nbt is true.
            # Comma separated, e.g. "Damage,ench".
            extra-item-nbt: ""

            # 将网易玩家名中的中文转换为拼音，并裁剪为 Java 用户名上限 16 字符。
            # Convert CJK characters in NetEase player names to pinyin and trim to 16
            # characters. Disabled by default; leave it off if the server/plugins support
            # Chinese names.
            translate-netease-names: false
            """;

    private NeteaseConfigLoader() {
    }

    public static NeteaseConfig load(Extension extension) {
        Path file = extension.dataFolder().resolve("netease.yml");
        NeteaseConfig config = new NeteaseConfig();
        ExtensionLogger logger = extension.logger();

        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, DEFAULT_CONFIG, StandardCharsets.UTF_8);
            }

            String contents = Files.readString(file, StandardCharsets.UTF_8);
            boolean changed = false;
            // 旧配置没有总开关：在顶部补上，保证升级后也能看到并控制该选项。
            if (!hasKey(contents, "netease-enabled")) {
                contents = MASTER_SWITCH_BLOCK + "\n" + contents;
                changed = true;
            }
            // 旧配置没有客户端版本项：在末尾补上，默认为 3.10。
            if (!hasKey(contents, "floodgate-client-version")) {
                contents = contents + "\n" + FLOODGATE_VERSION_BLOCK;
                changed = true;
            }
            // 旧配置没有文本展示命名牌高度项：补上默认值。
            if (!hasKey(contents, "text-display-name-height")) {
                contents = contents + "\n" + TEXT_DISPLAY_HEIGHT_BLOCK;
                changed = true;
            }
            if (changed) {
                Files.writeString(file, contents, StandardCharsets.UTF_8);
            }
            parse(contents, config);
        } catch (IOException e) {
            logger.warning("Could not read netease.yml, using defaults: " + e.getMessage());
        }

        return config;
    }

    private static boolean hasKey(String yaml, String wanted) {
        for (String rawLine : yaml.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int separator = line.indexOf(':');
            if (separator > 0 && line.substring(0, separator).trim().equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    private static void parse(String yaml, NeteaseConfig config) {
        for (String rawLine : yaml.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            int separator = line.indexOf(':');
            if (separator <= 0) {
                continue;
            }

            String key = line.substring(0, separator).trim();
            String value = line.substring(separator + 1).trim();
            if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
                value = value.substring(1, value.length() - 1);
            } else if (value.startsWith("'") && value.endsWith("'") && value.length() >= 2) {
                value = value.substring(1, value.length() - 1);
            }

            // Ignore inline comments for unquoted scalars.
            int comment = value.indexOf(" #");
            if (comment >= 0) {
                value = value.substring(0, comment).trim();
            }

            switch (key) {
                case "netease-enabled" -> config.setNeteaseEnabled(parseBoolean(value));
                case "floodgate-client-version" -> config.setFloodgateClientVersion(value);
                case "text-display-name-height" -> {
                    try {
                        config.setTextDisplayNameHeight(
                            Math.max(0.0, Math.min(3.0, Double.parseDouble(value))));
                    } catch (NumberFormatException ignored) {
                        // Keep default.
                    }
                }
                case "only-netease-clients" -> config.setOnlyNeteaseClients(parseBoolean(value));
                case "disconnect-message" -> {
                    if (!value.isBlank()) {
                        config.setDisconnectMessage(value);
                    }
                }
                case "debug-mode" -> config.setDebugMode(parseBoolean(value));
                case "require-obt-environment" -> config.setRequireObtEnvironment(parseBoolean(value));
                case "resource-pack-chunk-delay-ms" -> {
                    try {
                        config.setResourcePackChunkDelayMs(Math.max(0, Integer.parseInt(value)));
                    } catch (NumberFormatException ignored) {
                        // Keep default.
                    }
                }
                case "allow-pc-clients" -> config.setAllowPcClients(parseBoolean(value));
                case "allow-single-chain" -> config.setAllowSingleChain(parseBoolean(value));
                case "trusted-relay-addresses" -> {
                    java.util.Set<String> addresses = new java.util.HashSet<>();
                    for (String part : value.split(",")) {
                        if (!part.isBlank()) {
                            addresses.add(part.trim());
                        }
                    }
                    config.setTrustedRelayAddresses(addresses);
                }
                case "single-chain-pack-stack-delay-ms" -> {
                    try {
                        config.setSingleChainPackStackDelayMs(Math.max(0, Integer.parseInt(value)));
                    } catch (NumberFormatException ignored) {
                        // Keep default.
                    }
                }
                case "single-chain-pack-fallback-ms" -> {
                    try {
                        config.setSingleChainPackFallbackMs(Math.max(0, Integer.parseInt(value)));
                    } catch (NumberFormatException ignored) {
                        // Keep default.
                    }
                }
                case "single-chain-pack-max-wait-ms" -> {
                    try {
                        config.setSingleChainPackMaxWaitMs(Math.max(0, Integer.parseInt(value)));
                    } catch (NumberFormatException ignored) {
                        // Keep default.
                    }
                }
                case "single-chain-resend-chunks" -> config.setSingleChainResendChunks(parseBoolean(value));
                case "filter-unknown-items" -> config.setFilterUnknownItems(parseBoolean(value));
                case "strip-item-nbt" -> config.setStripItemNbt(parseBoolean(value));
                case "extra-item-nbt" -> {
                    java.util.Set<String> keys = new java.util.HashSet<>();
                    for (String part : value.split(",")) {
                        if (!part.isBlank()) {
                            keys.add(part.trim());
                        }
                    }
                    config.setExtraItemNbt(keys);
                }
                case "translate-netease-names" -> config.setTranslateNeteaseNames(parseBoolean(value));
                default -> {
                    // Unknown option: ignore so older configs keep working.
                }
            }
        }
    }

    private static boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(value);
    }
}
