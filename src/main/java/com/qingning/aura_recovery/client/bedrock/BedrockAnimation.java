package com.qingning.aura_recovery.client.bedrock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 零前置、对齐 Blockbench / YSM 基岩版规范的 `.animation.json` 关键帧动画解析与采样器。
 *
 * <p>支持：
 * <ul>
 *   <li>单动画文件内多个具名动作（如 `idle`、`walk`、`swim`、`sleep`、`wave`、`flap`）；</li>
 *   <li>线性与平滑 Catmull-Rom / 缓动插值；</li>
 *   <li>静态数组 `[x, y, z]`、时间戳关键帧表、以及常用 Molang 周期表达式（`math.sin/cos(query.anim_time * ...)`）。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class BedrockAnimation {

    public record Vec3Expr(Expr x, Expr y, Expr z) {
        public void eval(float timeSec, float[] out) {
            out[0] = x.eval(timeSec);
            out[1] = y.eval(timeSec);
            out[2] = z.eval(timeSec);
        }
    }

    public record Keyframe(float timeSec, Vec3Expr value, boolean smooth) {
    }

    public record Channel(List<Keyframe> keyframes) {
        public void sample(float timeSec, float[] out) {
            if (keyframes.isEmpty()) {
                out[0] = out[1] = out[2] = 0.0F;
                return;
            }
            if (keyframes.size() == 1 || timeSec <= keyframes.get(0).timeSec) {
                keyframes.get(0).value.eval(timeSec, out);
                return;
            }
            Keyframe last = keyframes.get(keyframes.size() - 1);
            if (timeSec >= last.timeSec) {
                last.value.eval(timeSec, out);
                return;
            }
            for (int i = 0; i < keyframes.size() - 1; i++) {
                Keyframe a = keyframes.get(i);
                Keyframe b = keyframes.get(i + 1);
                if (timeSec >= a.timeSec && timeSec <= b.timeSec) {
                    float span = Math.max(1.0e-5F, b.timeSec - a.timeSec);
                    float t = MathHelper.clamp((timeSec - a.timeSec) / span, 0.0F, 1.0F);
                    if (a.smooth || b.smooth) {
                        t = t * t * (3.0F - 2.0F * t);
                    }
                    float[] va = new float[3];
                    float[] vb = new float[3];
                    a.value.eval(timeSec, va);
                    b.value.eval(timeSec, vb);
                    out[0] = MathHelper.lerp(t, va[0], vb[0]);
                    out[1] = MathHelper.lerp(t, va[1], vb[1]);
                    out[2] = MathHelper.lerp(t, va[2], vb[2]);
                    return;
                }
            }
            last.value.eval(timeSec, out);
        }
    }

    public record BoneTrack(Channel rotation, Channel position, Channel scale) {
    }

    public record Clip(String name, boolean loop, float lengthSec, Map<String, BoneTrack> tracks) {
        /** 将本动画在 timeSec 时刻的姿态叠加进 poses（支持按权重 weight 混合）。 */
        public void apply(float timeSec, float weight, Map<String, BedrockGeometry.BonePose> poses) {
            if (weight <= 0.001F) {
                return;
            }
            float t = timeSec;
            if (lengthSec > 0.0F) {
                t = loop ? (timeSec % lengthSec + lengthSec) % lengthSec : Math.min(timeSec, lengthSec);
            }
            float[] tmp = new float[3];
            for (Map.Entry<String, BoneTrack> e : tracks.entrySet()) {
                BedrockGeometry.BonePose pose = poses.computeIfAbsent(e.getKey(), k -> new BedrockGeometry.BonePose());
                BoneTrack track = e.getValue();
                if (track.rotation != null) {
                    track.rotation.sample(t, tmp);
                    pose.addRotation(tmp[0] * weight, tmp[1] * weight, tmp[2] * weight);
                }
                if (track.position != null) {
                    track.position.sample(t, tmp);
                    pose.addPosition(tmp[0] * weight, tmp[1] * weight, tmp[2] * weight);
                }
                if (track.scale != null) {
                    track.scale.sample(t, tmp);
                    pose.mulScale(
                            MathHelper.lerp(weight, 1.0F, tmp[0]),
                            MathHelper.lerp(weight, 1.0F, tmp[1]),
                            MathHelper.lerp(weight, 1.0F, tmp[2])
                    );
                }
            }
        }
    }

    private final Map<String, Clip> clips;

    private BedrockAnimation(Map<String, Clip> clips) {
        this.clips = clips;
    }

    public Clip getClip(String name) {
        Clip exact = this.clips.get(name);
        if (exact != null) {
            return exact;
        }
        // 兼容 Blockbench 常见命名前缀如 "animation.white_crane.idle"
        for (Map.Entry<String, Clip> e : this.clips.entrySet()) {
            if (e.getKey().endsWith("." + name) || e.getKey().endsWith("_" + name)) {
                return e.getValue();
            }
        }
        return null;
    }

    public static BedrockAnimation parse(JsonObject root) {
        Map<String, Clip> clips = new HashMap<>();
        if (!root.has("animations") || !root.get("animations").isJsonObject()) {
            return new BedrockAnimation(clips);
        }
        JsonObject anims = root.getAsJsonObject("animations");
        for (Map.Entry<String, JsonElement> e : anims.entrySet()) {
            if (!e.getValue().isJsonObject()) {
                continue;
            }
            JsonObject aObj = e.getValue().getAsJsonObject();
            boolean loop = false;
            if (aObj.has("loop")) {
                JsonElement l = aObj.get("loop");
                loop = l.isJsonPrimitive() && (l.getAsJsonPrimitive().isBoolean()
                        ? l.getAsBoolean()
                        : "true".equalsIgnoreCase(l.getAsString()));
            }
            float length = aObj.has("animation_length") ? aObj.get("animation_length").getAsFloat() : 0.0F;
            Map<String, BoneTrack> tracks = new HashMap<>();
            if (aObj.has("bones") && aObj.get("bones").isJsonObject()) {
                for (Map.Entry<String, JsonElement> be : aObj.getAsJsonObject("bones").entrySet()) {
                    if (!be.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject bObj = be.getValue().getAsJsonObject();
                    Channel rot = bObj.has("rotation") ? parseChannel(bObj.get("rotation"), 0.0F) : null;
                    Channel pos = bObj.has("position") ? parseChannel(bObj.get("position"), 0.0F) : null;
                    Channel scl = bObj.has("scale") ? parseChannel(bObj.get("scale"), 1.0F) : null;
                    tracks.put(be.getKey(), new BoneTrack(rot, pos, scl));
                }
            }
            clips.put(e.getKey(), new Clip(e.getKey(), loop, length, tracks));
        }
        return new BedrockAnimation(clips);
    }

    private static Channel parseChannel(JsonElement el, float defVal) {
        List<Keyframe> frames = new ArrayList<>();
        if (el.isJsonArray()) {
            frames.add(new Keyframe(0.0F, parseVec3(el.getAsJsonArray(), defVal), false));
        } else if (el.isJsonPrimitive()) {
            Expr v = parseExpr(el, defVal);
            frames.add(new Keyframe(0.0F, new Vec3Expr(v, v, v), false));
        } else if (el.isJsonObject()) {
            JsonObject map = el.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : map.entrySet()) {
                float ts;
                try {
                    ts = Float.parseFloat(entry.getKey());
                } catch (NumberFormatException ignored) {
                    continue;
                }
                JsonElement kfVal = entry.getValue();
                boolean smooth = false;
                Vec3Expr vec;
                if (kfVal.isJsonArray()) {
                    vec = parseVec3(kfVal.getAsJsonArray(), defVal);
                } else if (kfVal.isJsonObject()) {
                    JsonObject kfObj = kfVal.getAsJsonObject();
                    if (kfObj.has("lerp_mode") && "catmullrom".equalsIgnoreCase(kfObj.get("lerp_mode").getAsString())) {
                        smooth = true;
                    }
                    JsonElement vecEl = kfObj.has("post") ? kfObj.get("post")
                            : (kfObj.has("vector") ? kfObj.get("vector") : kfObj.get("pre"));
                    vec = (vecEl != null && vecEl.isJsonArray())
                            ? parseVec3(vecEl.getAsJsonArray(), defVal)
                            : new Vec3Expr(t -> defVal, t -> defVal, t -> defVal);
                } else {
                    Expr v = parseExpr(kfVal, defVal);
                    vec = new Vec3Expr(v, v, v);
                }
                frames.add(new Keyframe(ts, vec, smooth));
            }
            frames.sort(Comparator.comparingDouble(k -> k.timeSec));
        }
        return new Channel(frames);
    }

    private static Vec3Expr parseVec3(JsonArray arr, float defVal) {
        Expr x = arr.size() > 0 ? parseExpr(arr.get(0), defVal) : t -> defVal;
        Expr y = arr.size() > 1 ? parseExpr(arr.get(1), defVal) : t -> defVal;
        Expr z = arr.size() > 2 ? parseExpr(arr.get(2), defVal) : t -> defVal;
        return new Vec3Expr(x, y, z);
    }

    @FunctionalInterface
    public interface Expr {
        float eval(float animTimeSec);
    }

    /** 极轻量 Molang 常用表达式求值（常量、四则运算、math.sin/cos(角度)、query.anim_time）。 */
    private static Expr parseExpr(JsonElement el, float defVal) {
        if (el == null || el.isJsonNull()) {
            return t -> defVal;
        }
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
            float c = el.getAsFloat();
            return t -> c;
        }
        String raw = el.getAsString().trim();
        try {
            float c = Float.parseFloat(raw);
            return t -> c;
        } catch (NumberFormatException ignored) {
        }
        String normalized = raw.replace(" ", "").toLowerCase(java.util.Locale.ROOT);
        return animTime -> evalSimpleMolang(normalized, animTime, defVal);
    }

    private static float evalSimpleMolang(String expr, float animTime, float defVal) {
        try {
            return new MiniParser(expr, animTime).parseExpr();
        } catch (RuntimeException ignored) {
            return defVal;
        }
    }

    private static final class MiniParser {
        private final String s;
        private final float animTime;
        private int pos = 0;

        MiniParser(String s, float animTime) {
            this.s = s;
            this.animTime = animTime;
        }

        float parseExpr() {
            float v = parseTerm();
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '+') {
                    pos++;
                    v += parseTerm();
                } else if (c == '-') {
                    pos++;
                    v -= parseTerm();
                } else {
                    break;
                }
            }
            return v;
        }

        private float parseTerm() {
            float v = parseFactor();
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '*') {
                    pos++;
                    v *= parseFactor();
                } else if (c == '/') {
                    pos++;
                    float d = parseFactor();
                    v = Math.abs(d) < 1e-6F ? 0.0F : v / d;
                } else {
                    break;
                }
            }
            return v;
        }

        private float parseFactor() {
            if (pos < s.length() && s.charAt(pos) == '-') {
                pos++;
                return -parseFactor();
            }
            if (pos < s.length() && s.charAt(pos) == '+') {
                pos++;
                return parseFactor();
            }
            if (pos < s.length() && s.charAt(pos) == '(') {
                pos++;
                float v = parseExpr();
                if (pos < s.length() && s.charAt(pos) == ')') {
                    pos++;
                }
                return v;
            }
            if (s.startsWith("math.sin(", pos)) {
                pos += 9;
                float deg = parseExpr();
                if (pos < s.length() && s.charAt(pos) == ')') pos++;
                return MathHelper.sin(deg * ((float) Math.PI / 180.0F));
            }
            if (s.startsWith("math.cos(", pos)) {
                pos += 9;
                float deg = parseExpr();
                if (pos < s.length() && s.charAt(pos) == ')') pos++;
                return MathHelper.cos(deg * ((float) Math.PI / 180.0F));
            }
            if (s.startsWith("query.anim_time", pos)) {
                pos += 15;
                return animTime;
            }
            if (s.startsWith("q.anim_time", pos)) {
                pos += 11;
                return animTime;
            }
            int start = pos;
            while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
                pos++;
            }
            return start == pos ? 0.0F : Float.parseFloat(s.substring(start, pos));
        }
    }
}
