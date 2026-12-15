package com.qingning.aura_recovery.animation;

import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 客户端关键帧动画注册表（支持内置资源 + 本地用户目录热覆盖与一键导出）：
 * <ul>
 *   <li>优先读取模组内 {@code assets/aura_recovery/animations/*.json}；</li>
 *   <li>再加载 {@code <gameDir>/config/aura_recovery/animations/*.json}（同名覆盖，供演武动作调整器实时保存生效！）。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class AnimationRegistry {

    private static final Map<String, AnimationClip> CLIPS = new LinkedHashMap<>();
    private static boolean loadedOnce = false;

    private AnimationRegistry() {
    }

    /** 用户自定义/演武调整器导出的动画目录。 */
    public static Path userAnimationDir() {
        return FabricLoader.getInstance().getConfigDir()
                .resolve(Aura_Recovery.MOD_ID)
                .resolve("animations");
    }

    public static void ensureLoaded() {
        if (!loadedOnce) {
            reload();
        }
    }

    /** 重新加载全部内置与本地自定义动作 JSON（支持游戏内热重载）。 */
    public static void reload() {
        CLIPS.clear();
        loadedOnce = true;

        // 1. 加载模组内置资源 assets/aura_recovery/animations/*.json
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getResourceManager() != null) {
            Map<Identifier, Resource> resources = client.getResourceManager()
                    .findResources("animations", id -> id.getNamespace().equals(Aura_Recovery.MOD_ID) && id.getPath().endsWith(".json"));
            for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
                String path = entry.getKey().getPath();
                String id = stripExtension(path.substring("animations/".length()));
                try (InputStream in = entry.getValue().getInputStream()) {
                    String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    AnimationClip clip = AnimationClip.fromJson(json, id);
                    CLIPS.put(clip.id, clip);
                } catch (Exception e) {
                    Aura_Recovery.LOGGER.warn("Failed to load built-in animation {}: {}", entry.getKey(), e.getMessage());
                }
            }
        }

        // 2. 加载本地用户目录 config/aura_recovery/animations/*.json（覆盖同名内置动作）
        Path userDir = userAnimationDir();
        if (Files.isDirectory(userDir)) {
            try (Stream<Path> files = Files.list(userDir)) {
                files.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                    String fallbackId = stripExtension(p.getFileName().toString());
                    try {
                        String json = Files.readString(p, StandardCharsets.UTF_8);
                        AnimationClip clip = AnimationClip.fromJson(json, fallbackId);
                        CLIPS.put(clip.id, clip);
                    } catch (Exception e) {
                        Aura_Recovery.LOGGER.warn("Failed to load user animation {}: {}", p.getFileName(), e.getMessage());
                    }
                });
            } catch (Exception e) {
                Aura_Recovery.LOGGER.warn("Failed to scan user animation directory: {}", e.getMessage());
            }
        }

        Aura_Recovery.LOGGER.info("Loaded {} Xianxia keyframe animations.", CLIPS.size());
    }

    public static AnimationClip get(String id) {
        ensureLoaded();
        return id == null ? null : CLIPS.get(id);
    }

    public static Collection<String> allIds() {
        ensureLoaded();
        return Collections.unmodifiableSet(CLIPS.keySet());
    }

    /** 将动作保存为用户 JSON 文件并立即热更新到内存注册表。 */
    public static Path saveUserClip(AnimationClip clip) throws Exception {
        Path dir = userAnimationDir();
        Files.createDirectories(dir);
        String safeName = clip.id.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        if (safeName.isEmpty()) {
            safeName = "custom_anim";
        }
        clip.id = safeName;
        Path out = dir.resolve(safeName + ".json");
        Files.writeString(out, clip.toJson(), StandardCharsets.UTF_8);
        CLIPS.put(clip.id, clip);
        return out;
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
