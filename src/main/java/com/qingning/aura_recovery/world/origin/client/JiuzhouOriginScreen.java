package com.qingning.aura_recovery.world.origin.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.network.ChooseOriginRegionPayload;
import com.qingning.aura_recovery.world.biome.JiuzhouRegion;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 全屏沉浸式淡鹅黄宣纸《九州堪舆图 · 入世择州》开局演出与选州界面：
 * <ol>
 *   <li>{@link Phase#TITLE_INTRO}：100% 不透明玄墨黑屏，缓缓浮现美体像素书法「灵气复苏」大标题，
 *       静谧展示约 3.8 秒后由玩家点击或按空格/回车亲自展开画卷；</li>
 *   <li>{@link Phase#SCROLL_UNROLL}：一卷温润的淡鹅黄古宣长卷从屏幕右侧缓缓向左展开，实时裁剪揭示全屏堪舆图；</li>
 *   <li>{@link Phase#MAP_SELECT}：全屏淡鹅黄熟宣青绿山水舆图，融合「点一州观一州气象」动态粒子与滤镜、
 *       中州天枢缓转星环、八角云耳古玉佩、点击灵脉水波纹 + 五声音阶泛音、右侧竖幅题跋卷轴与风物小玉签；</li>
 *   <li>{@link Phase#FADE_OUT}：朱砂「启程」大印盖落并淡出，降临所选大州。</li>
 * </ol>
 */
@Environment(EnvType.CLIENT)
public class JiuzhouOriginScreen extends Screen {

    private static final Identifier ATLAS_BG =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/jiuzhou_atlas_bg.png");
    private static final Identifier TITLE_ART =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/title_aura_recovery.png");
    private static final Identifier NODE_NORMAL =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/jiuzhou_node_normal.png");
    private static final Identifier NODE_HOVER =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/jiuzhou_node_hover.png");
    private static final Identifier NODE_SELECTED =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/jiuzhou_node_selected.png");
    private static final Identifier DETAIL_SCROLL =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/jiuzhou_detail_scroll.png");

    // 宣纸古籍墨色体系
    private static final int INK_DARK = 0x2A2116;
    private static final int INK_SUB = 0x5E4B32;
    private static final int INK_MUTED = 0x7A6648;
    private static final int INK_JADE = 0x266B5F;
    private static final int INK_CINNABAR = 0xA82E24;
    private static final int INK_BRONZE = 0x9B7944;

    private static final double TITLE_FADE_IN_MS = 1650.0;
    private static final double TITLE_READY_MS = 3800.0;
    private static final double SCROLL_UNROLL_MS = 1480.0;
    private static final double EXIT_FADE_MS = 720.0;

    private enum Phase {
        TITLE_INTRO,
        SCROLL_UNROLL,
        MAP_SELECT,
        FADE_OUT
    }

    private record Ripple(int cx, int cy, long startMs, int rgb) {
    }

    private final boolean firstJoin;
    private final long openMs;
    private long phaseStartMs;
    private long lastFrameMs;

    private Phase phase;
    private boolean titleFastForwarded = false;
    private boolean playedMidChime = false;
    private boolean submitted = false;

    private JiuzhouRegion selected = JiuzhouRegion.QINGYA;
    private final float[] hoverAnim = new float[JiuzhouRegion.values().length];
    private float confirmHoverAnim = 0.0F;

    // 氛围染色平滑插值（点一州、观一州气象）
    private float atmosR = 95.0F;
    private float atmosG = 184.0F;
    private float atmosB = 166.0F;
    private final List<Ripple> ripples = new ArrayList<>();

    // 动态自适应布局参数
    private int mapCenterX;
    private int mapCenterY;
    private int ringRadiusX;
    private int ringRadiusY;
    private int nodeW;
    private int nodeH;
    private int centerNodeW;
    private int centerNodeH;

    private int sideX;
    private int sideY;
    private int sideW;
    private int sideH;

    private int btnX;
    private int btnY;
    private int btnW;
    private int btnH;

    public JiuzhouOriginScreen(boolean firstJoin) {
        super(Text.translatable("screen.aura_recovery.jiuzhou_origin.title"));
        this.firstJoin = firstJoin;
        this.openMs = Util.getMeasuringTimeMs();
        this.phaseStartMs = this.openMs;
        this.lastFrameMs = this.openMs;
        this.phase = Phase.TITLE_INTRO;
    }

    @Override
    protected void init() {
        super.init();
        this.sideW = MathHelper.clamp((int) (this.width * 0.34F), 166, 248);
        this.sideH = MathHelper.clamp(this.height - 44, 194, 308);
        this.sideX = this.width - this.sideW - Math.max(14, (int) (this.width * 0.036F));
        this.sideY = (this.height - this.sideH) / 2;

        int mapAreaW = this.sideX - 20;
        this.mapCenterX = 14 + mapAreaW / 2;
        this.mapCenterY = this.height / 2 + 8;

        this.nodeW = MathHelper.clamp(mapAreaW / 5, 50, 66);
        this.nodeH = MathHelper.clamp(this.height / 7, 29, 38);
        // 中州「青崖州」略大一圈，居中驭八方成为天枢阵眼
        this.centerNodeW = Math.round(this.nodeW * 1.15F);
        this.centerNodeH = Math.round(this.nodeH * 1.15F);

        this.ringRadiusX = Math.max(this.nodeW + 20, Math.min(mapAreaW / 2 - this.nodeW / 2 - 14, 122));
        this.ringRadiusY = Math.max(this.nodeH + 16, Math.min((this.height - 94) / 2 - this.nodeH / 2, 94));

        // 按钮放在竖幅卷轴内芯底部（避开下方紫檀木轴杆）
        this.btnW = this.sideW - 42;
        this.btnH = 22;
        this.btnX = this.sideX + (this.sideW - this.btnW) / 2;
        this.btnY = this.sideY + this.sideH - this.btnH - 22;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        // 禁止按 ESC 或其他按键中途退出，必须选定大州并点击「踏入此州」启程
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // 禁用原版 GUI 半透明模糊，由下方 100% 不透明幕布彻底接管
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        float dt = Math.min(0.1F, Math.max(0.001F, (now - this.lastFrameMs) / 1000.0F));
        this.lastFrameMs = now;

        // 0. 最底层 100% 不透明纯黑底，彻底隔绝底层世界与玩家 HUD / 快捷栏
        ctx.fill(0, 0, this.width, this.height, 0xFF06080A);

        switch (this.phase) {
            case TITLE_INTRO -> renderTitleIntro(ctx, now);
            case SCROLL_UNROLL -> renderScrollUnroll(ctx, mouseX, mouseY, now, dt);
            case MAP_SELECT -> {
                updateDynamicState(mouseX, mouseY, dt);
                renderAtlasWorkspace(ctx, mouseX, mouseY, now, 1.0F);
            }
            case FADE_OUT -> renderExitTransition(ctx, mouseX, mouseY, now);
        }
    }

    // -------------------------------------------------------------------------
    // 阶段一：玄墨黑屏缓缓浮现美体像素「灵气复苏」标题
    // -------------------------------------------------------------------------
    private void renderTitleIntro(DrawContext ctx, long nowMs) {
        double elapsed = nowMs - this.phaseStartMs;
        double effectiveElapsed = this.titleFastForwarded ? Math.max(elapsed, TITLE_READY_MS) : elapsed;
        double sec = (nowMs - this.openMs) / 1000.0;

        float dustAppear = MathHelper.clamp((float) (effectiveElapsed / 1400.0), 0.0F, 1.0F);
        for (int i = 0; i < 28; i++) {
            double px = ((i * 73.1 + Math.sin(sec * 0.45 + i) * 18.0) % (this.width + 20) + (this.width + 20)) % (this.width + 20) - 10;
            double py = ((i * 41.9 - sec * (6.0 + (i % 4) * 2.4)) % (this.height + 20) + (this.height + 20)) % (this.height + 20) - 10;
            float twinkle = 0.25F + 0.75F * (0.5F + 0.5F * MathHelper.sin((float) (sec * 1.9 + i * 1.1)));
            int col = (i % 3 == 0) ? 0x6FE6D0 : 0xEED089;
            int sz = (i % 5 == 0) ? 2 : 1;
            ctx.fill((int) px, (int) py, (int) px + sz, (int) py + sz, withAlpha(col, twinkle * 0.48F * dustAppear));
        }

        renderTitleContent(ctx, effectiveElapsed, sec, 1.0F, true);
    }

    private void renderTitleContent(DrawContext ctx, double effectiveElapsed, double sec, float masterAlpha, boolean showPrompt) {
        float fadeIn = easeOutCubic(MathHelper.clamp((float) (effectiveElapsed / TITLE_FADE_IN_MS), 0.0F, 1.0F));
        float alpha = fadeIn * masterAlpha;
        if (alpha <= 0.02F) {
            return;
        }

        int cx = this.width / 2;
        int cy = this.height / 2;

        float breath = 0.85F + 0.15F * MathHelper.sin((float) (sec * 1.6));
        for (int r = 4; r >= 1; r--) {
            int rw = 54 + r * 26;
            int rh = 18 + r * 11;
            ctx.fill(cx - rw, cy - 10 - rh, cx + rw, cy - 10 + rh,
                    withAlpha(0x284C48, 0.055F * alpha * breath));
        }

        float lineProg = easeOutCubic(MathHelper.clamp((float) ((effectiveElapsed - 240.0) / 1200.0), 0.0F, 1.0F));
        int lineHalf = Math.round(118.0F * lineProg);
        if (lineHalf > 2) {
            ctx.fill(cx - lineHalf, cy + 28, cx + lineHalf, cy + 29, withAlpha(0xDFC078, alpha * 0.68F));
            ctx.fill(cx - lineHalf - 4, cy + 28, cx - lineHalf, cy + 29, withAlpha(0x74D8C6, alpha * 0.42F));
            ctx.fill(cx + lineHalf, cy + 28, cx + lineHalf + 4, cy + 29, withAlpha(0x74D8C6, alpha * 0.42F));
        }

        // 古风美体像素书法标题「灵气复苏」（含右侧朱砂小印，无下方小字）
        int titleW = MathHelper.clamp((int) (this.width * 0.46F), 184, 274);
        int titleH = Math.round(titleW * (136.0F / 456.0F));
        int floatY = Math.round((1.0F - fadeIn) * 7.0F);
        int tx = cx - titleW / 2;
        int ty = cy - titleH / 2 - 10 + floatY;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TITLE_ART,
                tx, ty, 0.0F, 0.0F, titleW, titleH, titleW, titleH, withAlpha(0xFFFFFF, alpha));

        if (showPrompt && effectiveElapsed >= TITLE_READY_MS) {
            float promptAppear = MathHelper.clamp((float) ((effectiveElapsed - TITLE_READY_MS) / 650.0), 0.0F, 1.0F);
            float pulse = 0.55F + 0.45F * (0.5F + 0.5F * MathHelper.sin((float) (sec * 2.8)));
            float pa = promptAppear * pulse * masterAlpha;
            Text prompt = Text.literal("✦  点击画面 或 按 [空格] · 展开九州堪舆图  ✦");
            int pw = this.textRenderer.getWidth(prompt);
            ctx.drawText(this.textRenderer, prompt, cx - pw / 2, this.height - 38, withAlpha(0xE8CF90, pa), false);
        }
    }

    // -------------------------------------------------------------------------
    // 阶段二：淡鹅黄古宣长卷自右向左滚动展开，撕开暗夜
    // -------------------------------------------------------------------------
    private void renderScrollUnroll(DrawContext ctx, int mouseX, int mouseY, long nowMs, float dt) {
        double elapsed = nowMs - this.phaseStartMs;
        float progress = MathHelper.clamp((float) (elapsed / SCROLL_UNROLL_MS), 0.0F, 1.0F);
        float eased = easeInOutCubic(progress);

        if (!this.playedMidChime && progress >= 0.42F) {
            this.playedMidChime = true;
            if (this.client != null && this.client.player != null) {
                this.client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.55F, 1.12F);
            }
        }

        double sec = (nowMs - this.openMs) / 1000.0;
        float titleFade = MathHelper.clamp(1.0F - progress * 1.15F, 0.0F, 1.0F);
        if (titleFade > 0.02F) {
            renderTitleContent(ctx, TITLE_READY_MS, sec, titleFade, false);
        }

        int unrollX = Math.round(MathHelper.lerp(eased, this.width + 26.0F, -34.0F));
        int clipLeft = Math.max(0, unrollX);

        updateDynamicState(mouseX, mouseY, dt);
        if (clipLeft < this.width) {
            ctx.enableScissor(clipLeft, 0, this.width, this.height);
            renderAtlasWorkspace(ctx, mouseX, mouseY, nowMs, 1.0F);

            // 紧贴卷轴内侧的宣纸弯曲暖暗过渡
            int curlShadowW = 28;
            for (int dx = 0; dx < curlShadowW; dx++) {
                int sx = clipLeft + dx;
                if (sx >= this.width) {
                    break;
                }
                float t = dx / (float) curlShadowW;
                float dark = (1.0F - t) * (1.0F - t) * 0.44F;
                ctx.fill(sx, 0, sx + 1, this.height, withAlpha(0x3D2D1B, dark));
            }
            ctx.disableScissor();
        }

        drawScrollRoller(ctx, unrollX, progress, sec);

        if (progress >= 1.0F) {
            this.phase = Phase.MAP_SELECT;
            this.phaseStartMs = nowMs;
        }
    }

    private void drawScrollRoller(DrawContext ctx, int rollCenterX, float progress, double sec) {
        int rollRadius = Math.round(MathHelper.lerp(progress, 15.0F, 6.5F));
        int left = rollCenterX - rollRadius;
        int right = rollCenterX + rollRadius;
        int topY = 8;
        int botY = this.height - 8;

        // 落在黑屏上的柔和长投影
        int shadowW = 24;
        for (int i = 0; i < shadowW; i++) {
            float t = 1.0F - (i / (float) shadowW);
            ctx.fill(left - i - 1, 0, left - i, this.height, withAlpha(0x000000, t * t * 0.72F));
        }

        // 温润淡鹅黄熟宣卷纸圆筒（越展越细）
        int rollW = Math.max(4, right - left);
        for (int dx = 0; dx < rollW; dx++) {
            float u = dx / (float) (rollW - 1);
            float lit = MathHelper.sin(u * MathHelper.PI);
            float spec = (float) Math.pow(Math.max(0.0F, 1.0F - Math.abs(u - 0.36F) * 3.2F), 2.0);
            int r = Math.clamp(Math.round(145 + lit * 88 + spec * 24), 0, 255);
            int g = Math.clamp(Math.round(130 + lit * 86 + spec * 22), 0, 255);
            int b = Math.clamp(Math.round(96 + lit * 76 + spec * 18), 0, 255);
            ctx.fill(left + dx, topY, left + dx + 1, botY, 0xFF000000 | (r << 16) | (g << 8) | b);
        }

        ctx.fill(left, topY, left + 1, botY, 0xFF6B5334);
        ctx.fill(right - 1, topY, right, botY, 0xFF9C7E4D);
        int stripeCount = Math.max(2, rollRadius / 4);
        for (int s = 1; s <= stripeCount; s++) {
            int sx = left + Math.round((rollW * s) / (float) (stripeCount + 1));
            ctx.fill(sx, topY + 6, sx + 1, botY - 6, 0x336B5030);
        }

        // 上下紫檀木鎏金轴头
        int rodHalfW = Math.max(3, rollRadius - 2);
        ctx.fill(rollCenterX - rodHalfW - 1, 0, rollCenterX + rodHalfW + 1, topY + 2, 0xFF4A251B);
        ctx.fill(rollCenterX - rodHalfW + 1, 0, rollCenterX - rodHalfW + 3, topY + 2, 0xFF8A4B35);
        ctx.fill(rollCenterX - rodHalfW - 2, topY - 2, rollCenterX + rodHalfW + 2, topY + 2, 0xFFE5C476);

        ctx.fill(rollCenterX - rodHalfW - 1, botY - 2, rollCenterX + rodHalfW + 1, this.height, 0xFF4A251B);
        ctx.fill(rollCenterX - rodHalfW + 1, botY - 2, rollCenterX - rodHalfW + 3, this.height, 0xFF8A4B35);
        ctx.fill(rollCenterX - rodHalfW - 2, botY - 2, rollCenterX + rodHalfW + 2, botY + 2, 0xFFE5C476);

        // 随滚动向后轻摆的朱红金穗丝绦
        int ribbonOriginY = this.height / 2;
        for (int seg = 0; seg < 16; seg++) {
            float t = seg / 15.0F;
            int rx = right + seg * 2;
            int ry = ribbonOriginY + Math.round(MathHelper.sin((float) (sec * 9.0 - seg * 0.45)) * (3.5F * t) + t * 14.0F);
            int col = (seg >= 13) ? 0xFFE8C872 : 0xFFB82B22;
            ctx.fill(rx, ry, rx + 3, ry + 2, withAlpha(col, 0.92F * (1.0F - t * 0.25F)));
        }

        // 沿轴杆飘洒的金砂灵粉
        for (int i = 0; i < 22; i++) {
            float seed = i * 17.3F;
            float drift = (float) ((sec * 42.0 + seed * 5.0) % 44.0);
            int px = right + Math.round(drift) + (i % 5) * 3;
            int py = Math.round(((i + 0.5F) / 22.0F) * this.height + MathHelper.sin((float) (sec * 4.5 + i)) * 9.0F);
            float pAlpha = MathHelper.clamp(1.0F - drift / 44.0F, 0.0F, 1.0F);
            int col = (i % 3 == 0) ? 0x2F8A7B : 0xD49B38;
            int sz = (i % 4 == 0) ? 2 : 1;
            ctx.fill(px, py, px + sz, py + sz, withAlpha(col, pAlpha * 0.78F));
        }
    }

    // -------------------------------------------------------------------------
    // 阶段三：全屏淡鹅黄宣纸《九州堪舆图》+ 五大点睛特效
    // -------------------------------------------------------------------------
    private void renderAtlasWorkspace(DrawContext ctx, int mouseX, int mouseY, long nowMs, float alpha) {
        double sec = (nowMs - this.openMs) / 1000.0;

        // 1. 全屏不透明淡鹅黄宣纸青绿山水底图
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ATLAS_BG,
                0, 0, 0.0F, 0.0F, this.width, this.height, this.width, this.height);

        // 2. 点睛①：「点一州，观一州气象」——柔和意境色染 + 专属天象粒子
        int atmosRgb = ((Math.round(this.atmosR) & 0xFF) << 16)
                | ((Math.round(this.atmosG) & 0xFF) << 8)
                | (Math.round(this.atmosB) & 0xFF);
        ctx.fill(0, 0, this.width, this.height, withAlpha(atmosRgb, 0.065F * alpha));
        drawDriftingMistLayers(ctx, sec, alpha);
        drawRegionWeatherParticles(ctx, sec, alpha);

        // 3. 顶部雅致堪舆卷题（古籍浓墨 + 朱砂小菱点 + 古铜笔锋横线）
        Text header = Text.translatable("screen.aura_recovery.jiuzhou_origin.header");
        int hw = this.textRenderer.getWidth(header);
        ctx.drawText(this.textRenderer, header, this.mapCenterX - hw / 2, 18, withAlpha(INK_DARK, alpha), false);
        ctx.fill(this.mapCenterX - hw / 2 - 18, 30, this.mapCenterX + hw / 2 + 18, 31, withAlpha(INK_BRONZE, 0.72F * alpha));
        ctx.fill(this.mapCenterX - hw / 2 - 22, 29, this.mapCenterX - hw / 2 - 19, 32, withAlpha(INK_CINNABAR, 0.85F * alpha));
        ctx.fill(this.mapCenterX + hw / 2 + 19, 29, this.mapCenterX + hw / 2 + 22, 32, withAlpha(INK_CINNABAR, 0.85F * alpha));

        // 4. 点睛⑤：中州「青崖州」天枢阵眼缓转细金星环 + 八方灵脉连线与流光
        drawCentralOrbitRing(ctx, sec, alpha);
        drawCompassRingLines(ctx, sec, alpha);

        // 5. 点睛③：点击选州时的「灵脉水波纹」扩散圈
        drawClickRipples(ctx, nowMs, alpha);

        // 6. 九大州「淡鹅黄八角云耳古玉佩」节点
        JiuzhouRegion[] regions = JiuzhouRegion.values();
        for (int i = 0; i < regions.length; i++) {
            JiuzhouRegion region = regions[i];
            int[] rect = nodeRect(region);
            drawRegionNode(ctx, region, rect[0], rect[1], rect[2], rect[3], this.hoverAnim[i], sec, alpha);
        }

        // 7. 点睛② & ④：右侧古风淡鹅黄宣纸竖幅题跋卷轴 + 州域风物小玉签
        drawDetailScrollPanel(ctx, sec, alpha);
    }

    private void drawDriftingMistLayers(DrawContext ctx, double sec, float alpha) {
        for (int i = 0; i < 4; i++) {
            int bandW = Math.max(96, this.width / 3 + i * 32);
            int bandH = 12 + (i % 2) * 6;
            double speed = 9.0 + i * 4.2;
            int bx = (int) (((sec * speed + i * 190.0) % (this.width + bandW)) - bandW);
            int by = (int) (this.height * (0.58 + i * 0.095) + Math.sin(sec * 0.6 + i) * 5.0);
            float baseA = (0.14F - i * 0.02F) * alpha;
            int col = (i % 2 == 0) ? 0xFAF4E1 : 0xEFE7CE;
            ctx.fill(bx, by, bx + bandW, by + bandH, withAlpha(col, baseA * 0.45F));
            ctx.fill(bx + bandW / 6, by + 2, bx + bandW - bandW / 6, by + bandH - 2, withAlpha(col, baseA * 0.78F));
            ctx.fill(bx + bandW / 3, by + 4, bx + bandW - bandW / 3, by + bandH - 4, withAlpha(col, baseA));
        }
    }

    /** 点睛①：根据当前选中大州绘制专属天地气象粒子。 */
    private void drawRegionWeatherParticles(DrawContext ctx, double sec, float alpha) {
        int count = 32;
        for (int i = 0; i < count; i++) {
            double px;
            double py;
            int sz = (i % 4 == 0) ? 2 : 1;
            int col;
            float pAlpha;

            switch (this.selected) {
                case XUANSHUANG -> {
                    // 玄霜州：冷蓝霜雪缓缓飘落
                    px = ((i * 83.7 + Math.sin(sec * 1.1 + i) * 16.0 - sec * 6.0) % (this.width + 20) + (this.width + 20)) % (this.width + 20) - 10;
                    py = ((i * 47.3 + sec * (16.0 + (i % 4) * 4.5)) % (this.height + 20)) - 10;
                    col = (i % 3 == 0) ? 0x6AAED8 : 0xFFFFFF;
                    pAlpha = 0.68F;
                }
                case DANXIA -> {
                    // 丹霞州：赤金丹霞火星缓缓升腾
                    px = ((i * 91.3 + Math.sin(sec * 1.6 + i) * 12.0) % (this.width + 20) + (this.width + 20)) % (this.width + 20) - 10;
                    py = ((i * 59.1 - sec * (14.0 + (i % 4) * 4.0)) % (this.height + 20) + (this.height + 20)) % (this.height + 20) - 10;
                    col = (i % 2 == 0) ? 0xD94E34 : 0xE69B38;
                    pAlpha = 0.64F;
                }
                case YOUHUANG -> {
                    // 幽篁州：翠绿竹叶随风斜飘
                    px = ((i * 77.3 + sec * (18.0 + (i % 3) * 5.0)) % (this.width + 20)) - 10;
                    py = ((i * 61.9 + sec * (9.0 + (i % 4) * 2.5) + Math.sin(sec * 2.0 + i) * 7.0) % (this.height + 20)) - 10;
                    col = (i % 3 == 0) ? 0x3D8A5A : 0x62A872;
                    pAlpha = 0.62F;
                    ctx.fill((int) px, (int) py, (int) px + 3, (int) py + 1, withAlpha(col, pAlpha * alpha));
                    continue;
                }
                case KUMAI -> {
                    // 枯脉州：苍凉赭黄风沙斜吹
                    px = ((i * 89.1 - sec * (28.0 + (i % 4) * 6.0)) % (this.width + 20) + (this.width + 20)) % (this.width + 20) - 10;
                    py = ((i * 43.7 + sec * 5.0) % (this.height + 20)) - 10;
                    col = (i % 2 == 0) ? 0xA6844E : 0x8C6B3C;
                    pAlpha = 0.56F;
                    ctx.fill((int) px, (int) py, (int) px + 3, (int) py + 1, withAlpha(col, pAlpha * alpha));
                    continue;
                }
                case QINGLIN -> {
                    // 青霖州：细密金雨丝/甘霖微芒
                    px = ((i * 67.7 - sec * 6.0) % (this.width + 20) + (this.width + 20)) % (this.width + 20) - 10;
                    py = ((i * 51.3 + sec * (34.0 + (i % 3) * 8.0)) % (this.height + 20)) - 10;
                    col = (i % 3 == 0) ? 0x4CA692 : 0xC9983A;
                    pAlpha = 0.52F;
                    ctx.fill((int) px, (int) py, (int) px + 1, (int) py + 4, withAlpha(col, pAlpha * alpha));
                    continue;
                }
                case YUNMENG, CANGMING -> {
                    // 云梦/沧溟：碧波水汽光点缓缓浮游
                    px = ((i * 97.3 + sec * (8.0 + (i % 4) * 2.5)) % (this.width + 20)) - 10;
                    py = ((i * 53.7 - sec * (5.0 + (i % 3) * 1.8) + Math.sin(sec + i) * 6.0) % (this.height + 20) + (this.height + 20)) % (this.height + 20) - 10;
                    col = (this.selected == JiuzhouRegion.YUNMENG) ? 0x399E96 : 0x4B84B0;
                    pAlpha = 0.58F;
                }
                case YOUWU -> {
                    // 幽雾州：幽冷青灰雾灵光点慢飘
                    px = ((i * 81.9 + Math.sin(sec * 0.7 + i) * 22.0) % (this.width + 20) + (this.width + 20)) % (this.width + 20) - 10;
                    py = ((i * 49.1 - sec * 4.5) % (this.height + 20) + (this.height + 20)) % (this.height + 20) - 10;
                    col = (i % 2 == 0) ? 0x697D96 : 0x8A7BA0;
                    pAlpha = 0.55F;
                }
                default -> {
                    // 青崖州：青碧灵叶与清雅剑意金尘
                    px = ((i * 97.3 + sec * (10.0 + (i % 5) * 2.2)) % (this.width + 20)) - 10;
                    py = ((i * 53.7 - sec * (4.8 + (i % 4) * 1.5)) % (this.height + 20) + (this.height + 20)) % (this.height + 20) - 10;
                    col = (i % 3 == 0) ? 0x2F8D7D : 0xC6953B;
                    pAlpha = 0.58F;
                }
            }
            float twinkle = 0.45F + 0.55F * (0.5F + 0.5F * MathHelper.sin((float) (sec * 2.1 + i * 1.3)));
            ctx.fill((int) px, (int) py, (int) px + sz, (int) py + sz, withAlpha(col, twinkle * pAlpha * alpha));
        }
    }

    /** 点睛⑤：中州「青崖州」外围缓转细金天枢星环。 */
    private void drawCentralOrbitRing(DrawContext ctx, double sec, float alpha) {
        double rx = this.centerNodeW * 0.76;
        double ry = this.centerNodeH * 0.88;
        int dots = 16;
        double baseAngle = sec * 0.28;
        for (int i = 0; i < dots; i++) {
            double ang = baseAngle + i * (Math.PI * 2.0 / dots);
            int x = this.mapCenterX + (int) Math.round(Math.cos(ang) * rx);
            int y = this.mapCenterY + (int) Math.round(Math.sin(ang) * ry);
            boolean major = (i % 4 == 0);
            int col = major ? INK_CINNABAR : INK_BRONZE;
            float a = (major ? 0.82F : 0.52F) * alpha;
            int sz = major ? 2 : 1;
            ctx.fill(x, y, x + sz, y + sz, withAlpha(col, a));
        }
    }

    private void drawCompassRingLines(DrawContext ctx, double sec, float alpha) {
        for (JiuzhouRegion r : JiuzhouRegion.values()) {
            if (r == JiuzhouRegion.QINGYA) {
                continue;
            }
            int[] target = nodeCenter(r);
            boolean active = (r == this.selected);
            int steps = 14;
            for (int s = 2; s < steps - 1; s++) {
                float t = s / (float) steps;
                int x = Math.round(MathHelper.lerp(t, this.mapCenterX, target[0]));
                int y = Math.round(MathHelper.lerp(t, this.mapCenterY, target[1]));
                float pulse = active ? (0.68F + 0.32F * MathHelper.sin((float) (sec * 5.2 - s * 0.55))) : 0.42F;
                int rgb = active ? darkenForParchment(r.accentColor()) : INK_BRONZE;
                ctx.fill(x, y, x + (active ? 2 : 1), y + (active ? 2 : 1), withAlpha(rgb, pulse * alpha));
            }
            if (active) {
                float flowT = (float) ((sec * 0.75) % 1.0);
                int fx = Math.round(MathHelper.lerp(flowT, this.mapCenterX, target[0]));
                int fy = Math.round(MathHelper.lerp(flowT, this.mapCenterY, target[1]));
                int rgb = darkenForParchment(r.accentColor());
                ctx.fill(fx - 2, fy - 2, fx + 3, fy + 3, withAlpha(rgb, 0.35F * alpha));
                ctx.fill(fx - 1, fy - 1, fx + 2, fy + 2, withAlpha(INK_CINNABAR, 0.92F * alpha));
            }
        }
    }

    /** 点睛③：点击选州时的两重灵脉水波纹扩散。 */
    private void drawClickRipples(DrawContext ctx, long nowMs, float alpha) {
        Iterator<Ripple> it = this.ripples.iterator();
        while (it.hasNext()) {
            Ripple rp = it.next();
            float p = (float) ((nowMs - rp.startMs()) / 850.0);
            if (p >= 1.0F) {
                it.remove();
                continue;
            }
            float eased = easeOutCubic(p);
            float fade = (1.0F - p) * (1.0F - p) * alpha;
            drawEllipseRing(ctx, rp.cx(), rp.cy(), 18.0 + eased * 44.0, 12.0 + eased * 30.0, 32, withAlpha(rp.rgb(), fade * 0.85F));
            if (p > 0.14F) {
                float p2 = (p - 0.14F) / 0.86F;
                float e2 = easeOutCubic(p2);
                float f2 = (1.0F - p2) * (1.0F - p2) * alpha;
                drawEllipseRing(ctx, rp.cx(), rp.cy(), 14.0 + e2 * 36.0, 10.0 + e2 * 24.0, 28, withAlpha(INK_BRONZE, f2 * 0.65F));
            }
        }
    }

    private static void drawEllipseRing(DrawContext ctx, int cx, int cy, double rx, double ry, int segs, int argb) {
        for (int i = 0; i < segs; i++) {
            double ang = i * (Math.PI * 2.0 / segs);
            int x = cx + (int) Math.round(Math.cos(ang) * rx);
            int y = cy + (int) Math.round(Math.sin(ang) * ry);
            ctx.fill(x, y, x + 2, y + 2, argb);
        }
    }

    private void drawRegionNode(DrawContext ctx, JiuzhouRegion region, int x, int y, int w, int h,
                                float hover, double sec, float alpha) {
        boolean isSelected = region == this.selected;
        int accentRgb = darkenForParchment(region.accentColor());

        int lift = Math.round(hover * 2.5F + (isSelected ? (0.8F * MathHelper.sin((float) (sec * 3.0))) : 0.0F));
        int dy = y - lift;

        int padX = 11;
        int padY = 9;
        int drawX = x - padX;
        int drawY = dy - padY;
        int drawW = w + padX * 2;
        int drawH = h + padY * 2;

        Identifier tex = isSelected ? NODE_SELECTED : (hover > 0.25F ? NODE_HOVER : NODE_NORMAL);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex,
                drawX, drawY, 0.0F, 0.0F, drawW, drawH, drawW, drawH, withAlpha(0xFFFFFF, alpha));

        // 顶部灵珠冠顶镶嵌本州专属灵脉色珠
        int gemCx = x + w / 2;
        int gemCy = dy - 1;
        float gemPulse = isSelected ? (0.78F + 0.22F * MathHelper.sin((float) (sec * 4.2))) : (0.65F + 0.30F * hover);
        ctx.fill(gemCx - 2, gemCy - 1, gemCx + 2, gemCy + 2, withAlpha(accentRgb, gemPulse * 0.42F * alpha));
        ctx.fill(gemCx - 1, gemCy, gemCx + 1, gemCy + 1, withAlpha(accentRgb, alpha));

        // 方位小字（宣纸古墨/石青）
        Text dirTxt = Text.translatable(region.directionKey());
        int dw = this.textRenderer.getWidth(dirTxt);
        ctx.drawText(this.textRenderer, dirTxt, x + (w - dw) / 2, dy + 6,
                withAlpha(isSelected ? INK_CINNABAR : (hover > 0.3F ? INK_JADE : INK_MUTED), alpha), false);

        // 州名主字（浓墨清晰醒目）
        Text nameTxt = Text.translatable(region.nameKey());
        int nw = this.textRenderer.getWidth(nameTxt);
        ctx.drawText(this.textRenderer, nameTxt, x + (w - nw) / 2, dy + h - 14,
                withAlpha(isSelected ? INK_DARK : 0x3A2E1E, alpha), false);
    }

    /** 点睛② & ④：右侧淡鹅黄宣纸竖幅题跋卷轴 + 州域风物小玉签。 */
    private void drawDetailScrollPanel(DrawContext ctx, double sec, float alpha) {
        int x = this.sideX;
        int y = this.sideY;
        int w = this.sideW;
        int h = this.sideH;
        int accentInk = darkenForParchment(this.selected.accentColor());

        // 1. 竖幅古风宣纸卷轴贴图（上下紫檀鎏金木轴 + 淡鹅黄宣纸内芯）
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, DETAIL_SCROLL,
                x, y, 0.0F, 0.0F, w, h, w, h, withAlpha(0xFFFFFF, alpha));

        int padX = Math.max(20, Math.round(w * 0.11F));
        int tx = x + padX;
        int tw = w - padX * 2;
        int curY = y + 22;

        // 2. 方位徽章 + 大州名 + 称号
        Text dirBadge = Text.literal("【").append(Text.translatable(this.selected.directionKey())).append("】");
        Text nameTxt = Text.translatable(this.selected.nameKey());
        Text titleTxt = Text.translatable(this.selected.titleKey());

        ctx.drawText(this.textRenderer, dirBadge, tx, curY, withAlpha(INK_CINNABAR, alpha), false);
        ctx.drawText(this.textRenderer, nameTxt, tx + this.textRenderer.getWidth(dirBadge) + 2, curY,
                withAlpha(INK_DARK, alpha), false);
        curY += 13;
        ctx.drawText(this.textRenderer, titleTxt, tx, curY, withAlpha(accentInk, alpha), false);
        curY += 12;
        ctx.fill(tx, curY, tx + tw, curY + 1, withAlpha(INK_BRONZE, 0.55F * alpha));
        curY += 6;

        // 3. 州域风貌简介（浓墨易读）
        List<OrderedText> lines = this.textRenderer.wrapLines(Text.translatable(this.selected.descKey()), tw);
        int maxLines = Math.min(lines.size(), 4);
        for (int i = 0; i < maxLines; i++) {
            ctx.drawText(this.textRenderer, lines.get(i), tx, curY + i * 11, withAlpha(0x3B2F20, alpha), false);
        }
        curY += maxLines * 11 + 5;

        // 4. 点睛④：2~3 枚「风物特征小玉签」
        String rawTags = Text.translatable(this.selected.tagsKey()).getString();
        String[] tags = rawTags.split("\\|");
        int tagX = tx;
        int tagY = curY;
        for (String tag : tags) {
            String trimmed = tag.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Text tagTxt = Text.literal("· " + trimmed);
            int tagW = this.textRenderer.getWidth(tagTxt) + 8;
            if (tagX + tagW > tx + tw && tagX > tx) {
                tagX = tx;
                tagY += 15;
            }
            if (tagY + 13 >= this.btnY - 56) {
                break;
            }
            ctx.fill(tagX, tagY, tagX + tagW, tagY + 13, withAlpha(0xE8D8B2, 0.85F * alpha));
            XianxiaUiTheme.drawBorder(ctx, tagX, tagY, tagW, 13, withAlpha(accentInk, 0.65F * alpha));
            ctx.drawText(this.textRenderer, tagTxt, tagX + 4, tagY + 3, withAlpha(INK_DARK, alpha), false);
            tagX += tagW + 4;
        }

        // 5. 预留扩展槽位（宣纸玉签风：出身势力 / 先天体质）
        int slotStartY = this.btnY - 56;
        drawReservedParchmentSlot(ctx, tx, slotStartY, tw,
                Text.translatable("screen.aura_recovery.jiuzhou_origin.faction_label"),
                Text.translatable("screen.aura_recovery.jiuzhou_origin.faction_default"), alpha);
        drawReservedParchmentSlot(ctx, tx, slotStartY + 26, tw,
                Text.translatable("screen.aura_recovery.jiuzhou_origin.constitution_label"),
                Text.translatable("screen.aura_recovery.jiuzhou_origin.constitution_default"), alpha);

        // 6. 朱砂鎏金印绶确认按钮（红黄绝美撞色 + 悬停流光扫过）
        int btnBg = lerpRgb(0xA42A20, 0xC6382C, this.confirmHoverAnim);
        ctx.fill(this.btnX, this.btnY, this.btnX + this.btnW, this.btnY + this.btnH, withAlpha(btnBg, alpha));

        if (this.confirmHoverAnim > 0.05F) {
            float sweep = (float) ((sec * 1.15) % 1.4) - 0.2F;
            int sx = this.btnX + Math.round(sweep * this.btnW);
            ctx.enableScissor(this.btnX, this.btnY, this.btnX + this.btnW, this.btnY + this.btnH);
            ctx.fill(sx - 10, this.btnY, sx + 10, this.btnY + this.btnH, withAlpha(0xFFE7A8, 0.22F * this.confirmHoverAnim * alpha));
            ctx.fill(sx - 3, this.btnY, sx + 3, this.btnY + this.btnH, withAlpha(0xFFF5D4, 0.30F * this.confirmHoverAnim * alpha));
            ctx.disableScissor();
        }

        XianxiaUiTheme.drawBorder(ctx, this.btnX, this.btnY, this.btnW, this.btnH,
                withAlpha(this.confirmHoverAnim > 0.2F ? 0xFCE096 : 0xD8B064, alpha));

        Text confirmTxt = Text.translatable("screen.aura_recovery.jiuzhou_origin.confirm");
        int cw = this.textRenderer.getWidth(confirmTxt);
        ctx.drawText(this.textRenderer, confirmTxt,
                this.btnX + (this.btnW - cw) / 2, this.btnY + (this.btnH - 8) / 2,
                withAlpha(0xFFF8E6, alpha), false);
    }

    private void drawReservedParchmentSlot(DrawContext ctx, int x, int y, int w, Text label, Text value, float alpha) {
        ctx.fill(x, y, x + w, y + 23, withAlpha(0xE9D9B5, 0.78F * alpha));
        XianxiaUiTheme.drawBorder(ctx, x, y, w, 23, withAlpha(INK_BRONZE, 0.55F * alpha));
        ctx.drawText(this.textRenderer, label, x + 5, y + 2, withAlpha(INK_MUTED, alpha), false);
        ctx.drawText(this.textRenderer, value, x + 5, y + 12, withAlpha(INK_DARK, alpha), false);
    }

    // -------------------------------------------------------------------------
    // 阶段四：朱砂「启程」大印盖落 + 淡鹅黄墨雾退场
    // -------------------------------------------------------------------------
    private void renderExitTransition(DrawContext ctx, int mouseX, int mouseY, long nowMs) {
        double elapsed = nowMs - this.phaseStartMs;
        float progress = MathHelper.clamp((float) (elapsed / EXIT_FADE_MS), 0.0F, 1.0F);

        renderAtlasWorkspace(ctx, mouseX, mouseY, nowMs, 1.0F);
        ctx.fill(0, 0, this.width, this.height, withAlpha(0x0A0C0E, easeInOutCubic(progress)));

        float stampProg = MathHelper.clamp(progress / 0.45F, 0.0F, 1.0F);
        float stampAlpha = (progress < 0.72F) ? easeOutCubic(stampProg) : MathHelper.clamp((1.0F - progress) / 0.28F, 0.0F, 1.0F);
        if (stampAlpha > 0.04F) {
            float scale = MathHelper.lerp(easeOutCubic(stampProg), 1.45F, 1.0F);
            int cx = this.width / 2;
            int cy = this.height / 2;
            int box = 34;
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(cx, cy - 8.0F);
            ctx.getMatrices().scale(scale, scale);
            ctx.fill(-box / 2, -box / 2, box / 2, box / 2, withAlpha(0xA6261E, stampAlpha * 0.94F));
            XianxiaUiTheme.drawBorder(ctx, -box / 2, -box / 2, box, box, withAlpha(0xF5D98E, stampAlpha));
            Text sealTxt = Text.literal("启程");
            int sw = this.textRenderer.getWidth(sealTxt);
            ctx.drawText(this.textRenderer, sealTxt, -sw / 2, -4, withAlpha(0xFFF5DC, stampAlpha), false);
            ctx.getMatrices().popMatrix();

            Text destTxt = Text.literal("正赴 · ").append(Text.translatable(this.selected.nameKey()));
            int dw = this.textRenderer.getWidth(destTxt);
            ctx.drawText(this.textRenderer, destTxt, cx - dw / 2, cy + 18, withAlpha(0xEED596, stampAlpha), false);
        }

        if (progress >= 1.0F) {
            finishAndSubmit();
        }
    }

    // -------------------------------------------------------------------------
    // 交互与平滑插值
    // -------------------------------------------------------------------------
    private void updateDynamicState(int mouseX, int mouseY, float dt) {
        JiuzhouRegion[] regions = JiuzhouRegion.values();
        float speed = Math.min(1.0F, dt * 12.0F);
        for (int i = 0; i < regions.length; i++) {
            int[] rect = nodeRect(regions[i]);
            boolean hovered = this.phase == Phase.MAP_SELECT
                    && mouseX >= rect[0] && mouseX < rect[0] + rect[2]
                    && mouseY >= rect[1] && mouseY < rect[1] + rect[3];
            this.hoverAnim[i] += ((hovered ? 1.0F : 0.0F) - this.hoverAnim[i]) * speed;
        }
        boolean btnHover = this.phase == Phase.MAP_SELECT
                && mouseX >= this.btnX && mouseX < this.btnX + this.btnW
                && mouseY >= this.btnY && mouseY < this.btnY + this.btnH;
        this.confirmHoverAnim += ((btnHover ? 1.0F : 0.0F) - this.confirmHoverAnim) * speed;

        // 平滑过渡所选大州的天象意境色
        int targetRgb = this.selected.accentColor();
        float lerpA = Math.min(1.0F, dt * 4.5F);
        this.atmosR += (((targetRgb >> 16) & 0xFF) - this.atmosR) * lerpA;
        this.atmosG += (((targetRgb >> 8) & 0xFF) - this.atmosG) * lerpA;
        this.atmosB += ((targetRgb & 0xFF) - this.atmosB) * lerpA;
    }

    private void advanceTitleOrUnroll() {
        long now = Util.getMeasuringTimeMs();
        double elapsed = now - this.phaseStartMs;
        if (!this.titleFastForwarded && elapsed < TITLE_READY_MS) {
            if (elapsed >= 700.0) {
                this.titleFastForwarded = true;
                if (this.client != null && this.client.player != null) {
                    this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.3F);
                }
            }
            return;
        }
        this.phase = Phase.SCROLL_UNROLL;
        this.phaseStartMs = now;
        this.playedMidChime = false;
        if (this.client != null && this.client.player != null) {
            this.client.player.playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.95F, 0.88F);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            if (this.phase == Phase.TITLE_INTRO) {
                advanceTitleOrUnroll();
                return true;
            }
            if (this.phase == Phase.SCROLL_UNROLL || this.phase == Phase.FADE_OUT) {
                return true;
            }

            double mx = click.x();
            double my = click.y();

            for (JiuzhouRegion region : JiuzhouRegion.values()) {
                int[] rect = nodeRect(region);
                if (mx >= rect[0] && mx < rect[0] + rect[2] && my >= rect[1] && my < rect[1] + rect[3]) {
                    this.selected = region;
                    int[] c = nodeCenter(region);
                    this.ripples.add(new Ripple(c[0], c[1], Util.getMeasuringTimeMs(), darkenForParchment(region.accentColor())));
                    if (this.client != null && this.client.player != null) {
                        // 点睛③：五声音阶古玉泛音
                        this.client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.72F, region.chimePitch());
                    }
                    return true;
                }
            }

            if (mx >= this.btnX && mx < this.btnX + this.btnW && my >= this.btnY && my < this.btnY + this.btnH) {
                this.phase = Phase.FADE_OUT;
                this.phaseStartMs = Util.getMeasuringTimeMs();
                if (this.client != null && this.client.player != null) {
                    this.client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.75F, 0.92F);
                    this.client.player.playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.85F, 1.0F);
                }
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (this.phase == Phase.TITLE_INTRO
                && (input.key() == GLFW.GLFW_KEY_SPACE || input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            advanceTitleOrUnroll();
            return true;
        }
        // 拦截所有其他按键（包括 ESC、E 等），防止误按退出选州界面
        return true;
    }

    private int[] nodeCenter(JiuzhouRegion region) {
        if (region == JiuzhouRegion.QINGYA) {
            return new int[]{this.mapCenterX, this.mapCenterY};
        }
        double len = Math.hypot(region.gridX(), region.gridZ());
        double nx = region.gridX() / len;
        double ny = region.gridZ() / len;
        int cx = this.mapCenterX + (int) Math.round(nx * this.ringRadiusX);
        int cy = this.mapCenterY + (int) Math.round(ny * this.ringRadiusY);
        return new int[]{cx, cy};
    }

    /** 返回 {x, y, w, h}，其中中州青崖州比外围八州大一圈成为天枢阵眼。 */
    private int[] nodeRect(JiuzhouRegion region) {
        int[] c = nodeCenter(region);
        int w = (region == JiuzhouRegion.QINGYA) ? this.centerNodeW : this.nodeW;
        int h = (region == JiuzhouRegion.QINGYA) ? this.centerNodeH : this.nodeH;
        return new int[]{c[0] - w / 2, c[1] - h / 2, w, h};
    }

    /** 将原本偏向暗色背景的亮色压深约 28%，使之在淡鹅黄宣纸上如矿物国画颜料般温润醒目。 */
    private static int darkenForParchment(int argb) {
        int r = Math.round(((argb >> 16) & 0xFF) * 0.68F);
        int g = Math.round(((argb >> 8) & 0xFF) * 0.68F);
        int b = Math.round((argb & 0xFF) * 0.68F);
        return (r << 16) | (g << 8) | b;
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - MathHelper.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    private static float easeInOutCubic(float t) {
        float c = MathHelper.clamp(t, 0.0F, 1.0F);
        return c < 0.5F ? 4.0F * c * c * c : 1.0F - (float) Math.pow(-2.0F * c + 2.0F, 3.0) / 2.0F;
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.clamp(Math.round(alpha * 255.0F), 0, 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static int lerpRgb(int rgbA, int rgbB, float t) {
        float c = MathHelper.clamp(t, 0.0F, 1.0F);
        int r = Math.round(MathHelper.lerp(c, (rgbA >> 16) & 0xFF, (rgbB >> 16) & 0xFF));
        int g = Math.round(MathHelper.lerp(c, (rgbA >> 8) & 0xFF, (rgbB >> 8) & 0xFF));
        int b = Math.round(MathHelper.lerp(c, rgbA & 0xFF, rgbB & 0xFF));
        return (r << 16) | (g << 8) | b;
    }

    private void finishAndSubmit() {
        if (!this.submitted && this.client != null && ClientPlayNetworking.canSend(ChooseOriginRegionPayload.ID)) {
            this.submitted = true;
            ClientPlayNetworking.send(new ChooseOriginRegionPayload(this.selected.id()));
        }
        super.close();
    }

    @Override
    public void close() {
        if (!this.submitted && this.firstJoin && this.client != null && ClientPlayNetworking.canSend(ChooseOriginRegionPayload.ID)) {
            this.submitted = true;
            ClientPlayNetworking.send(new ChooseOriginRegionPayload(this.selected.id()));
        }
        super.close();
    }
}
