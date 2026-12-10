package com.emuyx.geyserrefine.extension;

import org.geysermc.geyser.api.extension.Extension;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 通用配置（config.yml）。
 *
 * <p>首次加载时若文件不存在则写入默认配置；支持 {@code geyserrefine reload}
 * 热重载。旧版本遗留的 config.yml 缺少新选项时，会在文件末尾补齐对应注释与默认值。</p>
 */
public final class GeyserRefineConfig {

    private static final String DEBUG_BLOCK = """
            # GeyserRefine 总调试日志开关。开启后会输出扩展的详细诊断日志。
            # Global debug logging. Enables verbose diagnostic logs from GeyserRefine.
            debug: false
            """;

    private static final String NIGHT_VISION_BLOCK = """
            # 是否启用夜视功能。false 时隐藏设置项并停止伪造夜视。
            # Enable the night vision feature. When false, the option is hidden and
            # fake night vision is no longer applied.
            night-vision-enabled: true
            """;

    private static final String SPEAR_FIX_BLOCK = """
            # 是否启用矛音效与攻速修复（矛的戳刺冷却）。false 时两者都关闭。
            # Enable spear sounds and the attack-speed fix (spear thrust cooldown).
            # When false, both are disabled.
            spear-fix-enabled: true
            """;

    private static final String TOAST_BLOCK = """
            # 是否启用加入时的 Toast 提示。false 时完全禁用 Toast 功能。
            # Enable the join Toast. When false, the Toast feature is disabled entirely.
            toast-enabled: true
            """;

    private static final String PVP_COMPENSATION_BLOCK = """
            # PvP 延迟补偿：攻击距离略超原版时，临时调整 serverbound 位置以补偿延迟造成的空刀。
            # 这是类似 reach 的客户端补偿，可能被反作弊判定为异常移动；默认关闭。
            # PvP latency compensation: temporarily adjusts the serverbound position for
            # slightly out-of-range attacks to compensate for latency-induced misses.
            # Reach-like compensation; may trigger anti-cheat movement checks. Off by default.
            pvp-compensation: false
            """;

    private static final String PVP_REACH_BLOCK = """
            # PvP 补偿允许的最大额外距离（方块），建议 0.3-0.8。
            # Maximum extra reach used by PvP compensation (blocks); 0.3-0.8 recommended.
            pvp-reach-extra: 0.5
            """;

    private static final String DEFAULT_CONFIG = DEBUG_BLOCK + "\n" + NIGHT_VISION_BLOCK + "\n"
            + SPEAR_FIX_BLOCK + "\n" + TOAST_BLOCK + "\n"
            + PVP_COMPENSATION_BLOCK + "\n" + PVP_REACH_BLOCK;

    private static volatile boolean debug;
    private static volatile boolean nightVisionEnabled = true;
    private static volatile boolean spearFixEnabled = true;
    private static volatile boolean toastEnabled = true;
    private static volatile boolean pvpCompensationEnabled = false;
    private static volatile double pvpReachExtra = 0.5;

    private GeyserRefineConfig() {
    }

    public static void load(Extension extension) {
        Path file = extension.dataFolder().resolve("config.yml");
        try {
            Files.createDirectories(file.getParent());

            String contents;
            if (Files.notExists(file)) {
                contents = DEFAULT_CONFIG;
            } else {
                contents = Files.readString(file, StandardCharsets.UTF_8);
                StringBuilder additions = new StringBuilder();
                appendIfMissing(additions, contents, "debug", DEBUG_BLOCK);
                appendIfMissing(additions, contents, "night-vision-enabled", NIGHT_VISION_BLOCK);
                appendIfMissing(additions, contents, "spear-fix-enabled", SPEAR_FIX_BLOCK);
                appendIfMissing(additions, contents, "toast-enabled", TOAST_BLOCK);
                appendIfMissing(additions, contents, "pvp-compensation", PVP_COMPENSATION_BLOCK);
                appendIfMissing(additions, contents, "pvp-reach-extra", PVP_REACH_BLOCK);
                if (additions.length() > 0) {
                    contents = contents + "\n" + additions;
                }
            }
            Files.writeString(file, contents, StandardCharsets.UTF_8);

            // 先重置为默认值，避免删除某个键后仍保留旧值。
            debug = false;
            nightVisionEnabled = true;
            spearFixEnabled = true;
            toastEnabled = true;
            pvpCompensationEnabled = false;
            pvpReachExtra = 0.5;

            for (String line : contents.split("\\R")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int colon = trimmed.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, colon).trim();
                String value = trimmed.substring(colon + 1).trim();
                int comment = value.indexOf(" #");
                if (comment >= 0) {
                    value = value.substring(0, comment).trim();
                }
                switch (key) {
                    case "debug" -> debug = Boolean.parseBoolean(value);
                    case "night-vision-enabled" -> nightVisionEnabled = Boolean.parseBoolean(value);
                    case "spear-fix-enabled" -> spearFixEnabled = Boolean.parseBoolean(value);
                    case "toast-enabled" -> toastEnabled = Boolean.parseBoolean(value);
                    case "pvp-compensation" -> pvpCompensationEnabled = Boolean.parseBoolean(value);
                    case "pvp-reach-extra" -> {
                        try {
                            pvpReachExtra = Math.max(0.0, Math.min(2.0, Double.parseDouble(value)));
                        } catch (NumberFormatException ignored) {
                            // Keep default.
                        }
                    }
                    default -> {
                    }
                }
            }
        } catch (IOException e) {
            extension.logger().warning("Failed to load config.yml: " + e.getMessage());
        }
    }

    private static void appendIfMissing(StringBuilder additions, String contents,
                                        String key, String block) {
        if (!hasKey(contents, key)) {
            if (additions.length() > 0) {
                additions.append('\n');
            }
            additions.append(block);
        }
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

    public static boolean isDebug() {
        return debug;
    }

    public static boolean isNightVisionEnabled() {
        return nightVisionEnabled;
    }

    public static boolean isSpearFixEnabled() {
        return spearFixEnabled;
    }

    public static boolean isToastEnabled() {
        return toastEnabled;
    }

    public static boolean isPvpCompensationEnabled() {
        return pvpCompensationEnabled;
    }

    public static double getPvpReachExtra() {
        return pvpReachExtra;
    }
}
