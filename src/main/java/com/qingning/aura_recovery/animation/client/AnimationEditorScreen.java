package com.qingning.aura_recovery.animation.client;

import com.qingning.aura_recovery.animation.AnimationClip;
import com.qingning.aura_recovery.animation.AnimationEventDispatcher;
import com.qingning.aura_recovery.animation.AnimationEventType;
import com.qingning.aura_recovery.animation.AnimationRegistry;
import com.qingning.aura_recovery.animation.BoneId;
import com.qingning.aura_recovery.animation.EasingType;
import com.qingning.aura_recovery.animation.EntityAnimationController;
import com.qingning.aura_recovery.animation.SkeletonPose;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * 游戏内可视化 3D「演武动作调整器 Pro」（古卷宣纸风 · Blockbench 级操控体验）：
 * <ul>
 *   <li><b>背景模糊度为 0</b>：彻底禁用背景模糊与暗幕，3D 实景清晰锐利；</li>
 *   <li><b>3D 轨道相机</b>：左侧拖拽 360° 旋转/上下俯仰、<b>鼠标滚轮无级放大缩小</b>（1.35~7.5 格）；</li>
 *   <li><b>撤回 / 重做栈</b>（Ctrl+Z / Ctrl+Y）、复制粘贴帧（Ctrl+C / Ctrl+V）、保存（Ctrl+S）、空格播停、方向键步进、Tab 收起面板；</li>
 *   <li><b>时间轴帧事件轨</b>：为任意关键帧一键挂载挥剑声、剑鸣、重击声、剑弧粒子、灵气爆发、判定帧、弹反窗，播放时实时触发！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class AnimationEditorScreen extends Screen {

    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
    private static final float RAD_TO_DEG = (float) (180.0 / Math.PI);
    private static final int MAX_UNDO = 50;

    private record BtnHit(int x, int y, int w, int h, Text label, int accent, boolean active, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private record SliderBox(int x, int y, int w, int h, int channel, float min, float max, String label) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private record Snapshot(AnimationClip clip, int selectedFrame) {
    }

    private AnimationClip clip;
    private int selectedFrameIdx = 0;
    private BoneId selectedBone = BoneId.RIGHT_UPPER_ARM;
    private boolean playing = false;
    private boolean slowMotion = false;
    private boolean panelCollapsed = false;
    private float playTick = 0.0F;
    private int lastPlayedFrame = -1;
    private long lastTickMs = 0L;
    private long openedAtMs = 0L;

    // 3D 轨道相机参数（左键旋转、右键平移、滚轮缩放）
    private float orbitYaw = 180.0F;
    private float orbitPitch = 10.0F;
    private float orbitDistance = 3.2F;
    private float orbitPanX = 0.0F;
    private float orbitPanY = 0.0F;
    private boolean previousHudHidden = false;
    private boolean savedHudState = false;

    // 撤回 / 重做栈 & 剪贴板
    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();
    private AnimationClip.Keyframe clipboardFrame = null;

    private TextFieldWidget idField;
    private Text statusMessage = Text.literal("左键旋转 · 右键平移 · 滚轮缩放 · Ctrl+Z撤回");
    private int statusColor = XianxiaUiTheme.INK_JADE;
    private int presetCycle = 0;

    private final List<BtnHit> buttons = new ArrayList<>();
    private final List<SliderBox> sliders = new ArrayList<>();
    private final SkeletonPose previewBuf = new SkeletonPose();

    private int activeSliderChannel = -1;
    private boolean draggingRotate = false;
    private boolean draggingPan = false;
    private double lastDragX = 0.0;
    private double lastDragY = 0.0;

    public AnimationEditorScreen(String initialClipId) {
        super(Text.literal("演武动作调整器"));
        AnimationRegistry.ensureLoaded();
        AnimationClip loaded = (initialClipId != null && !initialClipId.isEmpty())
                ? AnimationRegistry.get(initialClipId) : null;
        if (loaded != null) {
            this.clip = cloneClip(loaded);
        } else {
            this.clip = createDefaultClip("custom_sword_art");
        }
    }

    public static void open(String initialClipId) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new AnimationEditorScreen(initialClipId)));
    }

    private static AnimationClip createDefaultClip(String id) {
        AnimationClip c = new AnimationClip(id, false, false, 2.0F, 3.0F);
        c.keyframes.add(new AnimationClip.Keyframe(6, EasingType.EASE_OUT));
        c.keyframes.add(new AnimationClip.Keyframe(6, EasingType.SNAP));
        return c;
    }

    private static AnimationClip cloneClip(AnimationClip src) {
        AnimationClip c = new AnimationClip(src.id, src.loop, src.upperBodyOnly, src.blendInTicks, src.blendOutTicks);
        for (AnimationClip.Keyframe kf : src.keyframes) {
            c.keyframes.add(kf.copy());
        }
        if (c.keyframes.isEmpty()) {
            c.keyframes.add(new AnimationClip.Keyframe(6, EasingType.EASE_IN_OUT));
        }
        return c;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** 背景模糊度严格为 0：禁用原版背景模糊与变暗，保持 3D 预览世界 100% 锐利通透！ */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // intentionally empty -> zero blur, zero darkening
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = Util.getMeasuringTimeMs();
        this.lastTickMs = this.openedAtMs;

        if (this.client != null) {
            if (!this.savedHudState) {
                this.previousHudHidden = this.client.options.hudHidden;
                this.savedHudState = true;
            }
            // 打开编辑器时自动隐藏全部原版与模组 HUD，提供纯净 3D 分屏工作区
            this.client.options.hudHidden = true;
            if (this.client.player != null) {
                this.orbitYaw = this.client.player.getBodyYaw() + 180.0F;
                this.orbitPitch = 10.0F;
                this.orbitDistance = 3.2F;
                this.orbitPanX = 0.0F;
                this.orbitPanY = 0.0F;
            }
        }

        int panelX = panelLeft();
        int panelY = panelTop();
        this.idField = new TextFieldWidget(this.textRenderer, panelX + 42, panelY + 7, 88, 15, Text.literal("动作ID"));
        this.idField.setMaxLength(32);
        this.idField.setText(this.clip.id);
        this.idField.setChangedListener(s -> this.clip.id = s.trim());
        this.addDrawableChild(this.idField);
    }

    @Override
    public void close() {
        EntityAnimationController.clearEditorPreview();
        if (this.client != null && this.savedHudState) {
            this.client.options.hudHidden = this.previousHudHidden;
            this.savedHudState = false;
        }
        super.close();
    }

    private int panelWidth() {
        return Math.min(284, Math.max(242, (int) (this.width * 0.56F)));
    }

    private int panelLeft() {
        return this.width - panelWidth() - 8;
    }

    private int panelTop() {
        return 6;
    }

    private int panelHeight() {
        return this.height - 12;
    }

    private AnimationClip.Keyframe currentFrame() {
        if (this.clip.keyframes.isEmpty()) {
            this.clip.keyframes.add(new AnimationClip.Keyframe(6, EasingType.EASE_IN_OUT));
        }
        this.selectedFrameIdx = Math.clamp(this.selectedFrameIdx, 0, this.clip.keyframes.size() - 1);
        return this.clip.keyframes.get(this.selectedFrameIdx);
    }

    // ---------------------------------------------------------------- 撤回 / 重做栈
    private void pushUndo() {
        this.undoStack.push(new Snapshot(cloneClip(this.clip), this.selectedFrameIdx));
        while (this.undoStack.size() > MAX_UNDO) {
            this.undoStack.removeLast();
        }
        this.redoStack.clear();
    }

    private void undo() {
        if (this.undoStack.isEmpty()) {
            setStatus("已无可撤回步骤", XianxiaUiTheme.INK_MUTED);
            return;
        }
        this.redoStack.push(new Snapshot(cloneClip(this.clip), this.selectedFrameIdx));
        Snapshot snap = this.undoStack.pop();
        this.clip = snap.clip();
        this.selectedFrameIdx = Math.clamp(snap.selectedFrame(), 0, this.clip.keyframes.size() - 1);
        this.playing = false;
        if (this.idField != null) {
            this.idField.setText(this.clip.id);
        }
        setStatus("↶ 已撤回（剩余 " + this.undoStack.size() + " 步）", XianxiaUiTheme.INK_JADE);
    }

    private void redo() {
        if (this.redoStack.isEmpty()) {
            setStatus("已无可重做步骤", XianxiaUiTheme.INK_MUTED);
            return;
        }
        this.undoStack.push(new Snapshot(cloneClip(this.clip), this.selectedFrameIdx));
        Snapshot snap = this.redoStack.pop();
        this.clip = snap.clip();
        this.selectedFrameIdx = Math.clamp(snap.selectedFrame(), 0, this.clip.keyframes.size() - 1);
        this.playing = false;
        if (this.idField != null) {
            this.idField.setText(this.clip.id);
        }
        setStatus("↷ 已重做", XianxiaUiTheme.INK_JADE);
    }

    private void updateLivePreview() {
        if (this.client == null || this.client.player == null) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        float dtSec = Math.min(0.1F, (now - this.lastTickMs) / 1000.0F);
        this.lastTickMs = now;

        if (this.playing) {
            float speed = this.slowMotion ? 0.25F : 1.0F;
            this.playTick += dtSec * 20.0F * speed;
            float total = this.clip.totalTicks();
            if (this.playTick >= total) {
                if (this.clip.loop) {
                    this.playTick %= total;
                    this.lastPlayedFrame = -1;
                } else {
                    this.playTick = 0.0F;
                    this.playing = false;
                    this.lastPlayedFrame = -1;
                }
            }
            if (this.playing) {
                int fIdx = this.clip.frameIndexAt(this.playTick);
                if (fIdx >= 0 && fIdx != this.lastPlayedFrame) {
                    this.lastPlayedFrame = fIdx;
                    AnimationEventDispatcher.dispatchClientEvents(this.clip.keyframes.get(fIdx).events);
                }
                this.clip.sample(this.playTick, this.previewBuf);
            }
        }
        if (!this.playing) {
            this.previewBuf.reset();
            AnimationClip.Keyframe kf = currentFrame();
            for (BoneId b : BoneId.values()) {
                SkeletonPose.BoneTransform bt = kf.bones.get(b);
                if (bt != null) {
                    this.previewBuf.get(b).copyFrom(bt);
                }
            }
        }

        // 按左右分屏视口宽度占比精确计算水平偏移，让角色分毫不差地居中在左侧 3D 视口中央！
        float sideOffset = 0.0F;
        if (!this.panelCollapsed && this.width > 0 && this.height > 0) {
            float panelFrac = (float) (panelWidth() + 8) / (float) this.width;
            double vFovRad = Math.toRadians(this.client.options.getFov().getValue());
            double aspect = (double) this.width / (double) this.height;
            double halfWorldW = this.orbitDistance * Math.tan(vFovRad * 0.5) * aspect;
            sideOffset = (float) (halfWorldW * panelFrac);
        }
        EntityAnimationController.setEditorCamera(true, this.orbitYaw, this.orbitPitch, this.orbitDistance,
                sideOffset, this.orbitPanX, this.orbitPanY);
        EntityAnimationController.setEditorPreview(this.client.player.getId(), this.previewBuf, this.clip.upperBodyOnly);
    }

    private void rebuildWidgets() {
        this.buttons.clear();
        this.sliders.clear();

        if (this.idField != null) {
            this.idField.visible = !this.panelCollapsed;
        }

        // 左上角控制条（收起面板时依然保留，方便全屏欣赏与播放！）
        this.buttons.add(new BtnHit(10, 28, 44, 14, Text.literal(this.panelCollapsed ? "展开面板" : "收起[Tab]"),
                0xFF2E7D6F, this.panelCollapsed, () -> this.panelCollapsed = !this.panelCollapsed));
        this.buttons.add(new BtnHit(57, 28, 38, 14, Text.literal("复位视角"), 0xFFD2AD62, false, this::resetCamera));
        this.buttons.add(new BtnHit(98, 28, 38, 14, Text.literal(this.playing ? "暂停" : "▶播放"),
                this.playing ? 0xFFB83228 : 0xFF2E7D6F, this.playing, this::togglePlay));

        if (this.panelCollapsed) {
            return;
        }

        int px = panelLeft();
        int py = panelTop();
        int pw = panelWidth();
        int ph = panelHeight();

        // ---- 顶栏：撤回 / 重做 / 保存 / 载入 ----
        int tx = px + 134;
        this.buttons.add(new BtnHit(tx, py + 7, 18, 15, Text.literal("↶"), 0xFF8B7355, !this.undoStack.isEmpty(), this::undo));
        this.buttons.add(new BtnHit(tx + 20, py + 7, 18, 15, Text.literal("↷"), 0xFF8B7355, !this.redoStack.isEmpty(), this::redo));
        this.buttons.add(new BtnHit(tx + 42, py + 7, 46, 15, Text.literal("保存JSON"), 0xFFB83228, false, this::saveCurrentClip));
        this.buttons.add(new BtnHit(tx + 91, py + 7, pw - (tx + 91 - px) - 6, 15, Text.literal("载入"), 0xFF2E7D6F, false, this::cycleLoadClip));

        // ---- 第二行：属性、预设与整帧对称 ----
        int row2Y = py + 25;
        this.buttons.add(new BtnHit(px + 8, row2Y, 46, 14,
                Text.literal(this.clip.loop ? "循环:开" : "循环:关"),
                this.clip.loop ? 0xFF2E7D6F : 0xFF8B7355, this.clip.loop,
                () -> { pushUndo(); this.clip.loop = !this.clip.loop; }));
        this.buttons.add(new BtnHit(px + 57, row2Y, 54, 14,
                Text.literal(this.clip.upperBodyOnly ? "上半身" : "全身"),
                this.clip.upperBodyOnly ? 0xFF2E7D6F : 0xFF8B7355, this.clip.upperBodyOnly,
                () -> { pushUndo(); this.clip.upperBodyOnly = !this.clip.upperBodyOnly; }));
        this.buttons.add(new BtnHit(px + 114, row2Y, 52, 14, Text.literal("套用预设"), 0xFFD2AD62, false, this::applyNextPreset));
        this.buttons.add(new BtnHit(px + 169, row2Y, 52, 14, Text.literal("对称整帧"), 0xFF2E7D6F, false, this::mirrorEntireFrame));
        this.buttons.add(new BtnHit(px + 224, row2Y, pw - 230, 14, Text.literal("归零帧"), 0xFFB83228, false, () -> {
            pushUndo();
            currentFrame().bones.clear();
            setStatus("已归零当前关键帧", XianxiaUiTheme.INK_MUTED);
        }));

        // ---- 中部左列：13 骨骼选择器 ----
        int boneX = px + 8;
        int boneY = py + 45;
        int boneW = 68;
        int boneH = 11;
        BoneId[] allBones = BoneId.values();
        for (int i = 0; i < allBones.length; i++) {
            BoneId b = allBones[i];
            int by = boneY + i * (boneH + 1);
            boolean sel = b == this.selectedBone;
            this.buttons.add(new BtnHit(boneX, by, boneW, boneH, Text.literal(boneCnName(b)),
                    sel ? 0xFFB83228 : 0xFF8B7355, sel, () -> this.selectedBone = b));
        }

        // ---- 中部右列：4 根滑条 + 骨骼工具 ----
        int ctrlX = px + 82;
        int ctrlW = pw - 90;
        int sy = py + 54;
        addAngleSlider(ctrlX, sy, ctrlW, 0, -180.0F, 180.0F, "俯仰 Pitch");
        addAngleSlider(ctrlX, sy + 27, ctrlW, 1, -180.0F, 180.0F, "偏航 Yaw");
        addAngleSlider(ctrlX, sy + 54, ctrlW, 2, -180.0F, 180.0F, "翻滚 Roll");
        addAngleSlider(ctrlX, sy + 81, ctrlW, 3, -8.0F, 10.0F, "上下 PosY");

        int toolY = sy + 111;
        int halfW = (ctrlW - 4) / 2;
        this.buttons.add(new BtnHit(ctrlX, toolY, halfW, 14, Text.literal("镜像此骨"), 0xFF2E7D6F, false, this::mirrorSelectedBone));
        this.buttons.add(new BtnHit(ctrlX + halfW + 4, toolY, halfW, 14, Text.literal("归零此骨"), 0xFFB83228, false, () -> {
            pushUndo();
            currentFrame().bones.remove(this.selectedBone);
            setStatus("已归零：" + boneCnName(this.selectedBone), XianxiaUiTheme.INK_MUTED);
        }));

        // ---- 帧事件轨（紧接骨骼工具下方，7 个可开关事件标签！） ----
        int evY = toolY + 25;
        AnimationClip.Keyframe cur = currentFrame();
        AnimationEventType[] allEvents = AnimationEventType.values();
        int evBtnW = (ctrlW - 9) / 4;
        for (int i = 0; i < allEvents.length; i++) {
            AnimationEventType ev = allEvents[i];
            int col = i % 4;
            int row = i / 4;
            int ex = ctrlX + col * (evBtnW + 3);
            int ey = evY + row * 15;
            boolean enabled = cur.events.contains(ev);
            this.buttons.add(new BtnHit(ex, ey, evBtnW, 13, Text.literal(ev.cnName()),
                    enabled ? 0xFFB83228 : 0xFF8B7355, enabled, () -> {
                        pushUndo();
                        if (cur.events.contains(ev)) {
                            cur.events.remove(ev);
                        } else {
                            cur.events.add(ev);
                            AnimationEventDispatcher.dispatchClientEvents(List.of(ev));
                        }
                    }));
        }

        // ---- 底部时间轴区 ----
        int tlY = py + ph - 54;
        this.buttons.add(new BtnHit(px + 8, tlY, 36, 14,
                Text.literal(this.slowMotion ? "0.25x" : "1.0x"),
                this.slowMotion ? 0xFFD2AD62 : 0xFF8B7355, this.slowMotion,
                () -> this.slowMotion = !this.slowMotion));
        this.buttons.add(new BtnHit(px + 47, tlY, 38, 14, Text.literal("+新增"), 0xFF2E7D6F, false, () -> {
            pushUndo();
            this.clip.keyframes.add(this.selectedFrameIdx + 1, currentFrame().copy());
            this.selectedFrameIdx++;
            this.playing = false;
        }));
        this.buttons.add(new BtnHit(px + 88, tlY, 34, 14, Text.literal("-删帧"), 0xFFB83228, false, () -> {
            if (this.clip.keyframes.size() > 1) {
                pushUndo();
                this.clip.keyframes.remove(this.selectedFrameIdx);
                this.selectedFrameIdx = Math.max(0, this.selectedFrameIdx - 1);
                this.playing = false;
            }
        }));
        // 关键帧顺序左移/右移
        this.buttons.add(new BtnHit(px + 125, tlY, 16, 14, Text.literal("◀"), 0xFF8B7355, false, () -> moveFrame(-1)));
        this.buttons.add(new BtnHit(px + 143, tlY, 16, 14, Text.literal("▶"), 0xFF8B7355, false, () -> moveFrame(1)));

        // 时长 - / + 与缓动曲线
        this.buttons.add(new BtnHit(px + 163, tlY, 16, 14, Text.literal("-t"), 0xFF8B7355, false, () -> {
            pushUndo();
            cur.durationTicks = Math.max(1, cur.durationTicks - 1);
        }));
        this.buttons.add(new BtnHit(px + 181, tlY, 16, 14, Text.literal("+t"), 0xFF8B7355, false, () -> {
            pushUndo();
            cur.durationTicks = Math.min(80, cur.durationTicks + 1);
        }));
        this.buttons.add(new BtnHit(px + 201, tlY, pw - 209, 14, Text.literal("缓动:" + easingShort(cur.easing)), 0xFFD2AD62, false, () -> {
            pushUndo();
            EasingType[] all = EasingType.values();
            cur.easing = all[(cur.easing.ordinal() + 1) % all.length];
        }));

        // 关键帧卡片排布（含事件小红点标识）
        int frameY = tlY + 18;
        int frameCount = this.clip.keyframes.size();
        int cardW = Math.min(48, Math.max(28, (pw - 20) / Math.max(1, frameCount) - 3));
        for (int i = 0; i < frameCount; i++) {
            final int idx = i;
            AnimationClip.Keyframe kf = this.clip.keyframes.get(i);
            int fx = px + 8 + i * (cardW + 3);
            if (fx + cardW > px + pw - 6) {
                break;
            }
            boolean sel = i == this.selectedFrameIdx;
            String mark = kf.events.isEmpty() ? "" : "✦";
            this.buttons.add(new BtnHit(fx, frameY, cardW, 18,
                    Text.literal((i + 1) + "(" + kf.durationTicks + "t)" + mark),
                    sel ? 0xFFB83228 : 0xFF8B7355, sel, () -> {
                        this.selectedFrameIdx = idx;
                        this.playing = false;
                    }));
        }
    }

    private void addAngleSlider(int x, int y, int w, int channel, float min, float max, String label) {
        int btnW = 15;
        int barW = w - btnW * 2 - 6;
        float step = channel == 3 ? 0.5F : 5.0F;
        this.buttons.add(new BtnHit(x, y + 9, btnW, 11, Text.literal("-"), 0xFF8B7355, false, () -> {
            pushUndo();
            adjustChannel(channel, -step, min, max);
        }));
        this.sliders.add(new SliderBox(x + btnW + 3, y + 9, barW, 11, channel, min, max, label));
        this.buttons.add(new BtnHit(x + btnW + 3 + barW + 3, y + 9, btnW, 11, Text.literal("+"), 0xFF8B7355, false, () -> {
            pushUndo();
            adjustChannel(channel, step, min, max);
        }));
    }

    private void togglePlay() {
        this.playing = !this.playing;
        if (this.playing) {
            this.playTick = 0.0F;
            this.lastPlayedFrame = -1;
        }
    }

    private void resetCamera() {
        if (this.client != null && this.client.player != null) {
            this.orbitYaw = this.client.player.getBodyYaw() + 180.0F;
        }
        this.orbitPitch = 10.0F;
        this.orbitDistance = 3.2F;
        this.orbitPanX = 0.0F;
        this.orbitPanY = 0.0F;
        setStatus("已复位 3D 预览视角与平移", XianxiaUiTheme.INK_JADE);
    }

    private void moveFrame(int delta) {
        int target = this.selectedFrameIdx + delta;
        if (target < 0 || target >= this.clip.keyframes.size()) {
            return;
        }
        pushUndo();
        AnimationClip.Keyframe kf = this.clip.keyframes.remove(this.selectedFrameIdx);
        this.clip.keyframes.add(target, kf);
        this.selectedFrameIdx = target;
    }

    private float getChannelValue(int channel) {
        SkeletonPose.BoneTransform bt = currentFrame().bones.get(this.selectedBone);
        if (bt == null) {
            return 0.0F;
        }
        return switch (channel) {
            case 0 -> bt.pitch * RAD_TO_DEG;
            case 1 -> bt.yaw * RAD_TO_DEG;
            case 2 -> bt.roll * RAD_TO_DEG;
            default -> bt.offsetY;
        };
    }

    private void setChannelValue(int channel, float val) {
        this.playing = false;
        SkeletonPose.BoneTransform bt = currentFrame().getOrCreate(this.selectedBone);
        switch (channel) {
            case 0 -> bt.pitch = val * DEG_TO_RAD;
            case 1 -> bt.yaw = val * DEG_TO_RAD;
            case 2 -> bt.roll = val * DEG_TO_RAD;
            default -> bt.offsetY = val;
        }
    }

    private void adjustChannel(int channel, float delta, float min, float max) {
        setChannelValue(channel, MathHelper.clamp(getChannelValue(channel) + delta, min, max));
    }

    private void mirrorSelectedBone() {
        BoneId target = this.selectedBone.mirrored();
        if (target == this.selectedBone) {
            setStatus("中轴骨骼无需镜像", XianxiaUiTheme.INK_MUTED);
            return;
        }
        pushUndo();
        SkeletonPose.BoneTransform src = currentFrame().bones.get(this.selectedBone);
        if (src == null) {
            currentFrame().bones.remove(target);
        } else {
            SkeletonPose.BoneTransform dst = currentFrame().getOrCreate(target);
            dst.pitch = src.pitch;
            dst.yaw = -src.yaw;
            dst.roll = -src.roll;
            dst.offsetX = -src.offsetX;
            dst.offsetY = src.offsetY;
            dst.offsetZ = src.offsetZ;
        }
        setStatus("已镜像至：" + boneCnName(target), XianxiaUiTheme.INK_JADE);
    }

    /** 一键将整帧左右完全对称翻转（左撩一键变右撩！）。 */
    private void mirrorEntireFrame() {
        pushUndo();
        AnimationClip.Keyframe src = currentFrame().copy();
        AnimationClip.Keyframe dst = currentFrame();
        dst.bones.clear();
        for (BoneId b : BoneId.values()) {
            SkeletonPose.BoneTransform orig = src.bones.get(b);
            if (orig == null) {
                continue;
            }
            BoneId mb = b.mirrored();
            SkeletonPose.BoneTransform t = dst.getOrCreate(mb);
            t.pitch = orig.pitch;
            t.yaw = -orig.yaw;
            t.roll = -orig.roll;
            t.offsetX = -orig.offsetX;
            t.offsetY = orig.offsetY;
            t.offsetZ = orig.offsetZ;
        }
        setStatus("✦ 已将整帧左右镜像翻转", XianxiaUiTheme.INK_JADE);
    }

    private void applyNextPreset() {
        pushUndo();
        this.playing = false;
        AnimationClip.Keyframe kf = currentFrame();
        kf.bones.clear();
        this.presetCycle = (this.presetCycle + 1) % 4;
        switch (this.presetCycle) {
            case 0 -> setStatus("预设：自然站立", XianxiaUiTheme.INK_JADE);
            case 1 -> {
                kf.getOrCreate(BoneId.PELVIS).offsetY = 5.5F;
                kf.getOrCreate(BoneId.RIGHT_THIGH).setAngles(-78 * DEG_TO_RAD, 28 * DEG_TO_RAD, 14 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.RIGHT_SHIN).setAngles(96 * DEG_TO_RAD, 0, -18 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.LEFT_THIGH).setAngles(-78 * DEG_TO_RAD, -28 * DEG_TO_RAD, -14 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.LEFT_SHIN).setAngles(96 * DEG_TO_RAD, 0, 18 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.RIGHT_UPPER_ARM).setAngles(-30 * DEG_TO_RAD, -15 * DEG_TO_RAD, 12 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.RIGHT_FOREARM).setAngles(-60 * DEG_TO_RAD, 18 * DEG_TO_RAD, 0);
                kf.getOrCreate(BoneId.LEFT_UPPER_ARM).setAngles(-30 * DEG_TO_RAD, 15 * DEG_TO_RAD, -12 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.LEFT_FOREARM).setAngles(-60 * DEG_TO_RAD, -18 * DEG_TO_RAD, 0);
                setStatus("预设：盘腿打坐", XianxiaUiTheme.INK_JADE);
            }
            case 2 -> {
                kf.getOrCreate(BoneId.CHEST).setAngles(4 * DEG_TO_RAD, -24 * DEG_TO_RAD, 0);
                kf.getOrCreate(BoneId.RIGHT_UPPER_ARM).setAngles(-72 * DEG_TO_RAD, -32 * DEG_TO_RAD, 16 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.RIGHT_FOREARM).setAngles(-46 * DEG_TO_RAD, 0, 0);
                kf.getOrCreate(BoneId.RIGHT_HAND_ITEM).setAngles(14 * DEG_TO_RAD, 0, -18 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.LEFT_UPPER_ARM).setAngles(-42 * DEG_TO_RAD, 30 * DEG_TO_RAD, -10 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.LEFT_FOREARM).setAngles(-68 * DEG_TO_RAD, 0, 0);
                setStatus("预设：青崖持剑起手", XianxiaUiTheme.INK_JADE);
            }
            case 3 -> {
                kf.getOrCreate(BoneId.PELVIS).offsetY = 1.2F;
                kf.getOrCreate(BoneId.CHEST).setAngles(-14 * DEG_TO_RAD, -14 * DEG_TO_RAD, 0);
                kf.getOrCreate(BoneId.RIGHT_UPPER_ARM).setAngles(-152 * DEG_TO_RAD, -12 * DEG_TO_RAD, 10 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.RIGHT_FOREARM).setAngles(-40 * DEG_TO_RAD, 0, 0);
                kf.getOrCreate(BoneId.LEFT_UPPER_ARM).setAngles(-145 * DEG_TO_RAD, 18 * DEG_TO_RAD, -10 * DEG_TO_RAD);
                kf.getOrCreate(BoneId.LEFT_FOREARM).setAngles(-42 * DEG_TO_RAD, 0, 0);
                kf.getOrCreate(BoneId.RIGHT_THIGH).setAngles(-34 * DEG_TO_RAD, 0, 0);
                kf.getOrCreate(BoneId.RIGHT_SHIN).setAngles(44 * DEG_TO_RAD, 0, 0);
                kf.getOrCreate(BoneId.LEFT_THIGH).setAngles(28 * DEG_TO_RAD, 0, 0);
                kf.getOrCreate(BoneId.LEFT_SHIN).setAngles(22 * DEG_TO_RAD, 0, 0);
                setStatus("预设：弓步擎剑蓄力", XianxiaUiTheme.INK_JADE);
            }
        }
    }

    private void saveCurrentClip() {
        try {
            if (this.idField != null && !this.idField.getText().trim().isEmpty()) {
                this.clip.id = this.idField.getText().trim();
            }
            Path saved = AnimationRegistry.saveUserClip(cloneClip(this.clip));
            setStatus("✦ 已保存热生效：" + saved.getFileName(), XianxiaUiTheme.INK_JADE);
        } catch (Exception e) {
            setStatus("保存失败：" + e.getMessage(), XianxiaUiTheme.INK_CINNABAR);
        }
    }

    private void cycleLoadClip() {
        List<String> ids = new ArrayList<>(AnimationRegistry.allIds());
        if (ids.isEmpty()) {
            setStatus("暂无已加载动作", XianxiaUiTheme.INK_MUTED);
            return;
        }
        pushUndo();
        int curIdx = ids.indexOf(this.clip.id);
        String nextId = ids.get((curIdx + 1) % ids.size());
        AnimationClip loaded = AnimationRegistry.get(nextId);
        if (loaded != null) {
            this.clip = cloneClip(loaded);
            this.selectedFrameIdx = 0;
            this.playing = false;
            if (this.idField != null) {
                this.idField.setText(this.clip.id);
            }
            setStatus("✦ 已载入动作：" + this.clip.id, XianxiaUiTheme.INK_JADE);
        }
    }

    private void setStatus(String msg, int color) {
        this.statusMessage = Text.literal(msg);
        this.statusColor = color;
    }

    // ---------------------------------------------------------------- 键盘快捷键（Blockbench 风格）
    @Override
    public boolean keyPressed(KeyInput input) {
        boolean typing = this.idField != null && this.idField.isFocused();
        boolean ctrl = input.hasCtrlOrCmd();
        int key = input.key();

        if (ctrl && key == GLFW.GLFW_KEY_Z) {
            if (input.hasShift()) {
                redo();
            } else {
                undo();
            }
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_Y) {
            redo();
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_S) {
            saveCurrentClip();
            return true;
        }
        if (!typing) {
            if (ctrl && key == GLFW.GLFW_KEY_C) {
                this.clipboardFrame = currentFrame().copy();
                setStatus("已复制第 " + (this.selectedFrameIdx + 1) + " 帧姿态", XianxiaUiTheme.INK_JADE);
                return true;
            }
            if (ctrl && key == GLFW.GLFW_KEY_V && this.clipboardFrame != null) {
                pushUndo();
                this.clip.keyframes.set(this.selectedFrameIdx, this.clipboardFrame.copy());
                this.playing = false;
                setStatus("已粘贴姿态至第 " + (this.selectedFrameIdx + 1) + " 帧", XianxiaUiTheme.INK_JADE);
                return true;
            }
            if (key == GLFW.GLFW_KEY_SPACE) {
                togglePlay();
                return true;
            }
            if (key == GLFW.GLFW_KEY_TAB) {
                this.panelCollapsed = !this.panelCollapsed;
                return true;
            }
            if (key == GLFW.GLFW_KEY_LEFT) {
                this.selectedFrameIdx = Math.max(0, this.selectedFrameIdx - 1);
                this.playing = false;
                return true;
            }
            if (key == GLFW.GLFW_KEY_RIGHT) {
                this.selectedFrameIdx = Math.min(this.clip.keyframes.size() - 1, this.selectedFrameIdx + 1);
                this.playing = false;
                return true;
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        // 左侧 3D 区域（或面板收起时全屏）滚轮无级放大缩小镜头！
        if (this.panelCollapsed || mouseX < panelLeft()) {
            this.orbitDistance = MathHelper.clamp(this.orbitDistance - (float) verticalAmount * 0.32F, 1.35F, 7.5F);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (SliderBox s : this.sliders) {
                if (s.contains(click.x(), click.y())) {
                    pushUndo();
                    this.activeSliderChannel = s.channel();
                    updateSliderFromMouse(s, click.x());
                    return true;
                }
            }
            for (BtnHit btn : this.buttons) {
                if (btn.contains(click.x(), click.y())) {
                    if (this.client != null && this.client.player != null) {
                        this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.15F);
                    }
                    btn.action().run();
                    return true;
                }
            }
            if (this.panelCollapsed || click.x() < panelLeft()) {
                this.draggingRotate = true;
                this.lastDragX = click.x();
                this.lastDragY = click.y();
                if (this.idField != null) {
                    this.idField.setFocused(false);
                }
                return true;
            }
        } else if ((click.button() == 1 || click.button() == 2) && (this.panelCollapsed || click.x() < panelLeft())) {
            // 右键或中键拖拽：自由平移 3D 镜头焦点位置（上下左右特写！）
            this.draggingPan = true;
            this.lastDragX = click.x();
            this.lastDragY = click.y();
            if (this.idField != null) {
                this.idField.setFocused(false);
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (this.activeSliderChannel >= 0) {
            for (SliderBox s : this.sliders) {
                if (s.channel() == this.activeSliderChannel) {
                    updateSliderFromMouse(s, click.x());
                    return true;
                }
            }
        }
        if (this.draggingRotate) {
            float dx = (float) (click.x() - this.lastDragX);
            float dy = (float) (click.y() - this.lastDragY);
            this.lastDragX = click.x();
            this.lastDragY = click.y();
            this.orbitYaw += dx * 0.65F;
            this.orbitPitch = MathHelper.clamp(this.orbitPitch + dy * 0.50F, -60.0F, 60.0F);
            return true;
        }
        if (this.draggingPan) {
            float dx = (float) (click.x() - this.lastDragX);
            float dy = (float) (click.y() - this.lastDragY);
            this.lastDragX = click.x();
            this.lastDragY = click.y();
            float scale = 0.0045F * this.orbitDistance;
            this.orbitPanX = MathHelper.clamp(this.orbitPanX - dx * scale, -6.0F, 6.0F);
            this.orbitPanY = MathHelper.clamp(this.orbitPanY + dy * scale, -3.0F, 4.0F);
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.activeSliderChannel = -1;
        this.draggingRotate = false;
        this.draggingPan = false;
        return super.mouseReleased(click);
    }

    private void updateSliderFromMouse(SliderBox s, double mouseX) {
        float ratio = MathHelper.clamp((float) ((mouseX - s.x()) / Math.max(1, s.w())), 0.0F, 1.0F);
        float val = MathHelper.lerp(ratio, s.min(), s.max());
        val = s.channel() == 3 ? Math.round(val * 4.0F) / 4.0F : Math.round(val);
        setChannelValue(s.channel(), val);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateLivePreview();
        rebuildWidgets();

        // 左侧 3D 分屏独立取景视口框（将画面干净切分为「左侧3D演武视口 | 右侧古卷工作台」）
        int vpW = this.panelCollapsed ? (this.width - 12) : (panelLeft() - 10);
        int vpH = this.height - 12;
        XianxiaUiTheme.drawBorder(context, 6, 6, vpW, vpH, 0xAA7B3D22);
        XianxiaUiTheme.drawBorder(context, 8, 8, vpW - 4, vpH - 4, 0x55306C64);
        // 视口四角古风金角标
        context.fill(5, 5, 14, 7, 0xFFD2AD62);
        context.fill(5, 5, 7, 14, 0xFFD2AD62);
        context.fill(6 + vpW - 9, 5, 7 + vpW, 7, 0xFFD2AD62);
        context.fill(5 + vpW, 5, 7 + vpW, 14, 0xFFD2AD62);
        context.fill(5, 5 + vpH, 14, 7 + vpH, 0xFFD2AD62);
        context.fill(5, 6 + vpH - 9, 7, 7 + vpH, 0xFFD2AD62);
        context.fill(6 + vpW - 9, 5 + vpH, 7 + vpW, 7 + vpH, 0xFFD2AD62);
        context.fill(5 + vpW, 6 + vpH - 9, 7 + vpW, 7 + vpH, 0xFFD2AD62);

        // 左上角雅致宣纸状态签（清晰标示当前缩放距离与操控提示）
        String camHint = String.format(Locale.ROOT, "3D 演武视口 · %.1fm · 左转/右移/滚缩放", this.orbitDistance);
        int hintW = Math.min(vpW - 12, this.textRenderer.getWidth(camHint) + 12);
        context.fill(10, 10, 10 + hintW, 25, 0xD8EFE1C3);
        XianxiaUiTheme.drawBorder(context, 10, 10, hintW, 15, 0xCC7B3D22);
        context.drawText(this.textRenderer, camHint, 15, 14, XianxiaUiTheme.INK_TITLE, false);

        if (!this.panelCollapsed) {
            int px = panelLeft();
            int py = panelTop();
            int pw = panelWidth();
            int ph = panelHeight();

            float open = XianxiaUiTheme.easeOutCubic(Util.getMeasuringTimeMs() - this.openedAtMs, 200.0);
            int drawH = Math.max(30, Math.round(ph * open));
            context.fillGradient(px, py, px + pw, py + drawH, 0xF0EFE1C3, 0xF0E2CFA8);
            XianxiaUiTheme.drawBorder(context, px, py, pw, drawH, 0xFF7B3D22);
            XianxiaUiTheme.drawBorder(context, px + 2, py + 2, pw - 4, drawH - 4, 0xAA306C64);

            if (open >= 0.88F) {
                context.drawText(this.textRenderer, "动作:", px + 8, py + 11, XianxiaUiTheme.INK_TITLE, false);
                XianxiaUiTheme.drawOrnamentalDivider(context, px + 8, py + 41, pw - 16, XianxiaUiTheme.INK_DIVIDER);
                context.drawText(this.textRenderer, "当前：" + boneCnName(this.selectedBone), px + 82, py + 45, XianxiaUiTheme.INK_CINNABAR, false);
                context.drawText(this.textRenderer, "帧事件（经过此帧实时触发）：", px + 82, py + 181, XianxiaUiTheme.INK_TITLE, false);

                // 渲染 4 根宣纸滑条
                for (SliderBox s : this.sliders) {
                    float val = getChannelValue(s.channel());
                    float ratio = MathHelper.clamp((val - s.min()) / (s.max() - s.min()), 0.0F, 1.0F);
                    String valStr = s.channel() == 3
                            ? String.format(Locale.ROOT, "%.1f", val)
                            : String.format(Locale.ROOT, "%d°", Math.round(val));
                    context.drawText(this.textRenderer, s.label(), s.x() - 17, s.y() - 8, XianxiaUiTheme.INK_TEXT, false);
                    int vw = this.textRenderer.getWidth(valStr);
                    context.drawText(this.textRenderer, valStr, s.x() + s.w() + 17 - vw, s.y() - 8, XianxiaUiTheme.INK_JADE, false);

                    context.fill(s.x(), s.y() + 3, s.x() + s.w(), s.y() + 8, 0xBBC6B28D);
                    XianxiaUiTheme.drawBorder(context, s.x(), s.y() + 3, s.w(), 5, 0xCC7F6644);
                    int zeroX = s.x() + Math.round(((0.0F - s.min()) / (s.max() - s.min())) * s.w());
                    context.fill(zeroX, s.y() + 2, zeroX + 1, s.y() + 9, 0x885C4730);

                    int knobX = s.x() + Math.round(ratio * (s.w() - 6));
                    context.fill(knobX, s.y() + 1, knobX + 6, s.y() + 10, 0xFFB83228);
                    XianxiaUiTheme.drawBorder(context, knobX, s.y() + 1, 6, 9, 0xFFF2D48B);
                }

                // 底部时间轴分隔线、实时播放进度红线与状态提示
                int tlY = py + ph - 54;
                XianxiaUiTheme.drawOrnamentalDivider(context, px + 8, tlY - 4, pw - 16, XianxiaUiTheme.INK_DIVIDER);
                if (this.playing) {
                    float progress = MathHelper.clamp(this.playTick / this.clip.totalTicks(), 0.0F, 1.0F);
                    int barW = pw - 16;
                    context.fill(px + 8, tlY - 2, px + 8 + Math.round(barW * progress), tlY - 1, 0xFFB83228);
                }
                context.drawText(this.textRenderer, this.statusMessage, px + 8, py + ph - 13, this.statusColor, false);
            }
        }

        // 渲染全部按钮（含左上角按钮）
        for (BtnHit btn : this.buttons) {
            boolean hovered = btn.contains(mouseX, mouseY);
            XianxiaUiTheme.drawScrollButton(context, this.textRenderer, btn.x(), btn.y(), btn.w(), btn.h(),
                    btn.label(), btn.accent(), hovered || btn.active(), true);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private static String boneCnName(BoneId b) {
        return switch (b) {
            case PELVIS -> "腰胯";
            case CHEST -> "胸廓";
            case HEAD -> "头部";
            case RIGHT_UPPER_ARM -> "右上臂";
            case RIGHT_FOREARM -> "右前臂";
            case RIGHT_HAND_ITEM -> "右手持物";
            case LEFT_UPPER_ARM -> "左上臂";
            case LEFT_FOREARM -> "左前臂";
            case LEFT_HAND_ITEM -> "左手持物";
            case RIGHT_THIGH -> "右大腿";
            case RIGHT_SHIN -> "右小腿";
            case LEFT_THIGH -> "左大腿";
            case LEFT_SHIN -> "左小腿";
        };
    }

    private static String easingShort(EasingType e) {
        return switch (e) {
            case LINEAR -> "线性";
            case EASE_IN -> "缓入";
            case EASE_OUT -> "缓出";
            case EASE_IN_OUT -> "柔滑";
            case SNAP -> "疾斩";
        };
    }
}
