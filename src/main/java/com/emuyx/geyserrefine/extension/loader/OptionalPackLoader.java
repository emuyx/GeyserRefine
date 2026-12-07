package com.emuyx.geyserrefine.extension.loader;

import org.geysermc.geyser.api.extension.ExtensionLogger;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 加载 {@code extensions/geyserrefine/opt_packs/} 下的可选资源包。
 *
 * <p>目录分流：</p>
 * <ul>
 *     <li>{@code both}：发送给所有客户端；</li>
 *     <li>{@code international}：只发给国际版基岩客户端；</li>
 *     <li>{@code netease}：只发给网易客户端。</li>
 * </ul>
 *
 * <p>同名 UUID 同时出现在 {@code both} 和某一类型目录时，类型目录中的包优先。
 * 支持 {@code .zip} 与 {@code .mcpack}。</p>
 */
public class OptionalPackLoader {

    private static final String BOTH = "both";
    private static final String INTERNATIONAL = "international";
    private static final String NETEASE = "netease";

    private final Path root;
    private final ExtensionLogger logger;

    private volatile List<ResourcePack> both = List.of();
    private volatile List<ResourcePack> international = List.of();
    private volatile List<ResourcePack> netease = List.of();

    public OptionalPackLoader(Path optPacksRoot, ExtensionLogger logger) {
        this.root = optPacksRoot;
        this.logger = logger;
        createDirectories();
        reload();
    }

    /**
     * 重新读取三个目录。启动与 {@code /geyser reload} 时调用。
     */
    public synchronized void reload() {
        both = load(root.resolve(BOTH));
        international = load(root.resolve(INTERNATIONAL));
        netease = load(root.resolve(NETEASE));
        if (logger != null) {
            logger.info("[PACKS] optional packs: both=" + both.size()
                    + ", international=" + international.size()
                    + ", netease=" + netease.size());
        }
    }

    /**
     * @param netease 是否为网易客户端
     * @return {@code both} + 对应客户端类型目录的包，按 UUID 去重
     */
    public List<ResourcePack> getPacks(boolean netease) {
        Map<String, ResourcePack> merged = new LinkedHashMap<>();
        addAll(merged, both);
        addAll(merged, netease ? this.netease : international);
        return List.copyOf(merged.values());
    }

    private static void addAll(Map<String, ResourcePack> target, List<ResourcePack> packs) {
        for (ResourcePack pack : packs) {
            target.put(pack.manifest().header().uuid().toString(), pack);
        }
    }

    private void createDirectories() {
        for (String sub : new String[]{BOTH, INTERNATIONAL, NETEASE}) {
            try {
                Files.createDirectories(root.resolve(sub));
            } catch (IOException e) {
                warn("Could not create opt_packs/" + sub + ": " + e.getMessage());
            }
        }
    }

    private List<ResourcePack> load(Path directory) {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }

        List<ResourcePack> packs = new ArrayList<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if (!name.endsWith(".zip") && !name.endsWith(".mcpack")) {
                    continue;
                }
                try {
                    packs.add(ResourcePack.create(PackCodec.path(file)));
                } catch (Throwable e) {
                    warn("[PACKS] could not load optional pack "
                            + file.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            warn("[PACKS] could not read " + directory + ": " + e.getMessage());
        }
        return List.copyOf(packs);
    }

    private void warn(String message) {
        if (logger != null) {
            logger.warning(message);
        }
    }
}
