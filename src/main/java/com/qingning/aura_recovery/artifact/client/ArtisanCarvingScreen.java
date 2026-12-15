package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtisanManager;
import com.qingning.aura_recovery.artifact.ArtisanRecipeType;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.network.CraftArtisanArtifactPayload;
import com.qingning.aura_recovery.network.OpenArtisanDeskPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * 【刻刀架】百工手作界面——告别千篇一律滑块，实现「一器一艺」三套独立手作仪式：
 * <ul>
 *   <li><b>斫【古琴】——「张丝调轸」</b>：五根琴弦各自偏音，点按「- / +」或滚轮拧动玉轸实时听弦音，五弦同频泛起金波即定弦成琴；</li>
 *   <li><b>制【玉笛】——「度尺开孔」</b>：沿翠玉竹管九宫律吕标尺移动刻刀，亲手凿出 1 吹孔 + 5 指孔，孔距越贴合律吕纯度越高；</li>
 *   <li><b>糊【折扇】——「展骨绘扇」</b>：先沿弧轨一划展开 9 根竹扇骨，再在素白扇面上自由挥毫点染云墨后收扇成器！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class ArtisanCarvingScreen extends Screen {

    private static final int PANEL_W = 324;
    private static final int PANEL_H = 210;

    private static final int[] GUQIN_STRING_SEMIS = {6, 8, 10, 13, 15}; // 宫 商 角 徵 羽
    private static final double[] FLUTE_IDEAL_RATIOS = {0.16, 0.44, 0.54, 0.64, 0.74, 0.84}; // 吹孔 + 五指孔

    private static final int FAN_GRID_W = 28;
    private static final int FAN_GRID_H = 14;

    private final int craftableMask;
    private final int elementMask;
    private final PillGrade maxGrade;

    private ArtisanRecipeType selectedRecipe = ArtisanRecipeType.GUQIN;
    private String selectedElementId = "";

    // 1. 古琴「张丝调轸」状态（每弦偏移 -5..+5 半音，0 为精准共鸣）
    private final int[] stringOffsets = new int[5];

    // 2. 玉笛「度尺开孔」状态（已凿孔归一化坐标）
    private final List<Double> drilledHoles = new ArrayList<>();

    // 3. 折扇「展骨绘扇」状态（0..9 展开扇骨数 + 扇面墨迹网格）
    private int unfoldedRibs = 0;
    private boolean draggingRibs = false;
    private boolean paintingFan = false;
    private final boolean[] fanCanvas = new boolean[FAN_GRID_W * FAN_GRID_H];
    private int fanInkPixels = 0;

    private record HitBox(int x, int y, int w, int h, Runnable action, boolean active, int accent, Text label, boolean enabled) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<HitBox> buttons = new ArrayList<>();
    private int workLeft, workTop, workW, workH;

    public ArtisanCarvingScreen(OpenArtisanDeskPayload payload) {
        super(Text.translatable("screen.aura_recovery.artisan.title"));
        this.craftableMask = payload.craftableMask();
        this.elementMask = payload.elementMask();
        PillGrade[] grades = PillGrade.values();
        this.maxGrade = grades[Math.clamp(payload.maxGradeOrdinal(), 0, grades.length - 1)];

        for (int i = 0; i < ArtisanRecipeType.values().length; i++) {
            if ((this.craftableMask & (1 << i)) != 0) {
                this.selectedRecipe = ArtisanRecipeType.values()[i];
                break;
            }
        }
        if ((this.elementMask & ArtisanManager.PURE_ELEMENT_BIT) == 0) {
            for (SpiritElement el : SpiritElement.FIVE_ELEMENTS) {
                if ((this.elementMask & el.bit()) != 0) {
                    this.selectedElementId = el.id();
                    break;
                }
            }
        }
        resetMinigame();
    }

    public static void open(OpenArtisanDeskPayload payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new ArtisanCarvingScreen(payload)));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private boolean canCraftSelected() {
        return (this.craftableMask & (1 << this.selectedRecipe.ordinal())) != 0;
    }

    private void resetMinigame() {
        Random rng = new Random();
        for (int i = 0; i < 5; i++) {
            int off = 0;
            while (off == 0) {
                off = rng.nextInt(9) - 4; // -4..+4（非0）
            }
            this.stringOffsets[i] = off;
        }
        this.drilledHoles.clear();
        this.unfoldedRibs = 0;
        this.draggingRibs = false;
        this.paintingFan = false;
        Arrays.fill(this.fanCanvas, false);
        this.fanInkPixels = 0;
    }

    private void playUiSound(float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_STONECUTTER_TAKE_RESULT, 0.45F, pitch);
        }
    }

    private void finishCraftWithScore(int rawScore) {
        if (!canCraftSelected()) {
            return;
        }
        int clamped = Math.clamp(rawScore, 20, 100);
        if (ClientPlayNetworking.canSend(CraftArtisanArtifactPayload.ID)) {
            ClientPlayNetworking.send(new CraftArtisanArtifactPayload(
                    this.selectedRecipe.id(), this.selectedElementId, clamped));
        }
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x80000000);
        this.buttons.clear();

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        context.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF0141B1E);
        drawBorder(context, left, top, PANEL_W, PANEL_H, 0xFFD4AF64);
        drawBorder(context, left + 2, top + 2, PANEL_W - 4, PANEL_H - 4, 0x55D4AF64);

        context.drawText(this.textRenderer, this.title, left + 12, top + 9, 0xFFF5E2B8, true);
        Text capText = Text.translatable("screen.aura_recovery.artisan.max_grade",
                Text.translatable(this.maxGrade.translationKey())).withColor(this.maxGrade.color());
        context.drawText(this.textRenderer, capText,
                left + PANEL_W - 12 - this.textRenderer.getWidth(capText), top + 9, this.maxGrade.color(), false);

        // 左栏：器物选择 + 引灵倾向
        int lx = left + 10;
        int ly = top + 27;
        context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.artisan.select_type"), lx, ly, 0xFFB8C8CE, false);
        ly += 12;
        for (ArtisanRecipeType type : ArtisanRecipeType.values()) {
            boolean hasMats = (this.craftableMask & (1 << type.ordinal())) != 0;
            boolean sel = this.selectedRecipe == type;
            HitBox hb = new HitBox(lx, ly, 102, 19, () -> {
                if (this.selectedRecipe != type) {
                    this.selectedRecipe = type;
                    resetMinigame();
                    playUiSound(1.1F);
                }
            }, sel, type.accentColor(), Text.translatable(type.translationKey()), true);
            this.buttons.add(hb);
            renderButton(context, hb, mouseX, mouseY, hasMats);
            ly += 22;
        }

        ly += 4;
        context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.artisan.select_element"), lx, ly, 0xFFB8C8CE, false);
        ly += 12;
        int ex = lx;
        boolean hasPure = (this.elementMask & ArtisanManager.PURE_ELEMENT_BIT) != 0;
        HitBox pureBtn = new HitBox(ex, ly, 24, 15, () -> this.selectedElementId = "",
                this.selectedElementId.isEmpty(), 0xFFC8F0EA, Text.translatable("screen.aura_recovery.artisan.pure_short"),
                hasPure || this.elementMask != 0);
        this.buttons.add(pureBtn);
        renderButton(context, pureBtn, mouseX, mouseY, hasPure);
        ex += 26;
        for (SpiritElement el : SpiritElement.FIVE_ELEMENTS) {
            boolean owned = (this.elementMask & el.bit()) != 0;
            HitBox elBtn = new HitBox(ex, ly, 15, 15, () -> this.selectedElementId = el.id(),
                    el.id().equals(this.selectedElementId), 0xFF000000 | el.color(), Text.literal(el.glyph()), owned);
            this.buttons.add(elBtn);
            renderButton(context, elBtn, mouseX, mouseY, owned);
            ex += 16;
        }

        // 左栏底部材料说明
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.artisan.cost_short." + this.selectedRecipe.id()),
                lx, top + PANEL_H - 22, canCraftSelected() ? 0xFFA4DEC0 : 0xFFE08878, false);

        // 右栏：专属「一器一艺」手作工作台
        this.workLeft = left + 120;
        this.workTop = top + 26;
        this.workW = PANEL_W - 130;
        this.workH = PANEL_H - 36;
        context.fill(workLeft, workTop, workLeft + workW, workTop + workH, 0xCC0D1215);
        drawBorder(context, workLeft, workTop, workW, workH, 0x778A7448);

        switch (this.selectedRecipe) {
            case GUQIN -> renderGuqinTuning(context, mouseX, mouseY);
            case JADE_FLUTE -> renderFluteDrilling(context, mouseX, mouseY);
            case SPIRIT_FAN -> renderFanAssembly(context, mouseX, mouseY);
        }
    }

    // ==================== 1. 古琴：张丝调轸（五弦听音校轸） ====================
    private void renderGuqinTuning(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.artisan.guqin_header"),
                workLeft + 8, workTop + 6, 0xFFF2D694, false);

        // 紫檀琴板底色
        int boardX = workLeft + 8;
        int boardY = workTop + 22;
        int boardW = workW - 16;
        int boardH = 112;
        context.fill(boardX, boardY, boardX + boardW, boardY + boardH, 0xFF341E14);
        drawBorder(context, boardX, boardY, boardW, boardH, 0xFF8C6238);
        // 岳山
        context.fill(boardX + boardW - 34, boardY + 2, boardX + boardW - 30, boardY + boardH - 2, 0xFF5C3420);

        String[] sNames = {"宫", "商", "角", "徵", "羽"};
        int totalDiff = 0;
        for (int i = 0; i < 5; i++) {
            int sy = boardY + 12 + i * 20;
            int off = this.stringOffsets[i];
            totalDiff += Math.abs(off);
            boolean inTune = off == 0;
            boolean close = Math.abs(off) == 1;

            context.drawText(this.textRenderer, sNames[i], boardX + 5, sy - 3,
                    inTune ? 0xFFFFE07D : 0xFFD8C8B0, false);

            // 弦线与张力波纹指示：inTune 金色平直亮弦，偏低松弛，偏高紧绷偏色
            int sx0 = boardX + 20;
            int sx1 = boardX + boardW - 34;
            int sCol = inTune ? 0xFFFFD86B : (close ? 0xFF7CE8C8 : 0xFFC8A07A);
            context.fill(sx0, sy, sx1, sy + 1, 0x66FFFFFF);
            int midX = (sx0 + sx1) / 2;
            int indicatorX = midX + off * 9;
            context.fill(midX - 2, sy - 3, midX + 2, sy + 4, 0x55FFD86B); // 中心标准徽位
            context.fill(indicatorX - 2, sy - 2, indicatorX + 2, sy + 3, sCol);

            // 琴轸微调按钮 [-] [+] 与试听
            final int idx = i;
            HitBox minus = new HitBox(boardX + boardW - 28, sy - 6, 12, 12, () -> adjustString(idx, -1),
                    false, 0xFFD4AF64, Text.literal("-"), canCraftSelected());
            HitBox plus = new HitBox(boardX + boardW - 14, sy - 6, 12, 12, () -> adjustString(idx, 1),
                    false, 0xFFD4AF64, Text.literal("+"), canCraftSelected());
            this.buttons.add(minus);
            this.buttons.add(plus);
            renderButton(context, minus, mouseX, mouseY, canCraftSelected());
            renderButton(context, plus, mouseX, mouseY, canCraftSelected());
        }

        int estScore = Math.max(35, 100 - totalDiff * 8);
        boolean ready = canCraftSelected() && totalDiff <= 2;
        Text btnTxt = !canCraftSelected()
                ? Text.translatable("screen.aura_recovery.artisan.lack_mats_btn")
                : (totalDiff == 0
                        ? Text.translatable("screen.aura_recovery.artisan.guqin_finish_perfect")
                        : Text.translatable("screen.aura_recovery.artisan.guqin_finish_tune", totalDiff));
        HitBox finishBtn = new HitBox(workLeft + 22, workTop + workH - 28, workW - 44, 20,
                () -> finishCraftWithScore(estScore), totalDiff == 0, 0xFFE2AE3B, btnTxt, ready);
        this.buttons.add(finishBtn);
        renderButton(context, finishBtn, mouseX, mouseY, ready);
    }

    private void adjustString(int idx, int delta) {
        this.stringOffsets[idx] = MathHelper.clamp(this.stringOffsets[idx] + delta, -5, 5);
        AcousticInstrumentSoundPlayer.playLocalPreview(false, GUQIN_STRING_SEMIS[idx] + this.stringOffsets[idx]);
    }

    // ==================== 2. 玉笛：度尺开孔（律吕六孔定位） ====================
    private void renderFluteDrilling(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.artisan.flute_header", this.drilledHoles.size(), 6),
                workLeft + 8, workTop + 6, 0xFF8CE8CE, false);

        int tubeX = workLeft + 14;
        int tubeY = workTop + 64;
        int tubeW = workW - 28;
        int tubeH = 22;

        // 翠玉笛管立体色带与竹节
        context.fill(tubeX, tubeY, tubeX + tubeW, tubeY + tubeH, 0xFF3E8C76);
        context.fill(tubeX, tubeY + 3, tubeX + tubeW, tubeY + 9, 0xFF7BE2C2);
        drawBorder(context, tubeX, tubeY, tubeW, tubeH, 0xFFACEEE0);
        context.fill(tubeX + 12, tubeY - 2, tubeX + 15, tubeY + tubeH + 2, 0xFFD4AF64);
        context.fill(tubeX + tubeW - 15, tubeY - 2, tubeX + tubeW - 12, tubeY + tubeH + 2, 0xFFD4AF64);

        // 九宫律吕黄金刻度参考线（在竹管上方标出轻柔刻度）
        for (int i = 0; i < FLUTE_IDEAL_RATIOS.length; i++) {
            int gx = tubeX + (int) Math.round(tubeW * FLUTE_IDEAL_RATIOS[i]);
            boolean nextTarget = i == this.drilledHoles.size();
            context.fill(gx, tubeY - 12, gx + 1, tubeY - 2, nextTarget ? 0xFFFFD86B : 0x669EB8B4);
            if (nextTarget) {
                context.fill(gx - 2, tubeY - 15, gx + 3, tubeY - 12, 0xFFFFD86B);
            }
        }

        // 已凿出的音孔
        for (double r : this.drilledHoles) {
            int hx = tubeX + (int) Math.round(tubeW * r);
            context.fill(hx - 3, tubeY + 7, hx + 3, tubeY + 15, 0xFF142822);
            drawBorder(context, hx - 3, tubeY + 7, 6, 8, 0xFFD8F8EC);
        }

        // 鼠标悬停在竹管上时显示凿刀准星
        if (canCraftSelected() && this.drilledHoles.size() < 6
                && mouseX >= tubeX + 6 && mouseX <= tubeX + tubeW - 6
                && mouseY >= tubeY - 12 && mouseY <= tubeY + tubeH + 12) {
            context.fill(mouseX, tubeY - 6, mouseX + 1, tubeY + tubeH + 6, 0xCCFFE082);
        }

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.artisan.flute_hint"),
                workLeft + 10, workTop + 104, 0xFF9FB4BC, false);

        if (!this.drilledHoles.isEmpty() && this.drilledHoles.size() < 6) {
            HitBox resetBtn = new HitBox(workLeft + 46, workTop + workH - 28, workW - 92, 18,
                    this::resetMinigame, false, 0xFF8FA4AC,
                    Text.translatable("screen.aura_recovery.artisan.reset_blank"), true);
            this.buttons.add(resetBtn);
            renderButton(context, resetBtn, mouseX, mouseY, true);
        }
    }

    private void tryDrillFluteAt(double mx, double my) {
        if (!canCraftSelected() || this.drilledHoles.size() >= 6) {
            return;
        }
        int tubeX = workLeft + 14;
        int tubeY = workTop + 64;
        int tubeW = workW - 28;
        int tubeH = 22;
        if (mx < tubeX + 6 || mx > tubeX + tubeW - 6 || my < tubeY - 12 || my > tubeY + tubeH + 12) {
            return;
        }
        double ratio = MathHelper.clamp((mx - tubeX) / tubeW, 0.05, 0.95);
        int idx = this.drilledHoles.size();
        this.drilledHoles.add(ratio);

        int[] scalePreview = {6, 8, 10, 13, 15, 18};
        double err = Math.abs(ratio - FLUTE_IDEAL_RATIOS[idx]);
        int detune = err < 0.03 ? 0 : (ratio > FLUTE_IDEAL_RATIOS[idx] ? 1 : -1);
        AcousticInstrumentSoundPlayer.playLocalPreview(true, scalePreview[idx] + detune);

        if (this.drilledHoles.size() >= 6) {
            double totalErr = 0.0;
            for (int i = 0; i < 6; i++) {
                totalErr += Math.abs(this.drilledHoles.get(i) - FLUTE_IDEAL_RATIOS[i]);
            }
            int score = Math.clamp((int) Math.round(100.0 - totalErr * 155.0), 32, 100);
            finishCraftWithScore(score);
        }
    }

    // ==================== 3. 折扇：展骨绘扇（滑掠展骨 + 扇面挥毫） ====================
    private void renderFanAssembly(DrawContext context, int mouseX, int mouseY) {
        boolean ribsDone = this.unfoldedRibs >= 9;
        context.drawText(this.textRenderer,
                Text.translatable(ribsDone
                        ? "screen.aura_recovery.artisan.fan_header_paint"
                        : "screen.aura_recovery.artisan.fan_header_ribs", this.unfoldedRibs, 9),
                workLeft + 8, workTop + 6, 0xFF9ED8FF, false);

        int areaX = workLeft + 14;
        int areaY = workTop + 24;
        int areaW = workW - 28;

        if (!ribsDone) {
            // 第一步：拖拽滑过扇弧展开 9 根竹扇骨
            int pivotX = areaX + areaW / 2;
            int pivotY = areaY + 98;
            for (int i = 0; i < 9; i++) {
                double ang = Math.toRadians(-150.0 + i * 15.0);
                int tipX = pivotX + (int) Math.round(Math.cos(ang) * 72);
                int tipY = pivotY + (int) Math.round(Math.sin(ang) * 72);
                boolean open = i < this.unfoldedRibs;
                drawLine(context, pivotX, pivotY, tipX, tipY, open ? 0xFFD8AF6E : 0x44506068);
            }
            context.fill(pivotX - 3, pivotY - 3, pivotX + 4, pivotY + 4, 0xFFE2B857);
            context.drawText(this.textRenderer,
                    Text.translatable("screen.aura_recovery.artisan.fan_drag_hint"),
                    workLeft + 12, workTop + 132, 0xFFA8BCC4, false);
        } else {
            // 第二步：展开素白扇面画布（28×14 像素格），自由挥毫题画云墨/朱砂
            int cell = 5;
            int canvasW = FAN_GRID_W * cell;
            int canvasH = FAN_GRID_H * cell;
            int cx0 = workLeft + (workW - canvasW) / 2;
            int cy0 = workTop + 28;

            for (int gy = 0; gy < FAN_GRID_H; gy++) {
                for (int gx = 0; gx < FAN_GRID_W; gx++) {
                    if (!isInsideFanMask(gx, gy)) {
                        continue;
                    }
                    int px = cx0 + gx * cell;
                    int py = cy0 + gy * cell;
                    boolean inked = this.fanCanvas[gy * FAN_GRID_W + gx];
                    int paperCol = ((gx / 3) % 2 == 0) ? 0xFFF4ECDA : 0xFFE8DEC8;
                    context.fill(px, py, px + cell, py + cell, inked ? 0xFFB83228 : paperCol);
                }
            }

            boolean enoughInk = canCraftSelected() && this.fanInkPixels >= 8;
            int score = Math.min(100, 62 + Math.min(38, this.fanInkPixels));
            Text btnLabel = enoughInk
                    ? Text.translatable("screen.aura_recovery.artisan.fan_finish")
                    : Text.translatable("screen.aura_recovery.artisan.fan_need_ink", Math.max(0, 8 - this.fanInkPixels));
            HitBox finishFan = new HitBox(workLeft + 24, workTop + workH - 28, workW - 48, 20,
                    () -> finishCraftWithScore(score), enoughInk, 0xFF9ED8FF, btnLabel, enoughInk);
            this.buttons.add(finishFan);
            renderButton(context, finishFan, mouseX, mouseY, enoughInk);
        }
    }

    private static boolean isInsideFanMask(int gx, int gy) {
        double dx = (gx - (FAN_GRID_W - 1) / 2.0) / (FAN_GRID_W / 2.0);
        double dy = (FAN_GRID_H - gy) / (double) FAN_GRID_H;
        double r = Math.hypot(dx * 1.05, dy * 0.95);
        return r >= 0.28 && r <= 1.04;
    }

    private void paintFanAt(double mx, double my) {
        int cell = 5;
        int canvasW = FAN_GRID_W * cell;
        int cx0 = workLeft + (workW - canvasW) / 2;
        int cy0 = workTop + 28;
        int gx = (int) Math.floor((mx - cx0) / cell);
        int gy = (int) Math.floor((my - cy0) / cell);
        if (gx >= 0 && gx < FAN_GRID_W && gy >= 0 && gy < FAN_GRID_H && isInsideFanMask(gx, gy)) {
            int idx = gy * FAN_GRID_W + gx;
            if (!this.fanCanvas[idx]) {
                this.fanCanvas[idx] = true;
                this.fanInkPixels++;
            }
        }
    }

    private void updateRibSweep(double mx, double my) {
        if (!canCraftSelected() || this.unfoldedRibs >= 9) {
            return;
        }
        int areaW = workW - 28;
        double progress = MathHelper.clamp((mx - (workLeft + 14)) / areaW, 0.0, 1.0);
        int targetRib = Math.min(9, (int) Math.ceil(progress * 9.0));
        if (targetRib > this.unfoldedRibs) {
            this.unfoldedRibs = targetRib;
            playUiSound(0.95F + this.unfoldedRibs * 0.05F);
        }
    }

    private void renderButton(DrawContext context, HitBox hb, int mouseX, int mouseY, boolean available) {
        boolean hovered = hb.enabled() && hb.contains(mouseX, mouseY);
        int bg = !available ? 0x881A1E22 : (hb.active() ? 0xCC2C3E44 : (hovered ? 0xCC243238 : 0xAA182226));
        int border = hb.active() ? hb.accent() : (hovered ? 0xFFD8C28A : 0xFF4A5A60);
        context.fill(hb.x(), hb.y(), hb.x() + hb.w(), hb.y() + hb.h(), bg);
        drawBorder(context, hb.x(), hb.y(), hb.w(), hb.h(), border);
        int txtCol = available ? (hb.active() ? hb.accent() : 0xFFE6EEF0) : 0xFF6E7A80;
        int tx = hb.x() + (hb.w() - this.textRenderer.getWidth(hb.label())) / 2;
        int ty = hb.y() + (hb.h() - 8) / 2;
        context.drawText(this.textRenderer, hb.label(), tx, ty, txtCol, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (HitBox btn : this.buttons) {
                if (btn.enabled() && btn.contains(click.x(), click.y())) {
                    btn.action().run();
                    return true;
                }
            }
            if (this.selectedRecipe == ArtisanRecipeType.JADE_FLUTE) {
                tryDrillFluteAt(click.x(), click.y());
                return true;
            }
            if (this.selectedRecipe == ArtisanRecipeType.SPIRIT_FAN && canCraftSelected()) {
                if (this.unfoldedRibs < 9) {
                    this.draggingRibs = true;
                    updateRibSweep(click.x(), click.y());
                } else {
                    this.paintingFan = true;
                    paintFanAt(click.x(), click.y());
                }
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.selectedRecipe == ArtisanRecipeType.SPIRIT_FAN) {
            if (this.draggingRibs && this.unfoldedRibs < 9) {
                updateRibSweep(click.x(), click.y());
                return true;
            }
            if (this.paintingFan && this.unfoldedRibs >= 9) {
                paintFanAt(click.x(), click.y());
                return true;
            }
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.draggingRibs = false;
        this.paintingFan = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.selectedRecipe == ArtisanRecipeType.GUQIN && canCraftSelected() && verticalAmount != 0) {
            int boardY = workTop + 22;
            for (int i = 0; i < 5; i++) {
                int sy = boardY + 12 + i * 20;
                if (mouseX >= workLeft + 8 && mouseX <= workLeft + workW - 8 && Math.abs(mouseY - sy) <= 9) {
                    adjustString(i, verticalAmount > 0 ? 1 : -1);
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private static void drawLine(DrawContext context, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            context.fill(x0, y0, x0 + 2, y0 + 2, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps;
            int y = y0 + (y1 - y0) * i / steps;
            context.fill(x, y, x + 2, y + 2, color);
        }
    }

    private static void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }
}
