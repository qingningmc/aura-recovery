package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.InstrumentHarmonyTheory;
import com.qingning.aura_recovery.network.PlayInstrumentNotePayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 零遮挡沉浸式底栏演奏 HUD（古琴 / 玉笛 · 附专业音程「谐律 / 裂律」双维律动槽）：
 * <ul>
 *   <li>屏幕上方 85% 完全通透无遮罩，按住鼠标右键拖动即可自由环顾山水与听众；</li>
 *   <li>按键瞬间本地零延迟发声（16 弦无缝混音不丢音），同步实时演算相邻两音音程协和度；</li>
 *   <li>顶栏内嵌紧凑双微槽：【谐】（宫徵相生/三六和雅，青玉暖金）与【铮】（变徵裂帛/半音相激，绯红紫电）。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class InstrumentPlayScreen extends Screen {

    private static final int BAR_W = 368;
    private static final int BAR_H = 58;

    private static final int[] PENTATONIC_SEMITONES = {0, 2, 4, 7, 9};
    private static final String[] PENTATONIC_NAMES = {"宫1", "商2", "角3", "徵5", "羽6"};

    private static final int[] DIATONIC_SEMITONES = {0, 2, 4, 5, 7, 9, 11};
    private static final String[] DIATONIC_NAMES = {"1", "2", "3", "4", "5", "6", "7"};

    private static final int[][] ROW_KEYS = {
            {GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_T, GLFW.GLFW_KEY_Y, GLFW.GLFW_KEY_U},
            {GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_J},
            {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N, GLFW.GLFW_KEY_M}
    };
    private static final String[][] ROW_KEY_LABELS = {
            {"Q", "W", "E", "R", "T", "Y", "U"},
            {"A", "S", "D", "F", "G", "H", "J"},
            {"Z", "X", "C", "V", "B", "N", "M"}
    };
    private static final int[] ROW_BASE_SEMI = {18, 6, -6}; // 高音 C5 / 中音 C4 / 低音 C3

    private static final InstrumentHarmonyTheory.GaugeState CLIENT_GAUGE = new InstrumentHarmonyTheory.GaugeState();

    private final boolean flute;
    private final ArtifactData artifactData;
    private final @Nullable BlockPos placedPos;
    private boolean pentatonicMode = true;

    private final Set<Integer> heldGlfwKeys = new HashSet<>();
    private final Map<Integer, Long> noteGlowUntilMs = new HashMap<>();
    private Integer activeFluteSemitone = null;
    private boolean rightDraggingCamera = false;

    private String lastIntervalKey = "";
    private boolean lastConsonant = true;
    private int lastDeltaAmount = 0;
    private long intervalBadgeUntilMs = 0L;

    private record NotePad(int x, int y, int w, int h, int glfwKey, int semitone, String noteLabel, String keyLabel) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<NotePad> notePads = new ArrayList<>();
    private int toggleBtnX, toggleBtnY, toggleBtnW, toggleBtnH;

    public InstrumentPlayScreen(boolean flute, ArtifactData data, @Nullable BlockPos placedPos) {
        super(Text.translatable(flute
                ? "screen.aura_recovery.instrument.title_flute"
                : "screen.aura_recovery.instrument.title_guqin"));
        this.flute = flute;
        this.artifactData = data;
        this.placedPos = placedPos;
    }

    public static void open(boolean flute, ArtifactData data, @Nullable BlockPos placedPos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new InstrumentPlayScreen(flute, data, placedPos)));
    }

    /** 玩家潜行施放主动音杀神通后同步清空客户端预览余韵槽。 */
    public static void onActiveSkillConsumedGauges() {
        CLIENT_GAUGE.clearGaugesKeepPitch();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // 彻底取消全屏模糊/变暗遮罩，保持修仙山水画面 100% 清澈通透！
    }

    private boolean isShiftDown() {
        long handle = MinecraftClient.getInstance().getWindow().getHandle();
        return GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private void triggerNote(int baseSemitone) {
        int semi = baseSemitone + (!this.pentatonicMode && isShiftDown() ? 1 : 0);
        long now = Util.getMeasuringTimeMs();
        this.noteGlowUntilMs.put(baseSemitone, now + (this.flute ? 600L : 360L));

        if (this.flute) {
            this.activeFluteSemitone = semi;
        }

        // 1. 本地零延迟立即发声（不等网络往返，快弹绝不丢音！）
        int act = this.flute ? 1 : 0;
        AcousticInstrumentSoundPlayer.playLocalPerformance(this.flute, act, semi);

        // 2. 同步推演本地 HUD「谐律 / 裂律」音程条
        InstrumentHarmonyTheory.StepResult step = InstrumentHarmonyTheory.evaluateAndAdvance(CLIENT_GAUGE, semi, now);
        if (step.harmonyGain() > 0 || step.dissonanceGain() > 0) {
            this.lastIntervalKey = step.intervalKey();
            this.lastConsonant = step.consonant();
            this.lastDeltaAmount = step.consonant() ? step.harmonyGain() : step.dissonanceGain();
            this.intervalBadgeUntilMs = now + 1800L;
        }

        // 3. 发包给服务端广播周遭听众并结算权威谐律/裂律神通效果
        if (ClientPlayNetworking.canSend(PlayInstrumentNotePayload.ID)) {
            ClientPlayNetworking.send(new PlayInstrumentNotePayload(act, semi, this.placedPos));
        }
    }

    private void stopFluteSustain() {
        if (this.flute && this.activeFluteSemitone != null) {
            int stopped = this.activeFluteSemitone;
            this.activeFluteSemitone = null;
            AcousticInstrumentSoundPlayer.playLocalPerformance(true, 3, stopped);
            if (ClientPlayNetworking.canSend(PlayInstrumentNotePayload.ID)) {
                ClientPlayNetworking.send(new PlayInstrumentNotePayload(3, stopped, this.placedPos));
            }
        }
    }

    @Override
    public void removed() {
        this.activeFluteSemitone = null;
        AcousticInstrumentSoundPlayer.playLocalPerformance(this.flute, 4, 6);
        if (ClientPlayNetworking.canSend(PlayInstrumentNotePayload.ID)) {
            ClientPlayNetworking.send(new PlayInstrumentNotePayload(4, 6, this.placedPos));
        }
        super.removed();
    }

    /** 根据当前窗口大小与缩放动态生成弦徽键位，防止窗口未渲染首帧时快捷键列表为空。 */
    private void rebuildPads(int left, int top) {
        this.notePads.clear();
        int cols = this.pentatonicMode ? 5 : 7;
        int[] semis = this.pentatonicMode ? PENTATONIC_SEMITONES : DIATONIC_SEMITONES;
        String[] names = this.pentatonicMode ? PENTATONIC_NAMES : DIATONIC_NAMES;

        int gridLeft = left + 28;
        int gridWidth = BAR_W - 34;
        int gap = 4;
        int padW = (gridWidth - gap * (cols - 1)) / cols;
        int padH = 12;

        for (int r = 0; r < 3; r++) {
            int ry = top + 17 + r * (padH + 2);
            for (int c = 0; c < cols; c++) {
                int px = gridLeft + c * (padW + gap);
                int baseSemi = ROW_BASE_SEMI[r] + semis[c];
                this.notePads.add(new NotePad(px, ry, padW, padH, ROW_KEYS[r][c], baseSemi, names[c], ROW_KEY_LABELS[r][c]));
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        CLIENT_GAUGE.decayIfIdle(now);

        int left = (this.width - BAR_W) / 2;
        int top = this.height - BAR_H - 24;
        int accent = 0xFF000000 | this.artifactData.accentColor();
        rebuildPads(left, top);

        // 轻透水墨底栏与金丝细框
        context.fill(left, top, left + BAR_W, top + BAR_H, 0xAD0E1418);
        drawBorder(context, left, top, BAR_W, BAR_H, 0xBBD4AF64);

        // 顶行：器名 + 【谐律 / 裂律】双专业音程微槽 + 实时音程名印记 + [Tab] 音阶切换胶囊
        context.drawText(this.textRenderer, this.title, left + 7, top + 3, 0xFFF2E2BC, true);

        int gaugeStartX = left + 12 + this.textRenderer.getWidth(this.title);
        drawMiniGauge(context, gaugeStartX, top + 3,
                Text.translatable("screen.aura_recovery.instrument.gauge_harmony"),
                CLIENT_GAUGE.harmony, 0xFF6AE8BA, 0xFFEAD27A);
        drawMiniGauge(context, gaugeStartX + 58, top + 3,
                Text.translatable("screen.aura_recovery.instrument.gauge_dissonance"),
                CLIENT_GAUGE.dissonance, 0xFFFF6E88, 0xFFD06EFF);

        int infoX = gaugeStartX + 120;
        if (now < this.intervalBadgeUntilMs && !this.lastIntervalKey.isEmpty()) {
            Text badge = Text.translatable("screen.aura_recovery.instrument.interval." + this.lastIntervalKey,
                    this.lastDeltaAmount);
            int badgeCol = this.lastConsonant ? 0xFF8EF5CA : 0xFFFF8CA2;
            context.drawText(this.textRenderer, badge, infoX, top + 3, badgeCol, true);
        } else {
            Text camHint = Text.translatable("screen.aura_recovery.instrument.cam_hint");
            context.drawText(this.textRenderer, camHint, infoX, top + 3, 0x999EB2B8, false);
        }

        this.toggleBtnW = 108;
        this.toggleBtnH = 12;
        this.toggleBtnX = left + BAR_W - 6 - this.toggleBtnW;
        this.toggleBtnY = top + 2;
        boolean hoverToggle = mouseX >= toggleBtnX && mouseX <= toggleBtnX + toggleBtnW
                && mouseY >= toggleBtnY && mouseY <= toggleBtnY + toggleBtnH;
        context.fill(toggleBtnX, toggleBtnY, toggleBtnX + toggleBtnW, toggleBtnY + toggleBtnH,
                hoverToggle ? 0xBB2C4044 : 0x881A262A);
        drawBorder(context, toggleBtnX, toggleBtnY, toggleBtnW, toggleBtnH,
                this.pentatonicMode ? 0xCCE2B857 : 0xCC7CE8D2);
        Text modeLabel = Text.translatable(this.pentatonicMode
                ? "screen.aura_recovery.instrument.mode_pentatonic"
                : "screen.aura_recovery.instrument.mode_diatonic");
        context.drawText(this.textRenderer, modeLabel,
                toggleBtnX + (toggleBtnW - this.textRenderer.getWidth(modeLabel)) / 2,
                toggleBtnY + 2, 0xFFF2F6F6, false);

        // 三行紧凑流光弦徽条
        int padH = 12;
        int gridLeft = left + 28;
        for (int r = 0; r < 3; r++) {
            int ry = top + 17 + r * (padH + 2);
            Text oct = Text.translatable("screen.aura_recovery.instrument.octave." + r);
            context.drawText(this.textRenderer, oct, left + 6, ry + 2, 0xCCB8A88A, false);
            context.fill(gridLeft - 2, ry + padH / 2, left + BAR_W - 6, ry + padH / 2 + 1,
                    this.flute ? 0x337CE8C6 : 0x44D8B46A);
        }

        for (NotePad pad : this.notePads) {
            boolean heldFlute = this.flute && this.activeFluteSemitone != null
                    && (this.activeFluteSemitone == pad.semitone() || this.activeFluteSemitone == pad.semitone() + 1);
            boolean glowing = heldFlute || now < this.noteGlowUntilMs.getOrDefault(pad.semitone(), 0L)
                    || this.heldGlfwKeys.contains(pad.glfwKey());
            boolean hovered = pad.contains(mouseX, mouseY);

            int bg = glowing ? 0xCC355450 : (hovered ? 0x99283438 : 0x77161E22);
            int border = glowing ? accent : (hovered ? 0xBBD8C28A : 0x6656646A);
            context.fill(pad.x(), pad.y(), pad.x() + pad.w(), pad.y() + pad.h(), bg);
            drawBorder(context, pad.x(), pad.y(), pad.w(), pad.h(), border);

            String label = pad.keyLabel() + "·" + pad.noteLabel()
                    + (!this.pentatonicMode && isShiftDown() ? "#" : "");
            context.drawText(this.textRenderer, label,
                    pad.x() + (pad.w() - this.textRenderer.getWidth(label)) / 2,
                    pad.y() + 2, glowing ? 0xFFFFEA9F : 0xFFDCE6E8, false);
        }
    }

    private void drawMiniGauge(DrawContext context, int x, int y, Text shortLabel, int value, int barCol, int fullCol) {
        context.drawText(this.textRenderer, shortLabel, x, y, barCol, false);
        int bx = x + this.textRenderer.getWidth(shortLabel) + 2;
        int bw = 38;
        int bh = 6;
        int by = y + 1;
        context.fill(bx, by, bx + bw, by + bh, 0x88182226);
        drawBorder(context, bx, by, bw, bh, 0x775A6E74);
        int fillW = Math.round((bw - 2) * (Math.clamp(value, 0, 100) / 100.0F));
        if (fillW > 0) {
            context.fill(bx + 1, by + 1, bx + 1 + fillW, by + bh - 1, value >= 75 ? fullCol : barCol);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (this.notePads.isEmpty()) {
            rebuildPads((this.width - BAR_W) / 2, this.height - BAR_H - 24);
        }
        if (click.button() == 0) {
            if (click.x() >= toggleBtnX && click.x() <= toggleBtnX + toggleBtnW
                    && click.y() >= toggleBtnY && click.y() <= toggleBtnY + toggleBtnH) {
                stopFluteSustain();
                this.pentatonicMode = !this.pentatonicMode;
                return true;
            }
            for (NotePad pad : this.notePads) {
                if (pad.contains(click.x(), click.y())) {
                    triggerNote(pad.semitone());
                    return true;
                }
            }
        } else if (click.button() == 1) {
            this.rightDraggingCamera = true;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.rightDraggingCamera && this.client != null && this.client.player != null) {
            float sens = 0.28F;
            this.client.player.setYaw(this.client.player.getYaw() + (float) offsetX * sens);
            this.client.player.setPitch(MathHelper.clamp(this.client.player.getPitch() + (float) offsetY * sens, -89.0F, 89.0F));
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (click.button() == 1) {
            this.rightDraggingCamera = false;
        } else if (click.button() == 0 && this.flute && this.heldGlfwKeys.isEmpty()) {
            stopFluteSustain();
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            stopFluteSustain();
            return super.keyPressed(input);
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            stopFluteSustain();
            this.pentatonicMode = !this.pentatonicMode;
            rebuildPads((this.width - BAR_W) / 2, this.height - BAR_H - 24);
            return true;
        }
        if (this.heldGlfwKeys.contains(key)) {
            return true;
        }
        if (this.notePads.isEmpty()) {
            rebuildPads((this.width - BAR_W) / 2, this.height - BAR_H - 24);
        }
        for (NotePad pad : this.notePads) {
            if (pad.glfwKey() == key) {
                this.heldGlfwKeys.add(key);
                triggerNote(pad.semitone());
                return true;
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean keyReleased(KeyInput input) {
        int key = input.key();
        this.heldGlfwKeys.remove(key);
        if (this.flute && this.heldGlfwKeys.isEmpty()) {
            stopFluteSustain();
        }
        return super.keyReleased(input);
    }

    private static void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }
}
