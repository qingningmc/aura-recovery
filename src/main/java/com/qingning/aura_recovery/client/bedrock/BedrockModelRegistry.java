package com.qingning.aura_recovery.client.bedrock;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.util.Identifier;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bedrock `.geo.json` 与 `.animation.json` 客户端热重载注册表：
 * <ul>
 *   <li>模型路径约定：{@code assets/<ns>/models/entity/<path>.geo.json}；</li>
 *   <li>动画路径约定：{@code assets/<ns>/animations/<path>.animation.json}；</li>
 *   <li>按 F3+T 重载资源包时自动清空缓存并重新加载最新模型，随时热替换 Blockbench / YSM 精模！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class BedrockModelRegistry {

    private static final Map<Identifier, Optional<BedrockGeometry>> GEO_CACHE = new ConcurrentHashMap<>();
    private static final Map<Identifier, Optional<BedrockAnimation>> ANIM_CACHE = new ConcurrentHashMap<>();

    private BedrockModelRegistry() {
    }

    public static void register() {
        ResourceLoader.get(ResourceType.CLIENT_RESOURCES).registerReloader(
                Identifier.of(Aura_Recovery.MOD_ID, "bedrock_models"),
                (SynchronousResourceReloader) BedrockModelRegistry::reload
        );
    }

    public static void reload(ResourceManager manager) {
        GEO_CACHE.clear();
        ANIM_CACHE.clear();
    }

    /** 按完整资源 ID 获取 `.geo.json` 几何模型（自动懒加载并缓存）。 */
    public static BedrockGeometry getGeometry(Identifier modelResourceId) {
        return GEO_CACHE.computeIfAbsent(modelResourceId, BedrockModelRegistry::loadGeometry).orElse(null);
    }

    /** 按完整资源 ID 获取 `.animation.json` 动画集（允许不存在，返回 null）。 */
    public static BedrockAnimation getAnimation(Identifier animResourceId) {
        return ANIM_CACHE.computeIfAbsent(animResourceId, BedrockModelRegistry::loadAnimation).orElse(null);
    }

    private static Optional<BedrockGeometry> loadGeometry(Identifier id) {
        ResourceManager rm = MinecraftClient.getInstance().getResourceManager();
        Optional<Resource> res = rm.getResource(id);
        if (res.isEmpty()) {
            Aura_Recovery.LOGGER.warn("[BedrockGeo] Geometry resource not found: {}", id);
            return Optional.empty();
        }
        try (InputStreamReader reader = new InputStreamReader(res.get().getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
            return Optional.of(BedrockGeometry.parse(obj));
        } catch (Exception e) {
            Aura_Recovery.LOGGER.error("[BedrockGeo] Failed to parse geometry {}", id, e);
            return Optional.empty();
        }
    }

    private static Optional<BedrockAnimation> loadAnimation(Identifier id) {
        ResourceManager rm = MinecraftClient.getInstance().getResourceManager();
        Optional<Resource> res = rm.getResource(id);
        if (res.isEmpty()) {
            return Optional.empty();
        }
        try (InputStreamReader reader = new InputStreamReader(res.get().getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
            return Optional.of(BedrockAnimation.parse(obj));
        } catch (Exception e) {
            Aura_Recovery.LOGGER.error("[BedrockGeo] Failed to parse animation {}", id, e);
            return Optional.empty();
        }
    }
}
