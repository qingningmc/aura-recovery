package com.qingning.aura_recovery.incense.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.incense.IncensePattern;
import com.qingning.aura_recovery.incense.IncenseScent;
import com.qingning.aura_recovery.network.CraftSealIncensePayload;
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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * 「打香篆」沉浸式俯视香案交互界面（非方框化艺术构图）：
 * <ul>
 *   <li>左侧为宣纸香谱折页（择香纹、选香粉与香韵说明）；</li>
 *   <li>右侧为俯视圆形双耳宣德青铜炉大特写，9×9 细腻灰床嵌于圆炉正中；</li>
 *   <li>平灰时光标化作黄铜香押并伴轻灰微尘，填粉时鎏金篆模缓落贴合灰面、香匙落粉生辉，起篆时铜模优雅升起并落朱砂品相印。</li>
 * </ul>
 */
public class IncensePressScreen extends Screen {

    private static final Identifier BG_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/incense_desk_bg.png");
    private static final int CANVAS_W = 420;
    private static final int CANVAS_H = 270;

    private static final int GRID = IncensePattern.GRID_SIZE; // 9
    private static final int CELL_PX = 13;
    private static final int BED_PX = GRID * CELL_PX; // 117（对角半长 ≈ 82.7px < 炉膛内径 94px，完整契合圆炉内部）

    private static final int COL_ASH_FLAT = 0xDFDCD3;
    private static final int COL_ASH_BUMP = 0xB8B1A4;
    private static final int COL_BRASS = 0xC99F48;
    private static final int COL_BRASS_EDGE = 0x8F6B28;

    private enum Stage {
        FLATTEN_ASH,
        FILL_POWDER,
        LIFT_MOLD,
        DONE
    }

    private record HitBox(int x, int y, int w, int h, Runnable action, boolean active, int accent, String label, boolean enabled, int swatchRgb) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static class DustParticle {
        float x, y, vx, vy, life, maxLife;
        int rgb;

        DustParticle(float x, float y, float vx, float vy, float life, int rgb) {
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
    private final List<DustParticle> particles = new ArrayList<>();
    private final Random particleRng = new Random();

    private IncensePattern selectedPattern = IncensePattern.HUIWEN;
    private IncenseScent selectedScent = IncenseScent.CYPRESS;
    private Stage stage = Stage.FLATTEN_ASH;

    private final float[] ashBump = new float[GRID * GRID];
    private final float[] powderFill = new float[GRID * GRID];
    private final boolean[] patternMask = new boolean[GRID * GRID];

    private boolean dragging = false;
    private int spillCount = 0;
    private int dropTicks = 0;
    private int liftTicks = 0;
    private boolean lifting = false;
    private int craftedQuality = 2;
    private int soundCooldown = 0;

    public IncensePressScreen() {
        super(Text.literal("打香篆"));
        for (IncenseScent s : IncenseScent.values()) {
            if (countPowder(s) > 0) {
                this.selectedScent = s;
                break;
            }
        }
        resetBoard();
    }

    public static void open() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new IncensePressScreen()));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int originX() {
        return (this.width - CANVAS_W) / 2;
    }

    private int originY() {
        return (this.height - CANVAS_H) / 2;
    }

    /** 圆形青铜宣德大炉心在 420×270 艺术图中的中心位于 (288, 134)。 */
    private int bedLeft() {
        return originX() + 288 - BED_PX / 2;
    }

    private int bedTop() {
        return originY() + 134 - BED_PX / 2;
    }

    private void resetBoard() {
        Random rng = new Random(System.nanoTime());
        for (int i = 0; i < GRID * GRID; i++) {
            this.ashBump[i] = 0.55F + rng.nextFloat() * 0.45F;
            this.powderFill[i] = 0.0F;
        }
        rebuildPatternMask();
        this.stage = Stage.FLATTEN_ASH;
        this.spillCount = 0;
        this.dropTicks = 0;
        this.lifting = false;
        this.liftTicks = 0;
        this.dragging = false;
        this.particles.clear();
    }

    private void rebuildPatternMask() {
        for (int i = 0; i < GRID * GRID; i++) {
            this.patternMask[i] = false;
        }
        for (int[] cell : this.selectedPattern.orderedCells()) {
            int idx = cell[1] * GRID + cell[0];
            if (idx >= 0 && idx < GRID * GRID) {
                this.patternMask[idx] = true;
            }
        }
    }

    private int countPowder(IncenseScent scent) {
        MinecraftClient mc = MinecraftClient.getInstance();
        PlayerEntity player = mc.player;
        if (player == null) {
            return 0;
        }
        if (player.isCreative()) {
            return 99;
        }
        int total = 0;
        Item target = scent.powderItem();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(target)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private boolean canCraftSelected() {
        return countPowder(this.selectedScent) > 0;
    }

    private float flattenProgress() {
        float sum = 0.0F;
        for (float b : this.ashBump) {
            sum += (1.0F - b);
        }
        return sum / (GRID * GRID);
    }

    private float fillProgress() {
        int total = 0;
        float filled = 0.0F;
        for (int i = 0; i < GRID * GRID; i++) {
            if (this.patternMask[i]) {
                total++;
                filled += Math.min(1.0F, this.powderFill[i]);
            }
        }
        return total == 0 ? 1.0F : filled / total;
    }

    private int evaluateQuality() {
        if (this.spillCount <= 6) return 3;
        if (this.spillCount <= 18) return 2;
        return 1;
    }

    private void rebuildButtons() {
        this.buttons.clear();
        int ox = originX();
        int oy = originY();
        int lx = ox + 22;

        // 1. 香纹（2×2 宣纸墨签）
        IncensePattern[] patterns = IncensePattern.values();
        for (int i = 0; i < patterns.length; i++) {
            IncensePattern p = patterns[i];
            int col = i % 2;
            int row = i / 2;
            this.buttons.add(new HitBox(lx + col * 66, oy + 52 + row * 22, 61, 18, () -> {
                if (this.selectedPattern != p) {
                    this.selectedPattern = p;
                    resetBoard();
                    playClick();
                }
            }, this.selectedPattern == p, 0xFFB8863B, p.displayName(), !this.lifting, -1));
        }

        // 2. 四色香粉（带圆形色点标识的宣纸条签）
        IncenseScent[] scents = IncenseScent.values();
        for (int i = 0; i < scents.length; i++) {
            IncenseScent s = scents[i];
            int count = countPowder(s);
            String label = s.displayName() + " · " + (count >= 99 ? "∞" : count);
            this.buttons.add(new HitBox(lx, oy + 112 + i * 21, 128, 17, () -> {
                if (this.selectedScent != s) {
                    this.selectedScent = s;
                    if (this.stage != Stage.FLATTEN_ASH) {
                        resetBoard();
                    }
                    playClick();
                }
            }, this.selectedScent == s, 0xFF000000 | s.powderColor(), label, !this.lifting, s.powderColor()));
        }

        // 3. 右下方炉前操作印章按钮
        int bx = ox + 216;
        int by = oy + 240;
        if (this.stage == Stage.LIFT_MOLD) {
            boolean hasPowder = canCraftSelected();
            this.buttons.add(new HitBox(bx, by, 102, 20, () -> {
                if (!this.lifting && canCraftSelected()) {
                    this.lifting = true;
                    this.liftTicks = 0;
                    this.craftedQuality = evaluateQuality();
                    playChime();
                }
            }, true, 0xFFC23B2B, hasPowder ? "轻提起篆" : "缺少所选香粉", hasPowder && !this.lifting, -1));
        } else if (this.stage == Stage.DONE) {
            this.buttons.add(new HitBox(bx, by, 102, 20, () -> {
                resetBoard();
                playClick();
            }, true, 0xFF287A6A, "再打一篆", true, -1));
        }
        this.buttons.add(new HitBox(bx + 108, by, 44, 20, () -> {
            resetBoard();
            playClick();
        }, false, 0xFF8C7456, "重平", !this.lifting, -1));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.soundCooldown > 0) {
            this.soundCooldown--;
        }
        if (this.stage == Stage.FILL_POWDER && this.dropTicks < 10) {
            this.dropTicks++;
        }
        if (this.lifting) {
            this.liftTicks++;
            if (this.liftTicks >= 16) {
                this.lifting = false;
                this.stage = Stage.DONE;
                ClientPlayNetworking.send(new CraftSealIncensePayload(
                        this.selectedPattern.id(),
                        this.selectedScent.id(),
                        this.craftedQuality
                ));
                spawnBurst(bedLeft() + BED_PX / 2.0F, bedTop() + BED_PX / 2.0F, 20, this.selectedScent.powderColor());
            }
        }
        Iterator<DustParticle> it = this.particles.iterator();
        while (it.hasNext()) {
            DustParticle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vy -= 0.02F;
            p.life -= 1.0F;
            if (p.life <= 0) {
                it.remove();
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        rebuildButtons();

        int ox = originX();
        int oy = originY();

        // 柔和暖暗背景幕布（半覆盖展示四周游戏世界）
        context.fill(0, 0, this.width, this.height, 0x78100C0A);

        // 绘制定制非方框化艺术底图（宣纸折页 + 俯视圆形双耳宣德青铜炉）
        context.drawTexture(RenderPipelines.GUI_TEXTURED, BG_TEX,
                ox, oy, 0.0F, 0.0F,
                CANVAS_W, CANVAS_H, CANVAS_W, CANVAS_H);

        // 左侧宣纸折页文字
        context.drawText(this.textRenderer, "打香篆", ox + 22, oy + 18, XianxiaUiTheme.INK_TITLE, false);
        context.drawText(this.textRenderer, "一、择香纹", ox + 22, oy + 39, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, "二、选香粉", ox + 22, oy + 100, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, this.selectedScent.effectDesc(), ox + 22, oy + 202, XianxiaUiTheme.INK_JADE, false);
        context.drawText(this.textRenderer, "纹意：" + this.selectedPattern.subtitle(), ox + 22, oy + 216, XianxiaUiTheme.INK_MUTED, false);
        if (!canCraftSelected()) {
            context.drawText(this.textRenderer, "行囊中尚缺此香粉", ox + 22, oy + 232, XianxiaUiTheme.INK_CINNABAR, false);
        }

        // 右上方工序指引飘带文字
        String stepHint = switch (this.stage) {
            case FLATTEN_ASH -> String.format("一、平灰：拖动香押压平浮灰（%d%%）", Math.round(flattenProgress() * 100));
            case FILL_POWDER -> String.format("二、填粉：沿铜模纹路填压香粉（%d%%）", Math.round(fillProgress() * 100));
            case LIFT_MOLD -> this.lifting ? "三、轻提起篆中……" : "三、起篆：点击下方「轻提起篆」收模";
            case DONE -> "成篆 · 「" + qualityLabel(this.craftedQuality) + "」已入囊中";
        };
        int hintW = this.textRenderer.getWidth(stepHint);
        context.drawTextWithShadow(this.textRenderer, stepHint, ox + 288 - hintW / 2, oy + 12, 0xFFF7E5BE);

        // 绘制圆炉正中的 9×9 细腻灰床、无缝香粉与镂空鎏金篆模
        renderCircularAshBed(context);

        // 渲染飘浮灰尘/香粉微粒
        for (DustParticle p : this.particles) {
            int alpha = Math.clamp((int) ((p.life / p.maxLife) * 200), 10, 200);
            int px = Math.round(p.x);
            int py = Math.round(p.y);
            context.fill(px, py, px + 2, py + 2, (alpha << 24) | (p.rgb & 0xFFFFFF));
        }

        // 渲染成篆朱砂品相印章
        if (this.stage == Stage.DONE) {
            int sx = ox + 362;
            int sy = oy + 196;
            context.fill(sx, sy, sx + 30, sy + 30, 0xDDAC2B24);
            XianxiaUiTheme.drawBorder(context, sx + 2, sy + 2, 26, 26, 0xDDF7E3D4);
            String q = qualityLabel(this.craftedQuality);
            int qw = this.textRenderer.getWidth(q);
            context.drawText(this.textRenderer, q, sx + (30 - qw) / 2, sy + 11, 0xFFFFEFE0, false);
        }

        // 绘制宣纸签条 & 印章按钮
        for (HitBox btn : this.buttons) {
            boolean hovered = btn.enabled() && btn.contains(mouseX, mouseY);
            boolean isAction = btn.y() >= oy + 235;
            if (isAction) {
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
                    context.fill(btn.x() + 5, btn.y() + 5, btn.x() + 12, btn.y() + 12, 0xFF000000 | btn.swatchRgb());
                    XianxiaUiTheme.drawBorder(context, btn.x() + 4, btn.y() + 4, 9, 9, 0xAA6A5238);
                    textX = btn.x() + 16;
                }
                int textCol = btn.active() ? XianxiaUiTheme.INK_TITLE : XianxiaUiTheme.INK_TEXT;
                context.drawText(this.textRenderer, btn.label(), textX, btn.y() + 5, textCol, false);
            }
        }

        // 在炉灰盘内绘制跟随鼠标的迷你黄铜工具（香押 / 香匙）
        if (isInsideBed(mouseX, mouseY)) {
            if (this.stage == Stage.FLATTEN_ASH) {
                // 迷你黄铜香押（压灰板）
                context.fill(mouseX - 10, mouseY - 3, mouseX + 10, mouseY + 3, 0xEED4AE54);
                XianxiaUiTheme.drawBorder(context, mouseX - 10, mouseY - 3, 20, 6, 0xEE7E5A1E);
                context.fill(mouseX - 2, mouseY - 9, mouseX + 2, mouseY - 3, 0xEEB68D3A);
            } else if (this.stage == Stage.FILL_POWDER) {
                // 迷你黄铜香匙（沾有一抹所选香粉）
                context.fill(mouseX - 3, mouseY - 3, mouseX + 4, mouseY + 3, 0xFF000000 | this.selectedScent.powderColor());
                XianxiaUiTheme.drawBorder(context, mouseX - 4, mouseY - 4, 9, 8, 0xEEDAB25A);
                context.fill(mouseX + 4, mouseY - 1, mouseX + 13, mouseY + 1, 0xEEC8A048);
            }
        }
    }

    private void renderCircularAshBed(DrawContext context) {
        int bx = bedLeft();
        int by = bedTop();
        int powderRgb = this.selectedScent.powderColor();

        boolean showStencil = (this.stage == Stage.FILL_POWDER || this.stage == Stage.LIFT_MOLD);
        float dropOffset = (this.stage == Stage.FILL_POWDER && this.dropTicks < 10)
                ? (1.0F - this.dropTicks / 10.0F) * 14.0F : 0.0F;
        float liftOffset = this.lifting ? (this.liftTicks / 16.0F) * 22.0F : 0.0F;
        float totalStencilY = -dropOffset - liftOffset;
        int stencilAlpha = this.lifting ? Math.max(0, (int) ((1.0F - this.liftTicks / 16.0F) * 225)) : 225;

        for (int gz = 0; gz < GRID; gz++) {
            for (int gx = 0; gx < GRID; gx++) {
                int idx = gz * GRID + gx;
                int x0 = bx + gx * CELL_PX;
                int y0 = by + gz * CELL_PX;

                // 细腻香灰表面（平整后化作丝滑银白灰面）
                float bump = this.ashBump[idx];
                int ashCol = lerpRgb(COL_ASH_FLAT, COL_ASH_BUMP, bump);
                context.fill(x0, y0, x0 + CELL_PX, y0 + CELL_PX, 0xFF000000 | ashCol);
                if (bump > 0.22F) {
                    int h = (int) (bump * 4);
                    context.fill(x0 + 3, y0 + 3, x0 + CELL_PX - 3, y0 + 3 + h, 0x50887F72);
                    context.fill(x0 + 4, y0 + 2, x0 + CELL_PX - 5, y0 + 3, 0x45FFFFFF);
                }

                // 无缝香粉层（填满后完全相连无空隙）
                float fill = this.powderFill[idx];
                if (fill > 0.02F) {
                    int pad = (int) ((1.0F - Math.min(1.0F, fill)) * 3);
                    int alpha = Math.clamp((int) (fill * 255), 50, 255);
                    context.fill(x0 + pad, y0 + pad, x0 + CELL_PX - pad, y0 + CELL_PX - pad, (alpha << 24) | powderRgb);
                    if (fill >= 0.9F) {
                        context.fill(x0, y0, x0 + CELL_PX, y0 + 2, 0x35FFFFFF);
                    }
                }

                // 镂空鎏金篆模（落灰/起篆带垂向平滑位移）
                if (showStencil && stencilAlpha > 0) {
                    int sy = Math.round(y0 + totalStencilY);
                    if (!this.patternMask[idx]) {
                        int brassCol = (stencilAlpha << 24) | COL_BRASS;
                        int edgeCol = (stencilAlpha << 24) | COL_BRASS_EDGE;
                        context.fill(x0, sy, x0 + CELL_PX, sy + CELL_PX, brassCol);
                        XianxiaUiTheme.drawBorder(context, x0, sy, CELL_PX, CELL_PX, edgeCol);
                    } else if (fill < 0.95F && !this.lifting) {
                        XianxiaUiTheme.drawBorder(context, x0 + 1, sy + 1, CELL_PX - 2, CELL_PX - 2, 0x99FFF0B0);
                    }
                }
            }
        }

        // 成篆后于起燃点点亮一颗温润朱砂微星
        if (this.stage == Stage.DONE && !this.selectedPattern.orderedCells().isEmpty()) {
            int[] start = this.selectedPattern.orderedCells().get(0);
            int sx = bx + start[0] * CELL_PX + CELL_PX / 2;
            int sy = by + start[1] * CELL_PX + CELL_PX / 2;
            context.fill(sx - 2, sy - 2, sx + 2, sy + 2, 0xFFFF7A42);
            context.fill(sx - 1, sy - 1, sx + 1, sy + 1, 0xFFFFE59A);
        }
    }

    private boolean isInsideBed(double mx, double my) {
        return mx >= bedLeft() && mx < bedLeft() + BED_PX && my >= bedTop() && my < bedTop() + BED_PX;
    }

    private void interactBed(double mx, double my) {
        if (!isInsideBed(mx, my)) {
            return;
        }
        int gx = Math.clamp((int) ((mx - bedLeft()) / CELL_PX), 0, GRID - 1);
        int gz = Math.clamp((int) ((my - bedTop()) / CELL_PX), 0, GRID - 1);

        if (this.stage == Stage.FLATTEN_ASH) {
            boolean changed = false;
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = gx + dx;
                    int nz = gz + dz;
                    if (nx >= 0 && nx < GRID && nz >= 0 && nz < GRID) {
                        int idx = nz * GRID + nx;
                        float delta = (dx == 0 && dz == 0) ? 0.58F : 0.30F;
                        if (this.ashBump[idx] > 0.0F) {
                            this.ashBump[idx] = Math.max(0.0F, this.ashBump[idx] - delta);
                            changed = true;
                        }
                    }
                }
            }
            if (changed) {
                spawnBurst((float) mx, (float) my, 2, 0xE8E4DA);
                if (this.soundCooldown <= 0) {
                    playBrush();
                    this.soundCooldown = 4;
                }
            }
            if (flattenProgress() >= 0.90F) {
                for (int i = 0; i < GRID * GRID; i++) {
                    this.ashBump[i] = 0.0F;
                }
                this.stage = Stage.FILL_POWDER;
                this.dropTicks = 0;
                playMoldDrop();
            }
        } else if (this.stage == Stage.FILL_POWDER) {
            int idx = gz * GRID + gx;
            if (this.patternMask[idx]) {
                if (this.powderFill[idx] < 1.0F) {
                    this.powderFill[idx] = Math.min(1.0F, this.powderFill[idx] + 0.50F);
                    spawnBurst((float) mx, (float) my, 3, this.selectedScent.powderColor());
                    if (this.soundCooldown <= 0) {
                        playBrush();
                        this.soundCooldown = 3;
                    }
                }
                if (fillProgress() >= 0.99F) {
                    for (int i = 0; i < GRID * GRID; i++) {
                        if (this.patternMask[i]) {
                            this.powderFill[i] = 1.0F;
                        }
                    }
                    this.stage = Stage.LIFT_MOLD;
                    playChime();
                }
            } else {
                this.spillCount++;
            }
        }
    }

    private void spawnBurst(float x, float y, int count, int rgb) {
        for (int i = 0; i < count; i++) {
            float vx = (this.particleRng.nextFloat() - 0.5F) * 1.4F;
            float vy = (this.particleRng.nextFloat() - 0.7F) * 1.1F;
            this.particles.add(new DustParticle(x, y, vx, vy, 12 + this.particleRng.nextInt(12), rgb));
        }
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
            if (isInsideBed(click.x(), click.y()) && (this.stage == Stage.FLATTEN_ASH || this.stage == Stage.FILL_POWDER)) {
                this.dragging = true;
                interactBed(click.x(), click.y());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.dragging && isInsideBed(click.x(), click.y())) {
            interactBed(click.x(), click.y());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.dragging = false;
        return super.mouseReleased(click);
    }

    private static int lerpRgb(int c1, int c2, float t) {
        t = Math.clamp(t, 0.0F, 1.0F);
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        return (((int) (r1 + (r2 - r1) * t)) << 16)
                | (((int) (g1 + (g2 - g1) * t)) << 8)
                | (int) (b1 + (b2 - b1) * t);
    }

    private static String qualityLabel(int q) {
        return switch (q) {
            case 3 -> "极品";
            case 2 -> "雅品";
            default -> "清品";
        };
    }

    private void playClick() {
        playLocalSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.1F);
    }

    private void playBrush() {
        playLocalSound(SoundEvents.ITEM_BRUSH_BRUSHING_SAND, 0.35F, 1.25F);
    }

    private void playMoldDrop() {
        playLocalSound(SoundEvents.BLOCK_COPPER_PLACE, 0.5F, 1.35F);
    }

    private void playChime() {
        playLocalSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.55F, 1.4F);
    }

    private void playLocalSound(SoundEvent sound, float volume, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(sound, volume, pitch);
        }
    }
}
