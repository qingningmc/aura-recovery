package com.qingning.aura_recovery.talisman.client;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.network.CraftTalismanPayload;
import com.qingning.aura_recovery.network.OpenTalismanScreenPayload;
import com.qingning.aura_recovery.talisman.TalismanKind;
import com.qingning.aura_recovery.talisman.TalismanRuneTemplates;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 符修交互画符界面（支持「古符临摹」与「元素涂鸦」双轨落笔）：
 * <ul>
 *   <li>中央铺展一张 32×48 网格（128×192 像素显示）的传统黄纸符底；</li>
 *   <li>左键按住拖拽运笔落墨（支持细/中/粗三档笔宽），右键拖拽可局部拭墨；</li>
 *   <li>「古符临摹」可切换 4 种古符并开启「盲画模式（隐藏底图，额外 +15 分）」；</li>
 *   <li>「元素涂鸦」蘸取五行灵石之气自由挥毫，按折角/闭合/舒展自动判定攻伐/护身/灵域符；</li>
 *   <li>在「画符案」旁挥毫自动享受「静案加持（+12 分）」。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class TalismanDrawingScreen extends Screen {

    private static final int PANEL_W = 334;
    private static final int PANEL_H = 236;
    private static final int CELL_PX = 4;
    private static final int CANVAS_W = TalismanRuneTemplates.GRID_W * CELL_PX; // 128
    private static final int CANVAS_H = TalismanRuneTemplates.GRID_H * CELL_PX; // 192

    // 古风配色
    private static final int BG_PANEL = 0xEE11191E;
    private static final int BORDER_GOLD = 0xFFD2AD62;
    private static final int PAPER_BASE = 0xFFF2D478;
    private static final int PAPER_EDGE = 0xFFC89B3C;
    private static final int PAPER_INNER_LINE = 0x55B24A2A;
    private static final int CINNABAR_INK = 0xFFC92A22;
    private static final int GUIDE_COLOR = 0x559B6B24;

    private final boolean onDesk;
    private final int elementMask;
    private final PillGrade maxGrade;

    private boolean elementalMode = false;
    private TalismanKind selectedTemplate = TalismanKind.QI_GATHER_FU;
    private SpiritElement selectedElement = SpiritElement.FIRE;
    private boolean blindTraced = false;
    private int brushRadius = 1; // 0 = 细(1px), 1 = 中(2px), 2 = 粗(3px)

    private final boolean[] canvas = new boolean[TalismanRuneTemplates.GRID_W * TalismanRuneTemplates.GRID_H];
    private final List<List<int[]>> strokes = new ArrayList<>();
    private List<int[]> currentStroke = null;
    private int lastGridX = -1;
    private int lastGridY = -1;
    private boolean painting = false;
    private boolean erasing = false;

    private record HitBox(int x, int y, int w, int h, Runnable action, boolean active, int accent, Text label, boolean enabled) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<HitBox> buttons = new ArrayList<>();

    public TalismanDrawingScreen(OpenTalismanScreenPayload payload) {
        super(Text.translatable("screen.aura_recovery.talisman.title"));
        this.onDesk = payload.onDesk();
        this.elementMask = payload.elementMask();
        PillGrade[] grades = PillGrade.values();
        this.maxGrade = grades[Math.clamp(payload.maxGradeOrdinal(), 0, grades.length - 1)];
        // 默认选中玩家拥有的第一种五行灵石
        for (SpiritElement el : SpiritElement.values()) {
            if ((this.elementMask & el.bit()) != 0) {
                this.selectedElement = el;
                break;
            }
        }
    }

    public static void open(OpenTalismanScreenPayload payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new TalismanDrawingScreen(payload)));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int panelLeft() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelTop() {
        return (this.height - PANEL_H) / 2;
    }

    private int canvasLeft() {
        return panelLeft() + PANEL_W - CANVAS_W - 22;
    }

    private int canvasTop() {
        return panelTop() + 26;
    }

    private void clearCanvas() {
        Arrays.fill(this.canvas, false);
        this.strokes.clear();
        this.currentStroke = null;
        this.lastGridX = -1;
        this.lastGridY = -1;
    }

    private int currentInkColor() {
        if (this.elementalMode) {
            return 0xFF000000 | (this.selectedElement.color() & 0xFFFFFF);
        }
        return CINNABAR_INK;
    }

    private int drawnPixelCount() {
        int c = 0;
        for (boolean b : this.canvas) {
            if (b) c++;
        }
        return c;
    }

    private void rebuildButtons() {
        this.buttons.clear();
        int px = panelLeft();
        int py = panelTop();
        int lx = px + 14;

        // 顶部双轨切换标签
        this.buttons.add(new HitBox(lx, py + 26, 76, 18, () -> {
            this.elementalMode = false;
            playClick();
        }, !this.elementalMode, 0xFFE8B954, Text.translatable("screen.aura_recovery.talisman.mode_trace"), true));

        this.buttons.add(new HitBox(lx + 80, py + 26, 76, 18, () -> {
            this.elementalMode = true;
            playClick();
        }, this.elementalMode, 0xFF66D8E8, Text.translatable("screen.aura_recovery.talisman.mode_elemental"), true));

        if (!this.elementalMode) {
            // 四张古符模板按钮
            TalismanKind[] templates = TalismanKind.tracingTemplates();
            for (int i = 0; i < templates.length; i++) {
                TalismanKind k = templates[i];
                int bx = lx + (i % 2) * 80;
                int by = py + 52 + (i / 2) * 22;
                this.buttons.add(new HitBox(bx, by, 76, 18, () -> {
                    this.selectedTemplate = k;
                    playClick();
                }, this.selectedTemplate == k, k.accentColor(), Text.translatable(k.translationKey()), true));
            }
            // 盲画开关
            this.buttons.add(new HitBox(lx, py + 100, 156, 18, () -> {
                this.blindTraced = !this.blindTraced;
                playClick();
            }, this.blindTraced, 0xFFC97BFF,
                    Text.translatable(this.blindTraced
                            ? "screen.aura_recovery.talisman.blind_on"
                            : "screen.aura_recovery.talisman.blind_off"), true));
        } else {
            // 五行灵墨选择
            SpiritElement[] elems = SpiritElement.FIVE_ELEMENTS;
            for (int i = 0; i < elems.length; i++) {
                SpiritElement el = elems[i];
                boolean hasStone = (this.elementMask & el.bit()) != 0;
                int bx = lx + i * 31;
                int by = py + 56;
                this.buttons.add(new HitBox(bx, by, 28, 22, () -> {
                    if (hasStone) {
                        this.selectedElement = el;
                        playClick();
                    }
                }, this.selectedElement == el, 0xFF000000 | el.color(), Text.literal(el.glyph()), hasStone));
            }
        }

        // 笔锋粗细选择（细 / 中 / 粗）
        String[] widthKeys = {"thin", "medium", "thick"};
        for (int i = 0; i < 3; i++) {
            final int radius = i;
            this.buttons.add(new HitBox(lx + i * 53, py + 132, 49, 17, () -> {
                this.brushRadius = radius;
                playClick();
            }, this.brushRadius == radius, 0xFFD2AD62,
                    Text.translatable("screen.aura_recovery.talisman.brush_" + widthKeys[i]), true));
        }

        // 底部操作按钮：清空重画 & 落笔成符
        this.buttons.add(new HitBox(lx, py + 198, 70, 22, () -> {
            clearCanvas();
            playClick();
        }, false, 0xFF8C7448, Text.translatable("screen.aura_recovery.talisman.clear"), true));

        boolean canCraft = drawnPixelCount() >= 12
                && (!this.elementalMode || (this.elementMask & this.selectedElement.bit()) != 0);
        this.buttons.add(new HitBox(lx + 76, py + 198, 80, 22, this::submitCraft,
                canCraft, 0xFFF2C85B, Text.translatable("screen.aura_recovery.talisman.craft"), canCraft));
    }

    private void submitCraft() {
        TalismanRuneTemplates.Evaluation eval;
        String elemId = "";
        boolean blind = false;

        if (this.elementalMode) {
            eval = TalismanRuneTemplates.evaluateElementalDoodle(this.canvas, this.strokes, this.onDesk);
            elemId = this.selectedElement.id();
        } else {
            eval = TalismanRuneTemplates.evaluateTracing(this.selectedTemplate, this.canvas, this.blindTraced, this.onDesk);
            blind = this.blindTraced;
        }

        if (ClientPlayNetworking.canSend(CraftTalismanPayload.ID)) {
            ClientPlayNetworking.send(new CraftTalismanPayload(
                    eval.kind(), elemId, eval.score(), blind, this.onDesk
            ));
        }
        playClick();
        this.close();
    }

    private void playClick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.15F);
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.fill(0, 0, this.width, this.height, 0x88080D10);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        rebuildButtons();

        int px = panelLeft();
        int py = panelTop();
        int lx = px + 14;

        // 外框与底板
        context.fill(px, py, px + PANEL_W, py + PANEL_H, BG_PANEL);
        drawBorder(context, px, py, PANEL_W, PANEL_H, BORDER_GOLD);
        drawBorder(context, px + 3, py + 3, PANEL_W - 6, PANEL_H - 6, 0x556BD6C6);

        // 标题与静案加持标签
        context.drawTextWithShadow(this.textRenderer, this.title, lx, py + 10, 0xFFF7DF9C);
        if (this.onDesk) {
            Text deskBadge = Text.translatable("screen.aura_recovery.talisman.desk_bonus");
            int bw = this.textRenderer.getWidth(deskBadge);
            context.drawTextWithShadow(this.textRenderer, deskBadge, px + PANEL_W - bw - 14, py + 10, 0xFF7BE8C8);
        }

        // 元素涂鸦提示 / 笔宽说明
        if (this.elementalMode) {
            context.drawTextWithShadow(this.textRenderer,
                    Text.translatable("screen.aura_recovery.talisman.element_hint"),
                    lx, py + 86, 0xFFC5D2D4);
            context.drawTextWithShadow(this.textRenderer,
                    Text.translatable("screen.aura_recovery.talisman.doodle_guide"),
                    lx, py + 99, 0xFFE8C97B);
        }

        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("screen.aura_recovery.talisman.brush_label"),
                lx, py + 121, 0xFFB5C2C4);

        // 当前落墨状态与境界品阶上限提示
        int inkCount = drawnPixelCount();
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("screen.aura_recovery.talisman.grade_cap",
                        Text.translatable(this.maxGrade.translationKey())),
                lx, py + 155, this.maxGrade.color());
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("screen.aura_recovery.talisman.strokes_info", this.strokes.size(), inkCount),
                lx, py + 168, 0xFF9EB2B8);
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("screen.aura_recovery.talisman.mouse_tip"),
                lx, py + 181, 0x99A5B6BA);

        // 绘制所有按钮
        for (HitBox btn : this.buttons) {
            boolean hover = btn.enabled() && btn.contains(mouseX, mouseY);
            int bg = !btn.enabled() ? 0x88101417
                    : (btn.active() ? 0xDD25383E : (hover ? 0xDD1E2E35 : 0xCC152026));
            int border = !btn.enabled() ? 0x55555E62 : (btn.active() || hover ? btn.accent() : 0x887A6844);
            int txtColor = !btn.enabled() ? 0xFF6B7478 : (btn.active() ? 0xFFFFF4D2 : 0xFFE6E0D2);
            context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bg);
            drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), border);
            int tw = this.textRenderer.getWidth(btn.label());
            context.drawTextWithShadow(this.textRenderer, btn.label(),
                    btn.x() + (btn.w() - tw) / 2, btn.y() + (btn.h() - 8) / 2, txtColor);
        }

        // 右侧：黄纸符底画布
        int cx = canvasLeft();
        int cy = canvasTop();
        context.fill(cx - 3, cy - 3, cx + CANVAS_W + 3, cy + CANVAS_H + 3, PAPER_EDGE);
        context.fill(cx, cy, cx + CANVAS_W, cy + CANVAS_H, PAPER_BASE);
        drawBorder(context, cx + 4, cy + 4, CANVAS_W - 8, CANVAS_H - 8, PAPER_INNER_LINE);

        // 若处于古符临摹模式且未开启盲画，渲染淡金古符底图
        if (!this.elementalMode && !this.blindTraced) {
            boolean[] tmpl = TalismanRuneTemplates.getTemplate(this.selectedTemplate);
            for (int gy = 0; gy < TalismanRuneTemplates.GRID_H; gy++) {
                for (int gx = 0; gx < TalismanRuneTemplates.GRID_W; gx++) {
                    if (tmpl[gy * TalismanRuneTemplates.GRID_W + gx]) {
                        int sx = cx + gx * CELL_PX;
                        int sy = cy + gy * CELL_PX;
                        context.fill(sx, sy, sx + CELL_PX, sy + CELL_PX, GUIDE_COLOR);
                    }
                }
            }
        }

        // 渲染玩家绘制的灵墨笔迹
        int ink = currentInkColor();
        for (int gy = 0; gy < TalismanRuneTemplates.GRID_H; gy++) {
            for (int gx = 0; gx < TalismanRuneTemplates.GRID_W; gx++) {
                if (this.canvas[gy * TalismanRuneTemplates.GRID_W + gx]) {
                    int sx = cx + gx * CELL_PX;
                    int sy = cy + gy * CELL_PX;
                    context.fill(sx, sy, sx + CELL_PX, sy + CELL_PX, ink);
                }
            }
        }

        // 画布悬浮笔尖预览
        if (isInsideCanvas(mouseX, mouseY)) {
            int gx = (mouseX - cx) / CELL_PX;
            int gy = (mouseY - cy) / CELL_PX;
            int r = this.brushRadius;
            int bx0 = cx + Math.max(0, gx - r) * CELL_PX;
            int by0 = cy + Math.max(0, gy - r) * CELL_PX;
            int bx1 = cx + Math.min(TalismanRuneTemplates.GRID_W, gx + r + 1) * CELL_PX;
            int by1 = cy + Math.min(TalismanRuneTemplates.GRID_H, gy + r + 1) * CELL_PX;
            drawBorder(context, bx0, by0, bx1 - bx0, by1 - by0, 0xAA3A1A10);
        }

        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private boolean isInsideCanvas(double mx, double my) {
        int cx = canvasLeft();
        int cy = canvasTop();
        return mx >= cx && mx < cx + CANVAS_W && my >= cy && my < cy + CANVAS_H;
    }

    private void paintAt(double mx, double my, boolean erase) {
        int gx = Math.clamp((int) ((mx - canvasLeft()) / CELL_PX), 0, TalismanRuneTemplates.GRID_W - 1);
        int gy = Math.clamp((int) ((my - canvasTop()) / CELL_PX), 0, TalismanRuneTemplates.GRID_H - 1);

        if (this.lastGridX >= 0 && this.lastGridY >= 0) {
            drawSegment(this.lastGridX, this.lastGridY, gx, gy, erase);
        } else {
            stamp(gx, gy, erase);
        }
        if (!erase && this.currentStroke != null) {
            if (this.currentStroke.isEmpty() || this.lastGridX != gx || this.lastGridY != gy) {
                this.currentStroke.add(new int[]{gx, gy});
            }
        }
        this.lastGridX = gx;
        this.lastGridY = gy;
    }

    private void drawSegment(int x0, int y0, int x1, int y1, boolean erase) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            stamp(x0, y0, erase);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(x0 + (x1 - x0) * (i / (double) steps));
            int y = (int) Math.round(y0 + (y1 - y0) * (i / (double) steps));
            stamp(x, y, erase);
        }
    }

    private void stamp(int cx, int cy, boolean erase) {
        int r = erase ? Math.max(1, this.brushRadius) : this.brushRadius;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy <= r * r + (r > 0 ? 1 : 0)) {
                    int nx = cx + dx;
                    int ny = cy + dy;
                    if (nx >= 0 && nx < TalismanRuneTemplates.GRID_W && ny >= 0 && ny < TalismanRuneTemplates.GRID_H) {
                        this.canvas[ny * TalismanRuneTemplates.GRID_W + nx] = !erase;
                    }
                }
            }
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
            if (isInsideCanvas(click.x(), click.y())) {
                this.painting = true;
                this.erasing = false;
                this.lastGridX = -1;
                this.lastGridY = -1;
                this.currentStroke = new ArrayList<>();
                this.strokes.add(this.currentStroke);
                paintAt(click.x(), click.y(), false);
                return true;
            }
        } else if (click.button() == 1 && isInsideCanvas(click.x(), click.y())) {
            this.erasing = true;
            this.painting = false;
            this.lastGridX = -1;
            this.lastGridY = -1;
            paintAt(click.x(), click.y(), true);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.painting && isInsideCanvas(click.x(), click.y())) {
            paintAt(click.x(), click.y(), false);
            return true;
        }
        if (this.erasing && isInsideCanvas(click.x(), click.y())) {
            paintAt(click.x(), click.y(), true);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.painting = false;
        this.erasing = false;
        this.currentStroke = null;
        this.lastGridX = -1;
        this.lastGridY = -1;
        return super.mouseReleased(click);
    }

    private static void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }
}
