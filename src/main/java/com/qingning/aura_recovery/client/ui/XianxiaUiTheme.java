package com.qingning.aura_recovery.client.ui;

import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * 「灵气复苏」古卷宣纸 · 水墨丹青统一视觉体系工具类：
 * <ul>
 *   <li>色板与 {@code cultivation_scroll.png} 100% 同源：温润米黄宣纸、青黛锦绫、紫檀木轴、翠玉金箍、朱砂印泥、浓淡墨色；</li>
 *   <li>提供立轴古画自上而下垂落展开、横卷古画自中向两侧展开、宣纸凹印槽位、墨韵进度条与印章/古卷按钮。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class XianxiaUiTheme {

    public static final Identifier TEX_VERTICAL_SCROLL =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/vertical_scroll_panel.png");
    public static final Identifier TEX_HORIZONTAL_SCROLL =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/horizontal_scroll_compact.png");
    public static final Identifier TEX_INK_BANNER =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/ink_banner_scroll.png");
    public static final Identifier TEX_DANTIAN_ORB =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/hud_dantian_orb.png");
    public static final Identifier TEX_HUD_RIBBON =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/hud_ink_ribbon.png");
    public static final Identifier TEX_ANVIL_SLIP =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/anvil_scroll_slip.png");

    // ---------------------------------------------------------------- 古卷宣纸墨色体系
    public static final int INK_TITLE = 0xFF3B2414;
    public static final int INK_TEXT = 0xFF2B1D12;
    public static final int INK_MUTED = 0xFF6E5740;
    public static final int INK_JADE = 0xFF1F6E62;
    public static final int INK_CINNABAR = 0xFFA62B24;
    public static final int INK_GOLD = 0xFFB87E1E;
    public static final int INK_DIVIDER = 0x668B6D4B;

    // 兼容深色高亮与印章强调色
    public static final int BORDER_GOLD = 0xFFD2AD62;
    public static final int BORDER_GOLD_BRIGHT = 0xFFF2D48B;
    public static final int BORDER_JADE_BRIGHT = 0xFF56C9B4;
    public static final int TEXT_GOLD = 0xFFF7DF9C;
    public static final int TEXT_JADE = 0xFF267B6E;
    public static final int TEXT_INK_WHITE = 0xFFF4E8CE;
    public static final int TEXT_MUTED = 0xFF6E5740;
    public static final int TEXT_CINNABAR = 0xFFC83A2E;

    // 立轴古画贴图常量（212 x 216，画心在 x+18..194, y+16..194）
    public static final int VSCROLL_TEX_W = 212;
    public static final int VSCROLL_TEX_H = 216;
    public static final int VSCROLL_PAD_X = 18;
    public static final int VSCROLL_PAD_TOP = 16;

    // 横卷贴图常量（276 x 136）
    public static final int HSCROLL_TEX_W = 276;
    public static final int HSCROLL_TEX_H = 136;
    public static final int HSCROLL_ROLLER_W = 16;

    private XianxiaUiTheme() {
    }

    /** 丝滑三次缓出展开进度（0..1）。 */
    public static float easeOutCubic(double elapsedMs, double durationMs) {
        float t = MathHelper.clamp((float) (elapsedMs / durationMs), 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    /** 绘制 1px 矩形边框。 */
    public static void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    /**
     * 绘制「立轴古画」真实垂落展开动效：
     * 天杆与挂绳定于顶部，地轴携朱红双流苏随 {@code progress} 自上而下滚落铺开宣纸画心！
     *
     * @param contentX 176px 宽容器画心的左上角 X（贴图自动向左扩出 18px 轴头）
     * @param contentY 178px 高容器画心的左上角 Y（贴图自动向上扩出 16px 天杆与挂绳）
     */
    public static void drawUnrollingVerticalScroll(DrawContext ctx, int contentX, int contentY, float progress) {
        float p = MathHelper.clamp(progress, 0.0F, 1.0F);
        int drawX = contentX - VSCROLL_PAD_X;
        int drawY = contentY - VSCROLL_PAD_TOP;

        int topCapH = 18;    // 挂绳 + 紫檀天杆
        int bodyFullH = 172; // 宣纸画心高度（v=18..190）
        int botCapH = 26;    // 紫檀地轴 + 朱红双流苏（v=190..216）

        // 1. 顶部挂绳与天杆
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_VERTICAL_SCROLL,
                drawX, drawY, 0.0F, 0.0F,
                VSCROLL_TEX_W, topCapH, VSCROLL_TEX_W, VSCROLL_TEX_H);

        // 2. 展开中的宣纸画心（从画心底端向上裁切，模拟地轴卷着画纸向下铺开）
        int curBodyH = Math.round(bodyFullH * p);
        if (curBodyH > 0) {
            int srcV = topCapH + (bodyFullH - curBodyH);
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_VERTICAL_SCROLL,
                    drawX, drawY + topCapH, 0.0F, (float) srcV,
                    VSCROLL_TEX_W, curBodyH, VSCROLL_TEX_W, VSCROLL_TEX_H);
        }

        // 3. 底部紫檀地轴 + 朱红双流苏（紧贴画心下缘向下滚落）
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_VERTICAL_SCROLL,
                drawX, drawY + topCapH + curBodyH, 0.0F, (float) (topCapH + bodyFullH),
                VSCROLL_TEX_W, botCapH, VSCROLL_TEX_W, VSCROLL_TEX_H);
    }

    /**
     * 绘制「横卷古画」自中心向左右双轴真实展开动效（供法宝赐名等轻弹窗使用）。
     *
     * @param left 完整横卷左上角 X（宽 276）
     * @param top  完整横卷左上角 Y（高 136）
     */
    public static void drawUnrollingHorizontalScroll(DrawContext ctx, int left, int top, float progress) {
        float p = MathHelper.clamp(progress, 0.0F, 1.0F);
        int centerX = left + HSCROLL_TEX_W / 2;
        int maxHalf = (HSCROLL_TEX_W - HSCROLL_ROLLER_W * 2) / 2;
        int curHalf = Math.round(maxHalf * p);

        if (curHalf > 0) {
            int bodyW = curHalf * 2;
            int u = HSCROLL_TEX_W / 2 - curHalf;
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_HORIZONTAL_SCROLL,
                    centerX - curHalf, top, (float) u, 0.0F,
                    bodyW, HSCROLL_TEX_H, HSCROLL_TEX_W, HSCROLL_TEX_H);
        }

        // 左轴柄
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_HORIZONTAL_SCROLL,
                centerX - curHalf - HSCROLL_ROLLER_W, top, 0.0F, 0.0F,
                HSCROLL_ROLLER_W, HSCROLL_TEX_H, HSCROLL_TEX_W, HSCROLL_TEX_H);
        // 右轴柄
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_HORIZONTAL_SCROLL,
                centerX + curHalf, top, (float) (HSCROLL_TEX_W - HSCROLL_ROLLER_W), 0.0F,
                HSCROLL_ROLLER_W, HSCROLL_TEX_H, HSCROLL_TEX_W, HSCROLL_TEX_H);
    }

    /** 绘制古卷宣纸凹印物品槽（融入米黄宣纸，无生硬黑框）。 */
    public static void drawParchmentSlot(DrawContext ctx, int x, int y) {
        ctx.fill(x, y, x + 18, y + 18, 0x99BCA682);
        // 上左深墨褐凹影 + 下右暖宣纸微亮边
        ctx.fill(x, y, x + 18, y + 1, 0xCC7F6748);
        ctx.fill(x, y, x + 1, y + 18, 0xCC7F6748);
        ctx.fill(x + 1, y + 17, x + 18, y + 18, 0x99FFF2D6);
        ctx.fill(x + 17, y + 1, x + 18, y + 18, 0x99FFF2D6);
    }

    /** 绘制宣纸内嵌淡墨线框区域（带极细回纹角点）。 */
    public static void drawParchmentSubPanel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, 0x55D4BF98);
        drawBorder(ctx, x, y, w, h, 0x998C714E);
        // 四角小墨点
        ctx.fill(x + 2, y + 2, x + 4, y + 3, 0xAA6E5740);
        ctx.fill(x + w - 4, y + 2, x + w - 2, y + 3, 0xAA6E5740);
        ctx.fill(x + 2, y + h - 3, x + 4, y + h - 2, 0xAA6E5740);
        ctx.fill(x + w - 4, y + h - 3, x + w - 2, y + h - 2, 0xAA6E5740);
    }

    /** 绘制精致小菱形玉饰。 */
    public static void drawDiamond(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int span = r - Math.abs(dy);
            ctx.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, color);
        }
    }

    /** 绘制古风横分隔线（墨褐渐淡 + 中心朱砂/鎏金小菱）。 */
    public static void drawOrnamentalDivider(DrawContext ctx, int x, int y, int w, int color) {
        int mid = x + w / 2;
        int dim = (color & 0x00FFFFFF) | 0x33000000;
        ctx.fill(x, y, x + w, y + 1, dim);
        ctx.fill(x + w / 6, y, x + w - w / 6, y + 1, color);
        drawDiamond(ctx, mid, y, 2, 0xFFB87E1E);
    }

    /** 绘制宣纸墨韵进度条。 */
    public static void drawInkProgressBar(DrawContext ctx, int x, int y, int w, int h, float ratio,
                                          int fillStart, int fillEnd) {
        float clamped = MathHelper.clamp(ratio, 0.0F, 1.0F);
        ctx.fill(x, y, x + w, y + h, 0xAAC8B490);
        drawBorder(ctx, x - 1, y - 1, w + 2, h + 2, 0xCC7F6644);
        int fillW = Math.round(w * clamped);
        if (fillW > 0) {
            ctx.fillGradient(x, y, x + fillW, y + h, fillStart, fillEnd);
            if (h >= 3) {
                ctx.fill(x, y, x + fillW, y + 1, 0x55FFF8E6);
            }
        }
    }

    /**
     * 古卷印章风按钮（温润紫檀/朱砂/青黛印签质感，适配宣纸界面）。
     */
    public static void drawScrollButton(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h,
                                        Text label, int accent, boolean hovered, boolean enabled) {
        int topBg;
        int botBg;
        int border;
        int textColor;
        if (!enabled) {
            topBg = 0xB0C7B596;
            botBg = 0xB0B39F7E;
            border = 0xAA8B7658;
            textColor = 0xFF6B5A45;
        } else if (hovered) {
            topBg = 0xF06A3820;
            botBg = 0xF04A2414;
            border = BORDER_GOLD_BRIGHT;
            textColor = 0xFFFFF3D4;
        } else {
            topBg = 0xE64D2C1C;
            botBg = 0xE6361D12;
            border = (accent & 0x00FFFFFF) | 0xDD000000;
            textColor = 0xFFF5E6C8;
        }
        ctx.fillGradient(x, y, x + w, y + h, topBg, botBg);
        drawBorder(ctx, x, y, w, h, border);
        if (enabled) {
            ctx.fill(x + 1, y + 1, x + w - 1, y + 2, hovered ? 0x55FFF0C8 : 0x28FFF0C8);
            ctx.fill(x + 2, y + h / 2, x + 3, y + h / 2 + 1, border);
            ctx.fill(x + w - 3, y + h / 2, x + w - 2, y + h / 2 + 1, border);
        }
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (w - tw) / 2, y + (h - tr.fontHeight) / 2 + 1, textColor);
    }

    /** 给 RGB 或 ARGB 颜色应用透明度因子 [0..1]。 */
    public static int withAlpha(int argb, float alphaScale) {
        int baseA = (argb >>> 24) & 0xFF;
        if (baseA == 0) {
            baseA = 255;
        }
        int a = Math.max(0, Math.min(255, Math.round(baseA * alphaScale)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }
}
