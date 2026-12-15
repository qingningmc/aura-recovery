package com.qingning.aura_recovery.animation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 数据驱动的 11 节多关节关键帧动画剪辑：
 * <ul>
 *   <li>JSON 中所有骨骼旋转以<b>角度制（degrees）</b>存储，便于人工阅读与演武调整器直观微调，加载时自动换算为弧度；</li>
 *   <li>支持循环播放（{@code loop}）、上半身局部遮罩（{@code upperBodyOnly}）与淡入淡出过渡时长。</li>
 * </ul>
 */
public final class AnimationClip {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
    private static final float RAD_TO_DEG = (float) (180.0 / Math.PI);

    public static final class Keyframe {
        public int durationTicks;
        public EasingType easing;
        public final Map<BoneId, SkeletonPose.BoneTransform> bones = new EnumMap<>(BoneId.class);
        public final java.util.Set<AnimationEventType> events = new java.util.LinkedHashSet<>();

        public Keyframe(int durationTicks, EasingType easing) {
            this.durationTicks = Math.max(1, durationTicks);
            this.easing = easing == null ? EasingType.EASE_IN_OUT : easing;
        }

        public SkeletonPose.BoneTransform getOrCreate(BoneId bone) {
            return this.bones.computeIfAbsent(bone, k -> new SkeletonPose.BoneTransform());
        }

        public Keyframe copy() {
            Keyframe k = new Keyframe(this.durationTicks, this.easing);
            for (Map.Entry<BoneId, SkeletonPose.BoneTransform> e : this.bones.entrySet()) {
                SkeletonPose.BoneTransform bt = new SkeletonPose.BoneTransform();
                bt.copyFrom(e.getValue());
                k.bones.put(e.getKey(), bt);
            }
            k.events.addAll(this.events);
            return k;
        }
    }

    public String id;
    public boolean loop;
    public boolean upperBodyOnly;
    public float blendInTicks;
    public float blendOutTicks;
    public final List<Keyframe> keyframes = new ArrayList<>();

    public AnimationClip(String id, boolean loop, boolean upperBodyOnly, float blendInTicks, float blendOutTicks) {
        this.id = id;
        this.loop = loop;
        this.upperBodyOnly = upperBodyOnly;
        this.blendInTicks = Math.max(0.0F, blendInTicks);
        this.blendOutTicks = Math.max(0.0F, blendOutTicks);
    }

    /** 动作总时长（ticks）。 */
    public float totalTicks() {
        float sum = 0.0F;
        for (Keyframe kf : this.keyframes) {
            sum += Math.max(1, kf.durationTicks);
        }
        return Math.max(1.0F, sum);
    }

    /** 返回指定播放刻数当前所处的关键帧索引（供帧事件触发与时间轴高亮使用）。 */
    public int frameIndexAt(float tick) {
        if (this.keyframes.isEmpty()) {
            return -1;
        }
        float total = totalTicks();
        float localTick = this.loop
                ? ((tick % total) + total) % total
                : Math.max(0.0F, Math.min(total, tick));
        float cursor = 0.0F;
        for (int i = 0; i < this.keyframes.size(); i++) {
            float dur = Math.max(1, this.keyframes.get(i).durationTicks);
            if (localTick < cursor + dur || i == this.keyframes.size() - 1) {
                return i;
            }
            cursor += dur;
        }
        return 0;
    }

    /**
     * 按当前播放刻数 {@code tick} 采样插值后的完整姿态到 {@code out}。
     */
    public void sample(float tick, SkeletonPose out) {
        out.reset();
        if (this.keyframes.isEmpty()) {
            return;
        }
        if (this.keyframes.size() == 1) {
            applyKeyframe(this.keyframes.get(0), out);
            return;
        }

        float total = totalTicks();
        float localTick = this.loop
                ? ((tick % total) + total) % total
                : Math.max(0.0F, Math.min(total, tick));

        float cursor = 0.0F;
        int n = this.keyframes.size();
        for (int i = 0; i < n; i++) {
            Keyframe a = this.keyframes.get(i);
            float dur = Math.max(1, a.durationTicks);
            if (localTick <= cursor + dur || i == n - 1) {
                Keyframe b = (i + 1 < n)
                        ? this.keyframes.get(i + 1)
                        : (this.loop ? this.keyframes.get(0) : a);
                float rawT = Math.max(0.0F, Math.min(1.0F, (localTick - cursor) / dur));
                float eased = a.easing.apply(rawT);
                lerpKeyframes(a, b, eased, out);
                return;
            }
            cursor += dur;
        }
    }

    private static void applyKeyframe(Keyframe kf, SkeletonPose out) {
        for (Map.Entry<BoneId, SkeletonPose.BoneTransform> e : kf.bones.entrySet()) {
            out.get(e.getKey()).copyFrom(e.getValue());
        }
    }

    private static void lerpKeyframes(Keyframe a, Keyframe b, float t, SkeletonPose out) {
        SkeletonPose.BoneTransform zero = new SkeletonPose.BoneTransform();
        for (BoneId bone : BoneId.values()) {
            SkeletonPose.BoneTransform ta = a.bones.getOrDefault(bone, zero);
            SkeletonPose.BoneTransform tb = b.bones.getOrDefault(bone, zero);
            out.get(bone).lerpFrom(ta, tb, t);
        }
    }

    // ---------------------------------------------------------------- JSON 序列化（角度制）
    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("id", this.id);
        root.addProperty("loop", this.loop);
        root.addProperty("upperBodyOnly", this.upperBodyOnly);
        root.addProperty("blendInTicks", round2(this.blendInTicks));
        root.addProperty("blendOutTicks", round2(this.blendOutTicks));

        JsonArray framesArr = new JsonArray();
        for (Keyframe kf : this.keyframes) {
            JsonObject fObj = new JsonObject();
            fObj.addProperty("durationTicks", kf.durationTicks);
            fObj.addProperty("easing", kf.easing.id());
            JsonObject bonesObj = new JsonObject();
            for (BoneId bone : BoneId.values()) {
                SkeletonPose.BoneTransform bt = kf.bones.get(bone);
                if (bt == null || isNearlyZero(bt)) {
                    continue;
                }
                JsonObject bObj = new JsonObject();
                JsonArray rot = new JsonArray();
                rot.add(round2(bt.pitch * RAD_TO_DEG));
                rot.add(round2(bt.yaw * RAD_TO_DEG));
                rot.add(round2(bt.roll * RAD_TO_DEG));
                bObj.add("rot", rot);
                if (Math.abs(bt.offsetX) > 0.001F || Math.abs(bt.offsetY) > 0.001F || Math.abs(bt.offsetZ) > 0.001F) {
                    JsonArray pos = new JsonArray();
                    pos.add(round2(bt.offsetX));
                    pos.add(round2(bt.offsetY));
                    pos.add(round2(bt.offsetZ));
                    bObj.add("pos", pos);
                }
                bonesObj.add(bone.id(), bObj);
            }
            fObj.add("bones", bonesObj);
            if (!kf.events.isEmpty()) {
                JsonArray evArr = new JsonArray();
                for (AnimationEventType ev : kf.events) {
                    evArr.add(ev.id());
                }
                fObj.add("events", evArr);
            }
            framesArr.add(fObj);
        }
        root.add("keyframes", framesArr);
        return GSON.toJson(root);
    }

    public static AnimationClip fromJson(String json, String fallbackId) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        String id = root.has("id") ? root.get("id").getAsString() : fallbackId;
        boolean loop = root.has("loop") && root.get("loop").getAsBoolean();
        boolean upperOnly = root.has("upperBodyOnly") && root.get("upperBodyOnly").getAsBoolean();
        float blendIn = root.has("blendInTicks") ? root.get("blendInTicks").getAsFloat() : 2.5F;
        float blendOut = root.has("blendOutTicks") ? root.get("blendOutTicks").getAsFloat() : 3.0F;

        AnimationClip clip = new AnimationClip(id, loop, upperOnly, blendIn, blendOut);
        if (root.has("keyframes") && root.get("keyframes").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("keyframes")) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject fObj = el.getAsJsonObject();
                int dur = fObj.has("durationTicks") ? fObj.get("durationTicks").getAsInt() : 6;
                EasingType easing = EasingType.byId(fObj.has("easing") ? fObj.get("easing").getAsString() : "ease_in_out");
                Keyframe kf = new Keyframe(dur, easing);
                if (fObj.has("bones") && fObj.get("bones").isJsonObject()) {
                    JsonObject bonesObj = fObj.getAsJsonObject("bones");
                    for (Map.Entry<String, JsonElement> entry : bonesObj.entrySet()) {
                        BoneId bone = BoneId.byId(entry.getKey());
                        if (bone == null || !entry.getValue().isJsonObject()) {
                            continue;
                        }
                        JsonObject bObj = entry.getValue().getAsJsonObject();
                        SkeletonPose.BoneTransform bt = kf.getOrCreate(bone);
                        if (bObj.has("rot") && bObj.get("rot").isJsonArray()) {
                            JsonArray rot = bObj.getAsJsonArray("rot");
                            if (rot.size() >= 3) {
                                bt.pitch = rot.get(0).getAsFloat() * DEG_TO_RAD;
                                bt.yaw = rot.get(1).getAsFloat() * DEG_TO_RAD;
                                bt.roll = rot.get(2).getAsFloat() * DEG_TO_RAD;
                            }
                        }
                        if (bObj.has("pos") && bObj.get("pos").isJsonArray()) {
                            JsonArray pos = bObj.getAsJsonArray("pos");
                            if (pos.size() >= 3) {
                                bt.offsetX = pos.get(0).getAsFloat();
                                bt.offsetY = pos.get(1).getAsFloat();
                                bt.offsetZ = pos.get(2).getAsFloat();
                            }
                        }
                    }
                }
                if (fObj.has("events") && fObj.get("events").isJsonArray()) {
                    for (JsonElement evEl : fObj.getAsJsonArray("events")) {
                        AnimationEventType ev = AnimationEventType.byId(evEl.getAsString());
                        if (ev != null) {
                            kf.events.add(ev);
                        }
                    }
                }
                clip.keyframes.add(kf);
            }
        }
        return clip;
    }

    private static boolean isNearlyZero(SkeletonPose.BoneTransform bt) {
        return Math.abs(bt.pitch) < 0.001F && Math.abs(bt.yaw) < 0.001F && Math.abs(bt.roll) < 0.001F
                && Math.abs(bt.offsetX) < 0.001F && Math.abs(bt.offsetY) < 0.001F && Math.abs(bt.offsetZ) < 0.001F;
    }

    private static float round2(float v) {
        return Math.round(v * 100.0F) / 100.0F;
    }
}
