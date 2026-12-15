package com.qingning.aura_recovery.client.ui;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.network.XianxiaBannerPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 顶部非遮挡「凌空宣纸水墨横批」通知渲染器：
 * <ul>
 *   <li>使用有机毛笔飞白宣纸贴图（{@code ink_banner_scroll.png}），彻底摆脱生硬矩形边框；</li>
 *   <li>展开时从中央如笔锋一挥/画卷铺展般向两侧丝滑展开，退场时如轻烟淡去；</li>
 *   <li>悬浮于屏幕顶部（{@code y = 10}），绝不遮挡画面中央准星与战斗视野。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class XianxiaBannerHudRenderer {

    private static final Identifier HUD_ID = Identifier.of(Aura_Recovery.MOD_ID, "xianxia_top_banner");
    private static final int TEX_W = 320;
    private static final int TEX_H = 48;
    private static final double EXPAND_MS = 340.0;
    private static final double FADE_OUT_MS = 460.0;

    private record BannerEntry(Text title, Text subtitle, int accentColor, long durationMs) {
    }

    private static final Deque<BannerEntry> QUEUE = new ArrayDeque<>();
    private static BannerEntry active = null;
    private static long activeStartedAtMs = 0L;

    /** 右上角独立「手记探索推进」宣纸提示队列（与中央横幅互不阻塞）。 */
    private static final Deque<BannerEntry> TOAST_QUEUE = new ArrayDeque<>();
    private static BannerEntry activeToast = null;
    private static long activeToastStartedAtMs = 0L;
    private static final double TOAST_SLIDE_MS = 280.0;

    private XianxiaBannerHudRenderer() {
    }

    public static void register() {
        HudElementRegistry.addLast(HUD_ID, XianxiaBannerHudRenderer::render);
    }

    public static void push(XianxiaBannerPayload payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            long durationMs = Math.max(2400L, payload.durationTicks() * 50L);
            BannerEntry entry = new BannerEntry(payload.title(), payload.subtitle(), payload.accentColor(), durationMs);
            boolean isCornerToast = (payload.accentColor() & 0xFF000000) == XianxiaBannerPayload.CORNER_TOAST_FLAG;
            Deque<BannerEntry> target = isCornerToast ? TOAST_QUEUE : QUEUE;
            if (target.size() >= 6) {
                target.pollFirst();
            }
            target.addLast(entry);
        });
    }

    public static void clear() {
        QUEUE.clear();
        active = null;
        TOAST_QUEUE.clear();
        activeToast = null;
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.options.hudHidden
                || client.currentScreen instanceof com.qingning.aura_recovery.world.origin.client.JiuzhouOriginScreen) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        renderCornerToast(ctx, client, now);

        if (active == null) {
            if (QUEUE.isEmpty()) {
                return;
            }
            active = QUEUE.pollFirst();
            activeStartedAtMs = now;
        }

        double elapsed = now - activeStartedAtMs;
        double totalMs = EXPAND_MS + active.durationMs() + FADE_OUT_MS;
        if (elapsed >= totalMs) {
            active = null;
            if (!QUEUE.isEmpty()) {
                active = QUEUE.pollFirst();
                activeStartedAtMs = now;
                elapsed = 0.0;
                totalMs = EXPAND_MS + active.durationMs() + FADE_OUT_MS;
            } else {
                return;
            }
        }

        float alpha;
        float expand;
        if (elapsed < EXPAND_MS) {
            float ease = XianxiaUiTheme.easeOutCubic(elapsed, EXPAND_MS);
            alpha = ease;
            expand = 0.15F + 0.85F * ease;
        } else if (elapsed > EXPAND_MS + active.durationMs()) {
            float t = (float) ((elapsed - EXPAND_MS - active.durationMs()) / FADE_OUT_MS);
            alpha = MathHelper.clamp(1.0F - t * t, 0.0F, 1.0F);
            expand = 1.0F;
        } else {
            alpha = 1.0F;
            expand = 1.0F;
        }

        if (alpha <= 0.02F) {
            return;
        }

        TextRenderer tr = client.textRenderer;
        boolean hasSubtitle = active.subtitle() != null && !active.subtitle().getString().isEmpty();
        int screenW = client.getWindow().getScaledWidth();
        int cx = screenW / 2;
        int y = 8 - Math.round((1.0F - alpha) * 5.0F);

        // 从中心向两侧真实铺展宣纸水墨横批（非缩放变形，而是按中轴裁切铺开！）
        int halfDrawW = Math.max(8, Math.round((TEX_W / 2.0F) * expand));
        int drawW = halfDrawW * 2;
        int u = TEX_W / 2 - halfDrawW;
        int drawX = cx - halfDrawW;

        int tint = XianxiaUiTheme.withAlpha(0xFFFFFFFF, alpha);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, XianxiaUiTheme.TEX_INK_BANNER,
                drawX, y, (float) u, 0.0F,
                drawW, TEX_H, TEX_W, TEX_H, tint);

        // 画卷展开过 75% 后墨字渐显（深暖墨色，在宣纸上清晰雅致）
        if (expand >= 0.72F) {
            float textAlpha = MathHelper.clamp((expand - 0.72F) / 0.28F, 0.0F, 1.0F) * alpha;
            if (textAlpha > 0.05F) {
                // 文字中心略微右移 4px，与左侧朱砂方印平衡构图
                int textCx = cx + 4;
                int titleW = tr.getWidth(active.title());
                // 用深浓墨褐 / 朱砂色确保在浅宣纸上高对比度可读
                int titleColor = XianxiaUiTheme.withAlpha(0xFF3A1F12, textAlpha);
                int titleY = hasSubtitle ? y + 13 : y + (TEX_H - tr.fontHeight) / 2;
                ctx.drawText(tr, active.title(), textCx - titleW / 2, titleY, titleColor, false);

                if (hasSubtitle) {
                    int subW = tr.getWidth(active.subtitle());
                    int subColor = XianxiaUiTheme.withAlpha(0xFF5D4632, textAlpha * 0.95F);
                    ctx.drawText(tr, active.subtitle(), textCx - subW / 2, y + 25, subColor, false);
                }
            }
        }
    }

    /** 右上角宣纸手记探索提示卡（从右缘轻盈滑入，不遮挡视野）。 */
    private static void renderCornerToast(DrawContext ctx, MinecraftClient client, long now) {
        if (activeToast == null) {
            if (TOAST_QUEUE.isEmpty()) {
                return;
            }
            activeToast = TOAST_QUEUE.pollFirst();
            activeToastStartedAtMs = now;
        }
        double elapsed = now - activeToastStartedAtMs;
        double totalMs = TOAST_SLIDE_MS + activeToast.durationMs() + FADE_OUT_MS;
        if (elapsed >= totalMs) {
            activeToast = null;
            if (!TOAST_QUEUE.isEmpty()) {
                activeToast = TOAST_QUEUE.pollFirst();
                activeToastStartedAtMs = now;
                elapsed = 0.0;
            } else {
                return;
            }
        }

        float alpha;
        float slide;
        if (elapsed < TOAST_SLIDE_MS) {
            float ease = XianxiaUiTheme.easeOutCubic(elapsed, TOAST_SLIDE_MS);
            alpha = ease;
            slide = 1.0F - ease;
        } else if (elapsed > TOAST_SLIDE_MS + activeToast.durationMs()) {
            float t = (float) ((elapsed - TOAST_SLIDE_MS - activeToast.durationMs()) / FADE_OUT_MS);
            alpha = MathHelper.clamp(1.0F - t * t, 0.0F, 1.0F);
            slide = t * 0.35F;
        } else {
            alpha = 1.0F;
            slide = 0.0F;
        }
        if (alpha <= 0.02F) {
            return;
        }

        TextRenderer tr = client.textRenderer;
        int titleW = tr.getWidth(activeToast.title());
        boolean hasSub = activeToast.subtitle() != null && !activeToast.subtitle().getString().isEmpty();
        int subW = hasSub ? tr.getWidth(activeToast.subtitle()) : 0;
        int toastW = Math.clamp(Math.max(titleW, subW) + 28, 152, 236);
        int toastH = hasSub ? 34 : 22;

        int screenW = client.getWindow().getScaledWidth();
        int x = screenW - toastW - 10 + Math.round(slide * (toastW + 18));
        int y = 10;
        int accent = 0xFF000000 | (activeToast.accentColor() & 0x00FFFFFF);

        // 温润宣纸底 + 紫檀描边 + 左侧朱砂/青翠色条
        ctx.fill(x + 2, y + 2, x + toastW + 2, y + toastH + 2, XianxiaUiTheme.withAlpha(0x55181008, alpha));
        ctx.fill(x, y, x + toastW, y + toastH, XianxiaUiTheme.withAlpha(0xF2F3EAD6, alpha));
        XianxiaUiTheme.drawBorder(ctx, x, y, toastW, toastH, XianxiaUiTheme.withAlpha(0xCC9A7B52, alpha));
        ctx.fill(x + 1, y + 1, x + 5, y + toastH - 1, XianxiaUiTheme.withAlpha(accent, alpha));
        XianxiaUiTheme.drawDiamond(ctx, x + 12, y + toastH / 2, 2, XianxiaUiTheme.withAlpha(accent, alpha));

        int textX = x + 20;
        int maxTextW = toastW - 26;
        String tStr = tr.trimToWidth(activeToast.title().getString(), maxTextW);
        ctx.drawText(tr, tStr, textX, hasSub ? y + 6 : y + 7,
                XianxiaUiTheme.withAlpha(XianxiaUiTheme.INK_TITLE, alpha), false);
        if (hasSub) {
            String sStr = tr.trimToWidth(activeToast.subtitle().getString(), maxTextW);
            ctx.drawText(tr, sStr, textX, y + 19,
                    XianxiaUiTheme.withAlpha(XianxiaUiTheme.INK_MUTED, alpha), false);
        }
    }
}
