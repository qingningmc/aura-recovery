package com.qingning.aura_recovery.tea.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.network.CraftWhiskedTeaPayload;
import com.qingning.aura_recovery.tea.TeaBowlStyle;
import com.qingning.aura_recovery.tea.TeaVariety;
import com.qingning.aura_recovery.tea.WhiskedTeaData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * 「点茶 · 茶百戏」沉浸式俯视茶案交互界面（非方框化艺术构图）：
 * <ul>
 *   <li>左侧宣纸茶谱：备茶阶段择建盏与茶末，作画阶段化为茶膏/描金调色盘与笔触工具；</li>
 *   <li>右侧俯视圆盏大特写：一注汤调膏、二茶筅击拂起雪沫、三完全自由手绘茶百戏（无模板限制！）；</li>
 *   <li>落款成茶后既可品茗消药力淤积，亦可潜行置于案头实时展示你亲笔绘制的 3D 茶百戏。</li>
 * </ul>
 */
public class TeaWhiskScreen extends Screen {

    private static final Identifier BG_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/tea_desk_bg.png");
    private static final int CANVAS_W = 440;
    private static final int CANVAS_H = 276;

    /** 俯视圆形建盏在 440×276 艺术底图中的中心与半径。 */
    private static final int BOWL_CX_OFF = 304;
    private static final int BOWL_CY_OFF = 136;
    private static final int BOWL_INNER_R = 80;

    /** 16×16 圆形茶百戏自由画布（16 × 9 = 144px，圆半径 72px 稳嵌于内径 80px 的雪沫之中）。 */
    private static final int ART_N = WhiskedTeaData.ART_SIZE;
    private static final int CELL_PX = 9;
    private static final int ART_PX = ART_N * CELL_PX; // 144

    private enum Stage {
        POUR_WATER,
        WHISK_FOAM,
        DRAW_ART,
        DONE
    }

    private record HitBox(int x, int y, int w, int h, Runnable action, boolean active,
                          int accent, String label, boolean enabled, int swatchRgb, boolean primarySeal) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static class FoamDrop {
        float x, y, vx, vy, life, maxLife;
        int rgb;

        FoamDrop(float x, float y, float vx, float vy, float life, int rgb) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.maxLife = life;
            this.rgb = rgb;
        }
    }

    private final List<HitBox> buttons = new ArrayList<>();
    private final List<FoamDrop> particles = new ArrayList<>();
    private final Random rng = new Random();

    private TeaBowlStyle selectedBowl = TeaBowlStyle.BLACK;
    private TeaVariety selectedTea = TeaVariety.BAMBOO_DEW;
    private Stage stage = Stage.POUR_WATER;

    // 阶段一：注汤调膏
    private boolean pouring = false;
    private float waterLevel = 0.0F; // 0..1，最佳区间 0.56..0.82
    private float pourPrecision = 1.0F;

    // 阶段二：茶筅击拂
    private float foamProgress = 0.0F; // 0..1
    private float swirlAngle = 0.0F;
    private double lastWhiskX = -1.0;
    private double lastWhiskY = -1.0;
    private int whiskTicks = 0;

    // 阶段三：茶百戏（完全自由手绘）
    private final int[] artCanvas = new int[WhiskedTeaData.ART_LEN];
    private final Deque<int[]> undoStack = new ArrayDeque<>();
    private int selectedColor = 1; // 默认茶膏褐
    private int brushRadius = 0; // 0 = 细毫 1×1，1 = 中锋 2×2
    private boolean drawing = false;
    private boolean erasing = false;
    private int lastPaintGx = -1;
    private int lastPaintGz = -1;

    private int craftedQuality = 2;
    private int soundCooldown = 0;

    public TeaWhiskScreen() {
        super(Text.literal("点茶 · 茶百戏"));
        for (TeaBowlStyle b : TeaBowlStyle.values()) {
            if (countItem(b.emptyBowlItem()) > 0) {
                this.selectedBowl = b;
                break;
            }
        }
        for (TeaVariety t : TeaVariety.values()) {
            if (countItem(t.powderItem()) > 0) {
                this.selectedTea = t;
                break;
            }
        }
        resetSession();
    }

    public static void open() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new TeaWhiskScreen()));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int ox() {
        return (this.width - CANVAS_W) / 2;
    }

    private int oy() {
        return (this.height - CANVAS_H) / 2;
    }

    private int bowlCx() {
        return ox() + BOWL_CX_OFF;
    }

    private int bowlCy() {
        return oy() + BOWL_CY_OFF;
    }

    private int artLeft() {
        return bowlCx() - ART_PX / 2;
    }

    private int artTop() {
        return bowlCy() - ART_PX / 2;
    }

    private void resetSession() {
        this.stage = Stage.POUR_WATER;
        this.pouring = false;
        this.waterLevel = 0.0F;
        this.pourPrecision = 1.0F;
        this.foamProgress = 0.0F;
        this.swirlAngle = 0.0F;
        this.lastWhiskX = -1.0;
        this.lastWhiskY = -1.0;
        this.whiskTicks = 0;
        Arrays.fill(this.artCanvas, 0);
        this.undoStack.clear();
        this.drawing = false;
        this.erasing = false;
        this.lastPaintGx = -1;
        this.lastPaintGz = -1;
        this.particles.clear();
    }

    private int countItem(Item item) {
        MinecraftClient mc = MinecraftClient.getInstance();
        PlayerEntity player = mc.player;
        if (player == null) {
            return 0;
        }
        if (player.isCreative()) {
            return 99;
        }
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private boolean hasMaterials() {
        return countItem(this.selectedBowl.emptyBowlItem()) > 0
                && countItem(this.selectedTea.powderItem()) > 0;
    }

    private int evaluateQuality() {
        float score = this.pourPrecision * 0.55F
                + (this.selectedBowl == TeaBowlStyle.YOBEN ? 0.30F : (this.selectedBowl == TeaBowlStyle.HARE_FUR ? 0.18F : 0.08F))
                + (this.whiskTicks <= 130 ? 0.25F : 0.12F);
        if (score >= 0.85F) return 3;
        if (score >= 0.52F) return 2;
        return 1;
    }

    private String encodeArt() {
        StringBuilder sb = new StringBuilder(WhiskedTeaData.ART_LEN);
        for (int v : this.artCanvas) {
            sb.append((char) ('0' + Math.clamp(v, 0, WhiskedTeaData.PALETTE_RGB.length - 1)));
        }
        return sb.toString();
    }

    private void pushUndoSnapshot() {
        if (this.undoStack.size() >= 24) {
            this.undoStack.removeLast();
        }
        this.undoStack.push(Arrays.copyOf(this.artCanvas, this.artCanvas.length));
    }

    private void rebuildButtons() {
        this.buttons.clear();
        int ox = ox();
        int oy = oy();
        int lx = ox + 22;

        if (this.stage == Stage.POUR_WATER || this.stage == Stage.WHISK_FOAM) {
            // 择建盏（3款）
            TeaBowlStyle[] bowls = TeaBowlStyle.values();
            for (int i = 0; i < bowls.length; i++) {
                TeaBowlStyle b = bowls[i];
                int cnt = countItem(b.emptyBowlItem());
                String label = b.displayName() + " · " + (cnt >= 99 ? "∞" : cnt);
                this.buttons.add(new HitBox(lx, oy + 50 + i * 21, 134, 18, () -> {
                    if (this.selectedBowl != b) {
                        this.selectedBowl = b;
                        resetSession();
                        playClick();
                    }
                }, this.selectedBowl == b, b.highlightColor(), label, true, b.rimColor() & 0xFFFFFF, false));
            }

            // 选茶末（4味九州茶末）
            TeaVariety[] teas = TeaVariety.values();
            for (int i = 0; i < teas.length; i++) {
                TeaVariety t = teas[i];
                int cnt = countItem(t.powderItem());
                String label = t.displayName() + " · " + (cnt >= 99 ? "∞" : cnt);
                this.buttons.add(new HitBox(lx, oy + 128 + i * 21, 134, 18, () -> {
                    if (this.selectedTea != t) {
                        this.selectedTea = t;
                        resetSession();
                        playClick();
                    }
                }, this.selectedTea == t, 0xFF000000 | t.soupColor(), label, true, t.soupColor(), false));
            }
        } else {
            // 茶百戏自由手绘阶段：左侧宣纸折页化为 6 色茶膏调色盘 + 笔触工具
            for (int i = 0; i < WhiskedTeaData.PALETTE_RGB.length; i++) {
                final int idx = i;
                int col = i % 2;
                int row = i / 2;
                int rgb = WhiskedTeaData.PALETTE_RGB[i];
                this.buttons.add(new HitBox(lx + col * 68, oy + 52 + row * 24, 64, 20, () -> {
                    this.selectedColor = idx;
                    playClick();
                }, this.selectedColor == idx, 0xFF000000 | rgb, WhiskedTeaData.PALETTE_NAMES[i],
                        this.stage == Stage.DRAW_ART, rgb, false));
            }

            // 笔锋粗细切换
            this.buttons.add(new HitBox(lx, oy + 136, 64, 19, () -> {
                this.brushRadius = 0;
                playClick();
            }, this.brushRadius == 0, 0xFFB8863B, "细毫", this.stage == Stage.DRAW_ART, -1, false));
            this.buttons.add(new HitBox(lx + 68, oy + 136, 64, 19, () -> {
                this.brushRadius = 1;
                playClick();
            }, this.brushRadius == 1, 0xFFB8863B, "中锋", this.stage == Stage.DRAW_ART, -1, false));

            // 撤销 & 清空沫面
            this.buttons.add(new HitBox(lx, oy + 162, 64, 19, () -> {
                if (!this.undoStack.isEmpty()) {
                    int[] prev = this.undoStack.pop();
                    System.arraycopy(prev, 0, this.artCanvas, 0, this.artCanvas.length);
                    playClick();
                }
            }, false, 0xFF8C7456, "撤销", this.stage == Stage.DRAW_ART && !this.undoStack.isEmpty(), -1, false));

            this.buttons.add(new HitBox(lx + 68, oy + 162, 64, 19, () -> {
                pushUndoSnapshot();
                Arrays.fill(this.artCanvas, 0);
                playClick();
            }, false, 0xFF8C7456, "清沫", this.stage == Stage.DRAW_ART, -1, false));
        }

        // 右下方案头印章操作按钮
        int bx = ox + 228;
        int by = oy + 244;
        if (this.stage == Stage.DRAW_ART) {
            boolean ok = hasMaterials();
            this.buttons.add(new HitBox(bx, by, 106, 21, () -> {
                if (hasMaterials()) {
                    this.craftedQuality = evaluateQuality();
                    this.stage = Stage.DONE;
                    ClientPlayNetworking.send(new CraftWhiskedTeaPayload(
                            this.selectedBowl.id(),
                            this.selectedTea.id(),
                            this.craftedQuality,
                            encodeArt()
                    ));
                    playChime();
                    spawnBurst(bowlCx(), bowlCy(), 22, this.selectedTea.foamTintColor());
                }
            }, true, 0xFFC23B2B, ok ? "落款成茶" : "缺少盏或茶末", ok, -1, true));
        } else if (this.stage == Stage.DONE) {
            this.buttons.add(new HitBox(bx, by, 106, 21, () -> {
                resetSession();
                playClick();
            }, true, 0xFF287A6A, "再点一盏", true, -1, true));
        }
        this.buttons.add(new HitBox(bx + 112, by, 44, 21, () -> {
            resetSession();
            playClick();
        }, false, 0xFF8C7456, "重来", true, -1, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.soundCooldown > 0) {
            this.soundCooldown--;
        }
        if (this.stage == Stage.POUR_WATER && this.pouring) {
            this.waterLevel = Math.min(1.0F, this.waterLevel + 0.022F);
            spawnBurst(bowlCx() + (this.rng.nextFloat() - 0.5F) * 14.0F,
                    bowlCy() + (this.rng.nextFloat() - 0.5F) * 14.0F,
                    1, 0xDCEFF8);
            if (this.soundCooldown <= 0) {
                playSound(SoundEvents.ITEM_BUCKET_EMPTY, 0.25F, 1.35F + this.waterLevel * 0.35F);
                this.soundCooldown = 6;
            }
            if (this.waterLevel >= 1.0F) {
                finishPouring();
            }
        }
        if (this.stage == Stage.WHISK_FOAM) {
            this.whiskTicks++;
            this.swirlAngle += 0.04F;
        }
        Iterator<FoamDrop> it = this.particles.iterator();
        while (it.hasNext()) {
            FoamDrop p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vy -= 0.02F;
            p.life -= 1.0F;
            if (p.life <= 0) {
                it.remove();
            }
        }
    }

    private void finishPouring() {
        this.pouring = false;
        if (this.waterLevel < 0.20F) {
            return;
        }
        // 最佳注汤区间：0.56..0.82
        if (this.waterLevel >= 0.56F && this.waterLevel <= 0.82F) {
            this.pourPrecision = 1.0F;
        } else {
            float dist = this.waterLevel < 0.56F ? (0.56F - this.waterLevel) : (this.waterLevel - 0.82F);
            this.pourPrecision = Math.max(0.25F, 1.0F - dist * 2.1F);
        }
        this.stage = Stage.WHISK_FOAM;
        this.whiskTicks = 0;
        playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.35F, 1.25F);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        rebuildButtons();

        int ox = ox();
        int oy = oy();

        // 柔和暖暗半透明背景幕布
        context.fill(0, 0, this.width, this.height, 0x7A100D0B);

        // 非方框化定制俯视茶案艺术底图
        context.drawTexture(RenderPipelines.GUI_TEXTURED, BG_TEX,
                ox, oy, 0.0F, 0.0F,
                CANVAS_W, CANVAS_H, CANVAS_W, CANVAS_H);

        // 左侧宣纸折页内容
        context.drawText(this.textRenderer, "点茶 · 茶百戏", ox + 22, oy + 18, XianxiaUiTheme.INK_TITLE, false);
        if (this.stage == Stage.POUR_WATER || this.stage == Stage.WHISK_FOAM) {
            context.drawText(this.textRenderer, "一、择建盏", ox + 22, oy + 38, XianxiaUiTheme.INK_MUTED, false);
            context.drawText(this.textRenderer, "二、选茶末", ox + 22, oy + 116, XianxiaUiTheme.INK_MUTED, false);
            context.drawText(this.textRenderer, this.selectedTea.effectDesc(), ox + 22, oy + 218, XianxiaUiTheme.INK_JADE, false);
            if (!hasMaterials()) {
                context.drawText(this.textRenderer, "行囊尚缺所选建盏或茶末", ox + 22, oy + 234, XianxiaUiTheme.INK_CINNABAR, false);
            } else {
                context.drawText(this.textRenderer, "成盏后可品茗亦可置案观赏", ox + 22, oy + 234, XianxiaUiTheme.INK_MUTED, false);
            }
        } else {
            context.drawText(this.textRenderer, "一、茶膏颜料（自由手绘）", ox + 22, oy + 38, XianxiaUiTheme.INK_MUTED, false);
            context.drawText(this.textRenderer, "二、笔锋与修整", ox + 22, oy + 124, XianxiaUiTheme.INK_MUTED, false);
            context.drawText(this.textRenderer, "左键落笔 · 右键雪沫擦除", ox + 22, oy + 194, XianxiaUiTheme.INK_JADE, false);
            context.drawText(this.textRenderer, "无模板限制，任凭挥毫丹青", ox + 22, oy + 209, XianxiaUiTheme.INK_MUTED, false);
            context.drawText(this.textRenderer, this.selectedBowl.displayName() + " · " + this.selectedTea.displayName(),
                    ox + 22, oy + 228, XianxiaUiTheme.INK_TITLE, false);
        }

        // 右上方工序飘带指引
        String stepHint = switch (this.stage) {
            case POUR_WATER -> this.pouring
                    ? String.format("一、注汤调膏：松手停水（最佳 56%%~82%%，当前 %d%%）", Math.round(this.waterLevel * 100))
                    : "一、注汤调膏：在建盏内按住左键注汤，达金线处松手";
            case WHISK_FOAM -> String.format("二、茶筅击拂：在盏中快速划圈击拂起沫（%d%%）", Math.round(this.foamProgress * 100));
            case DRAW_ART -> "三、茶百戏：于雪沫之上自由手绘丹青，毕后点「落款成茶」";
            case DONE -> "点茶既成 · 「" + qualityLabel(this.craftedQuality) + "」已入行囊（潜行右键可置案！）";
        };
        int hw = this.textRenderer.getWidth(stepHint);
        context.drawTextWithShadow(this.textRenderer, stepHint, bowlCx() - hw / 2, oy + 12, 0xFFF7E7C6);

        // 绘制右侧圆形建盏（动态匹配乌金/兔毫/曜变釉色）+ 茶汤 / 雪沫 / 自由手绘画布
        renderJianzhanBowl(context);

        // 阶段一：右侧建盏旁竖向注汤水位尺
        if (this.stage == Stage.POUR_WATER) {
            renderPourGauge(context, ox + 408, oy + 62, 12, 148);
        }

        // 渲染飞溅水珠/雪沫粒子
        for (FoamDrop p : this.particles) {
            int alpha = Math.clamp((int) ((p.life / p.maxLife) * 215), 16, 215);
            int px = Math.round(p.x);
            int py = Math.round(p.y);
            context.fill(px, py, px + 2, py + 2, (alpha << 24) | (p.rgb & 0xFFFFFF));
        }

        // 落款成茶后的朱砂品相印章
        if (this.stage == Stage.DONE) {
            int sx = ox + 382;
            int sy = oy + 196;
            context.fill(sx, sy, sx + 30, sy + 30, 0xDDAC2B24);
            XianxiaUiTheme.drawBorder(context, sx + 2, sy + 2, 26, 26, 0xDDF7E3D4);
            String q = qualityLabel(this.craftedQuality);
            int qw = this.textRenderer.getWidth(q);
            context.drawText(this.textRenderer, q, sx + (30 - qw) / 2, sy + 11, 0xFFFFEFE0, false);
        }

        // 绘制所有签条与印章按钮
        for (HitBox btn : this.buttons) {
            boolean hovered = btn.enabled() && btn.contains(mouseX, mouseY);
            if (btn.primarySeal()) {
                int bg = !btn.enabled() ? 0x9940352E : (btn.active() ? 0xEEB5362A : (hovered ? 0xDD6C543E : 0xCC4C3B2E));
                int border = btn.active() ? 0xFFF2D08A : 0xCCAA906E;
                context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bg);
                XianxiaUiTheme.drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), border);
                int tw = this.textRenderer.getWidth(btn.label());
                context.drawTextWithShadow(this.textRenderer, btn.label(),
                        btn.x() + (btn.w() - tw) / 2, btn.y() + 6, btn.enabled() ? 0xFFFFF4DC : 0xFFA4988E);
            } else {
                int bg = btn.active() ? 0x55C89E54 : (hovered ? 0x33A88856 : 0x18886E4A);
                int border = btn.active() ? btn.accent() : (hovered ? 0xAA9A7C52 : 0x558B704D);
                context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bg);
                XianxiaUiTheme.drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), border);
                int textX = btn.x() + 6;
                if (btn.swatchRgb() >= 0) {
                    context.fill(btn.x() + 5, btn.y() + 5, btn.x() + 13, btn.y() + 13, 0xFF000000 | btn.swatchRgb());
                    XianxiaUiTheme.drawBorder(context, btn.x() + 4, btn.y() + 4, 10, 10, 0xAA6A5238);
                    textX = btn.x() + 17;
                }
                int textCol = btn.active() ? XianxiaUiTheme.INK_TITLE : XianxiaUiTheme.INK_TEXT;
                context.drawText(this.textRenderer, btn.label(), textX, btn.y() + 5, textCol, false);
            }
        }

        // 盏内随鼠标移动的迷你雅器光标（茶筅 / 茶百戏画针）
        if (isInsideBowl(mouseX, mouseY)) {
            if (this.stage == Stage.WHISK_FOAM) {
                // 迷你青竹茶筅
                context.fill(mouseX - 5, mouseY - 4, mouseX + 5, mouseY + 4, 0xEED8C38A);
                XianxiaUiTheme.drawBorder(context, mouseX - 6, mouseY - 5, 12, 10, 0xEE8B7342);
                context.fill(mouseX - 2, mouseY - 13, mouseX + 2, mouseY - 5, 0xEE5E864E);
            } else if (this.stage == Stage.DRAW_ART) {
                int tipRgb = WhiskedTeaData.paletteRgb(this.selectedColor);
                context.fill(mouseX - 2, mouseY - 2, mouseX + 3, mouseY + 3, 0xFF000000 | tipRgb);
                XianxiaUiTheme.drawBorder(context, mouseX - 3, mouseY - 3, 7, 7, 0xEEDAB468);
                context.fill(mouseX + 3, mouseY - 9, mouseX + 5, mouseY - 2, 0xEEB8944A);
            }
        }
    }

    private void renderJianzhanBowl(DrawContext context) {
        int cx = bowlCx();
        int cy = bowlCy();

        // 1. 动态绘制匹配所选釉色的圆形建盏盏壁光晕环（乌金 / 兔毫 / 曜变星斑）
        drawFilledCircle(context, cx, cy, 94, this.selectedBowl.bodyColor());
        drawRing(context, cx, cy, 85, 93, this.selectedBowl.rimColor());
        drawRing(context, cx, cy, 81, 86, this.selectedBowl.highlightColor());
        if (this.selectedBowl == TeaBowlStyle.YOBEN) {
            // 曜变建盏内沿星斑蓝金微光点缀
            for (int k = 0; k < 12; k++) {
                double a = k * (Math.PI * 2.0 / 12.0) + 0.25;
                int sx = cx + (int) Math.round(Math.cos(a) * 88.0);
                int sy = cy + (int) Math.round(Math.sin(a) * 88.0);
                context.fill(sx - 1, sy - 1, sx + 2, sy + 2, (k % 2 == 0) ? 0xCC4B86E8 : 0xCCDDB258);
            }
        }

        // 2. 建盏内部茶汤 / 雪沫 / 自由手绘画布
        if (this.stage == Stage.POUR_WATER) {
            // 干茶末底 -> 随注汤水位逐步润湿漾开
            int dryCol = darkenRgb(this.selectedTea.soupColor(), 0.55F);
            drawFilledCircle(context, cx, cy, BOWL_INNER_R, 0xFF000000 | dryCol);
            if (this.waterLevel > 0.01F) {
                int r = Math.max(8, (int) (BOWL_INNER_R * Math.min(1.0F, 0.25F + this.waterLevel * 0.75F)));
                drawFilledCircle(context, cx, cy, r, 0xFF000000 | this.selectedTea.soupColor());
                drawRing(context, cx, cy, Math.max(4, r - 6), r, 0x55EAF4F8);
            }
            if (this.pouring) {
                // 注汤水柱（自右上方执壶倾泻入盏心）
                for (int s = 0; s < 14; s++) {
                    float t = s / 13.0F;
                    int px = (int) lerp(cx + 68, cx + 2, t);
                    int py = (int) lerp(cy - 76, cy, t * t);
                    context.fill(px - 2, py - 2, px + 2, py + 3, 0xCCE8F6FC);
                }
            }
        } else if (this.stage == Stage.WHISK_FOAM) {
            // 茶汤随击拂进度逐渐由浓茶色化作丰盈咬盏雪沫！
            int baseRgb = lerpRgb(this.selectedTea.soupColor(), 0xF3EFE3, this.foamProgress);
            drawFilledCircle(context, cx, cy, BOWL_INNER_R, 0xFF000000 | baseRgb);
            // 动态击拂涟漪漩涡
            for (int k = 0; k < 10; k++) {
                double a = this.swirlAngle + k * (Math.PI * 2.0 / 10.0);
                double rad = 18.0 + (k % 3) * 18.0;
                int sx = cx + (int) Math.round(Math.cos(a) * rad);
                int sy = cy + (int) Math.round(Math.sin(a) * rad);
                int foamAlpha = Math.clamp((int) (80 + this.foamProgress * 155), 80, 235);
                context.fill(sx - 5, sy - 2, sx + 5, sy + 2, (foamAlpha << 24) | 0xFCF9F0);
            }
            // 咬盏白沫环
            if (this.foamProgress > 0.25F) {
                int rimAlpha = Math.clamp((int) (this.foamProgress * 220), 40, 220);
                drawRing(context, cx, cy, BOWL_INNER_R - 8, BOWL_INNER_R, (rimAlpha << 24) | 0xFAF6EC);
            }
        } else {
            // 阶段三 & 四：洁白雪沫底 + 16×16 圆形自由手绘茶百戏画布！
            int foamBase = lerpRgb(0xF5F1E5, this.selectedTea.foamTintColor(), 0.14F);
            drawFilledCircle(context, cx, cy, BOWL_INNER_R, 0xFF000000 | foamBase);
            drawRing(context, cx, cy, BOWL_INNER_R - 6, BOWL_INNER_R, 0x44C8BEA8);

            int left = artLeft();
            int top = artTop();
            for (int gz = 0; gz < ART_N; gz++) {
                for (int gx = 0; gx < ART_N; gx++) {
                    if (!WhiskedTeaData.isInsideCircle(gx, gz)) {
                        continue;
                    }
                    int x0 = left + gx * CELL_PX;
                    int y0 = top + gz * CELL_PX;
                    int pal = this.artCanvas[gz * ART_N + gx];
                    if (pal > 0) {
                        int rgb = WhiskedTeaData.paletteRgb(pal);
                        context.fill(x0, y0, x0 + CELL_PX, y0 + CELL_PX, 0xFF000000 | rgb);
                        // 细微茶膏高光质感
                        context.fill(x0, y0, x0 + CELL_PX, y0 + 1, 0x26FFFFFF);
                    } else if (this.stage == Stage.DRAW_ART) {
                        // 极淡的画布定位微点，帮助落笔而不显生硬网格
                        context.fill(x0 + CELL_PX / 2, y0 + CELL_PX / 2, x0 + CELL_PX / 2 + 1, y0 + CELL_PX / 2 + 1, 0x1A7A6E58);
                    }
                }
            }
        }
    }

    private void renderPourGauge(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, 0xCC241C16);
        XianxiaUiTheme.drawBorder(context, x, y, w, h, 0xCCBA9A62);
        // 黄金最佳注汤带（56%..82%）
        int bestTop = y + h - (int) (h * 0.82F);
        int bestBot = y + h - (int) (h * 0.56F);
        context.fill(x + 1, bestTop, x + w - 1, bestBot, 0x88D9AE4E);

        // 当前水位条
        int fillH = (int) ((h - 2) * this.waterLevel);
        if (fillH > 0) {
            boolean inSweet = this.waterLevel >= 0.56F && this.waterLevel <= 0.82F;
            int col = inSweet ? 0xEE58C8A4 : 0xEE7CBCE6;
            context.fill(x + 2, y + h - 1 - fillH, x + w - 2, y + h - 1, col);
        }
        context.drawText(this.textRenderer, "汤", x + 1, y - 12, 0xFFEAD4A8, false);
    }

    private boolean isInsideBowl(double mx, double my) {
        double dx = mx - bowlCx();
        double dy = my - bowlCy();
        return dx * dx + dy * dy <= (BOWL_INNER_R - 2) * (BOWL_INNER_R - 2);
    }

    private void paintAt(double mx, double my, int colorIdx, boolean interpolate) {
        int gx = (int) Math.floor((mx - artLeft()) / CELL_PX);
        int gz = (int) Math.floor((my - artTop()) / CELL_PX);
        if (gx < 0 || gx >= ART_N || gz < 0 || gz >= ART_N) {
            return;
        }
        if (interpolate && this.lastPaintGx >= 0 && this.lastPaintGz >= 0) {
            drawLineCells(this.lastPaintGx, this.lastPaintGz, gx, gz, colorIdx);
        } else {
            stampBrush(gx, gz, colorIdx);
        }
        this.lastPaintGx = gx;
        this.lastPaintGz = gz;
    }

    private void drawLineCells(int x0, int y0, int x1, int y1, int colorIdx) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int cx = x0;
        int cy = y0;
        while (true) {
            stampBrush(cx, cy, colorIdx);
            if (cx == x1 && cy == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                cx += sx;
            }
            if (e2 < dx) {
                err += dx;
                cy += sy;
            }
        }
    }

    private void stampBrush(int gx, int gz, int colorIdx) {
        int min = 0;
        int max = this.brushRadius;
        for (int dz = min; dz <= max; dz++) {
            for (int dx = min; dx <= max; dx++) {
                int nx = gx + dx;
                int nz = gz + dz;
                if (nx >= 0 && nx < ART_N && nz >= 0 && nz < ART_N && WhiskedTeaData.isInsideCircle(nx, nz)) {
                    this.artCanvas[nz * ART_N + nx] = colorIdx;
                }
            }
        }
    }

    private void handleWhiskMotion(double mx, double my) {
        if (!isInsideBowl(mx, my)) {
            this.lastWhiskX = -1.0;
            this.lastWhiskY = -1.0;
            return;
        }
        if (this.lastWhiskX >= 0 && this.lastWhiskY >= 0) {
            double dist = Math.hypot(mx - this.lastWhiskX, my - this.lastWhiskY);
            if (dist > 1.5) {
                float gain = (float) Math.min(dist, 26.0) * 0.00072F * this.selectedBowl.whiskBonus();
                this.foamProgress = Math.min(1.0F, this.foamProgress + gain);
                this.swirlAngle += (float) (dist * 0.025);
                if (this.rng.nextInt(3) == 0) {
                    spawnBurst((float) mx, (float) my, 1, 0xFAF6EC);
                }
                if (this.soundCooldown <= 0) {
                    playSound(SoundEvents.BLOCK_WOOL_HIT, 0.20F, 1.45F + this.foamProgress * 0.4F);
                    this.soundCooldown = 4;
                }
                if (this.foamProgress >= 1.0F) {
                    this.stage = Stage.DRAW_ART;
                    playChime();
                    spawnBurst(bowlCx(), bowlCy(), 16, 0xFAF6EC);
                }
            }
        }
        this.lastWhiskX = mx;
        this.lastWhiskY = my;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        if (button == 0) {
            for (HitBox btn : this.buttons) {
                if (btn.enabled() && btn.contains(mx, my)) {
                    btn.action().run();
                    return true;
                }
            }
        }

        if (isInsideBowl(mx, my)) {
            if (this.stage == Stage.POUR_WATER && button == 0) {
                this.pouring = true;
                return true;
            }
            if (this.stage == Stage.WHISK_FOAM && button == 0) {
                this.lastWhiskX = mx;
                this.lastWhiskY = my;
                return true;
            }
            if (this.stage == Stage.DRAW_ART && (button == 0 || button == 1)) {
                pushUndoSnapshot();
                this.drawing = (button == 0);
                this.erasing = (button == 1);
                this.lastPaintGx = -1;
                this.lastPaintGz = -1;
                paintAt(mx, my, this.erasing ? 0 : this.selectedColor, false);
                playSound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 0.14F, 1.55F);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        double mx = click.x();
        double my = click.y();
        if (this.stage == Stage.WHISK_FOAM) {
            handleWhiskMotion(mx, my);
            return true;
        }
        if (this.stage == Stage.DRAW_ART && (this.drawing || this.erasing)) {
            paintAt(mx, my, this.erasing ? 0 : this.selectedColor, true);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX, mouseY);
        // 击拂阶段无需按住鼠标，只需在建盏中快速挥筅划圈即可丝滑起沫！
        if (this.stage == Stage.WHISK_FOAM) {
            handleWhiskMotion(mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (this.stage == Stage.POUR_WATER && this.pouring) {
            finishPouring();
        }
        this.drawing = false;
        this.erasing = false;
        this.lastPaintGx = -1;
        this.lastPaintGz = -1;
        return super.mouseReleased(click);
    }

    private void spawnBurst(float x, float y, int count, int rgb) {
        for (int i = 0; i < count; i++) {
            float vx = (this.rng.nextFloat() - 0.5F) * 1.6F;
            float vy = -0.35F - this.rng.nextFloat() * 0.9F;
            this.particles.add(new FoamDrop(x, y, vx, vy, 14 + this.rng.nextInt(14), rgb));
        }
    }

    private void playClick() {
        playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.12F);
    }

    private void playChime() {
        playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.55F, 1.28F);
    }

    private void playSound(SoundEvent event, float volume, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(event, volume, pitch);
        }
    }

    private static void drawFilledCircle(DrawContext ctx, int cx, int cy, int r, int argb) {
        int r2 = r * r;
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.floor(Math.sqrt(r2 - dy * dy));
            ctx.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, argb);
        }
    }

    private static void drawRing(DrawContext ctx, int cx, int cy, int rIn, int rOut, int argb) {
        int rOut2 = rOut * rOut;
        int rIn2 = rIn * rIn;
        for (int dy = -rOut; dy <= rOut; dy++) {
            int outDx = (int) Math.floor(Math.sqrt(rOut2 - dy * dy));
            int rem = rIn2 - dy * dy;
            if (rem <= 0) {
                ctx.fill(cx - outDx, cy + dy, cx + outDx + 1, cy + dy + 1, argb);
            } else {
                int inDx = (int) Math.floor(Math.sqrt(rem));
                ctx.fill(cx - outDx, cy + dy, cx - inDx, cy + dy + 1, argb);
                ctx.fill(cx + inDx + 1, cy + dy, cx + outDx + 1, cy + dy + 1, argb);
            }
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static int lerpRgb(int a, int b, float t) {
        t = Math.clamp(t, 0.0F, 1.0F);
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int darkenRgb(int rgb, float f) {
        int r = Math.clamp((int) (((rgb >> 16) & 0xFF) * f), 0, 255);
        int g = Math.clamp((int) (((rgb >> 8) & 0xFF) * f), 0, 255);
        int b = Math.clamp((int) ((rgb & 0xFF) * f), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    private static String qualityLabel(int q) {
        return switch (q) {
            case 3 -> "妙品";
            case 2 -> "上品";
            default -> "凡品";
        };
    }
}
