package com.qingning.aura_recovery.kiln.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.kiln.CeramicKilnBlockEntity;
import com.qingning.aura_recovery.kiln.CeramicKilnScreenHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/**
 * 宋式古窑非方框化艺术界面：
 * 采用定制馒头瓷窑拱顶剪影宣纸贴图（四周透明异形），内置实时窑温标尺（陶烧 / 釉烧 / 窑变）、
 * 动态窑膛炽火光晕、4 格并行烧制进度与温润宣纸凹槽。
 */
@Environment(EnvType.CLIENT)
public class CeramicKilnScreen extends HandledScreen<CeramicKilnScreenHandler> {

    private static final Identifier BG_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/ceramic_kiln_bg.png");
    private static final int TEX_W = 256;
    private static final int TEX_H = 236;

    private long openedAtMs;

    public CeramicKilnScreen(CeramicKilnScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 236;
        this.backgroundHeight = 214;
        this.titleX = 96;
        this.titleY = 8;
        this.playerInventoryTitleX = 38;
        this.playerInventoryTitleY = 113;
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = Util.getMeasuringTimeMs();
    }

    @Override
    protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;

        // 柔和全屏暖墨氛围暗角
        context.fill(0, 0, this.width, this.height, 0x70120B08);

        // 绘制异形宋式馒头窑拱顶 + 宣纸长卷底图（向外扩展 10px 展示窑檐剪影与流苏印章）
        context.drawTexture(RenderPipelines.GUI_TEXTURED, BG_TEX,
                x - 10, y - 14, 0.0F, 0.0F,
                TEX_W, TEX_H, TEX_W, TEX_H);

        int temp = this.handler.getTemperature();
        float tempRatio = Math.clamp((temp - CeramicKilnBlockEntity.AMBIENT_TEMP)
                / (float) (CeramicKilnBlockEntity.MAX_TEMP - CeramicKilnBlockEntity.AMBIENT_TEMP), 0.0F, 1.0F);
        int burn = this.handler.getBurnTime();
        int maxBurn = this.handler.getMaxBurnTime();
        float pulse = 0.85F + 0.15F * (float) Math.sin((Util.getMeasuringTimeMs() - this.openedAtMs) * 0.008);

        // 中央窑膛拱门实时炽火光晕（位于釉料槽与燃料槽之间 x+102..134, y+52..72）
        int fx = x + 105;
        int fy = y + 53;
        int fw = 26;
        int fh = 16;
        context.fill(fx, fy, fx + fw, fy + fh, 0xCC241510);
        if (burn > 0 && maxBurn > 0) {
            int flameH = Math.max(3, Math.round((float) burn / maxBurn * fh));
            int glowAlpha = Math.clamp((int) ((160 + 95 * tempRatio) * pulse), 120, 255);
            int topCol = (glowAlpha << 24) | (temp >= 1100 ? 0xFFF2A6 : (temp >= 900 ? 0xFFAE42 : 0xE86A28));
            int botCol = (glowAlpha << 24) | 0xB82814;
            context.fillGradient(fx + 1, fy + fh - flameH, fx + fw - 1, fy + fh, topCol, botCol);
            if (flameH > 5) {
                context.fill(fx + 6, fy + fh - flameH + 3, fx + fw - 6, fy + fh - 1, 0xCCFFF8C4);
            }
        } else if (temp > 120) {
            // 停火余温暗红炭光
            int emberAlpha = Math.clamp((int) (tempRatio * 150), 25, 150);
            context.fill(fx + 2, fy + fh - 4, fx + fw - 2, fy + fh, (emberAlpha << 24) | 0xD44820);
        }
        XianxiaUiTheme.drawBorder(context, fx - 1, fy - 1, fw + 2, fh + 2, 0xCC8A5E36);

        // 窑温三段标尺（位于槽位下方 y+97，展示 低温陶烧 / 中温釉烧 / 高温窑变）
        int tx = x + 22;
        int ty = y + 97;
        int tw = 192;
        int th = 6;
        context.fill(tx, ty, tx + tw, ty + th, 0xAA3A2A20);
        int fillW = Math.round(tw * tempRatio);
        if (fillW > 0) {
            int colStart = 0xFFD97236;
            int colEnd = temp >= 1100 ? 0xFFFFE588 : (temp >= 900 ? 0xFFFF9838 : 0xFFC94420);
            context.fillGradient(tx, ty, tx + fillW, ty + th, colStart, colEnd);
        }
        // 标尺刻度（600°C / 900°C / 1100°C）
        drawTickMark(context, tx + Math.round(tw * (580.0F / 1280.0F)), ty - 1, th + 2);
        drawTickMark(context, tx + Math.round(tw * (880.0F / 1280.0F)), ty - 1, th + 2);
        drawTickMark(context, tx + Math.round(tw * (1080.0F / 1280.0F)), ty - 1, th + 2);
        XianxiaUiTheme.drawBorder(context, tx - 1, ty - 1, tw + 2, th + 2, 0xBB7C5B38);

        // 绘制 4 格素胚位与每格独立火候进度条
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                int idx = row * 2 + col;
                int sx = x + 23 + col * 24;
                int sy = y + 37 + row * 24;
                XianxiaUiTheme.drawParchmentSlot(context, sx, sy);
                int pct = this.handler.getSlotPercent(idx);
                if (pct > 0) {
                    int barW = Math.max(1, Math.round(16 * (pct / 100.0F)));
                    context.fill(sx + 1, sy + 18, sx + 1 + barW, sy + 20, temp >= 1100 ? 0xFFE6B64A : 0xFFD86832);
                }
            }
        }
        // 釉彩添料槽（鎏金描边强调）& 燃料槽
        XianxiaUiTheme.drawParchmentSlot(context, x + 109, y + 31);
        XianxiaUiTheme.drawBorder(context, x + 108, y + 30, 20, 20, 0xCCD8A84E);
        XianxiaUiTheme.drawParchmentSlot(context, x + 109, y + 73);

        // 4 格出窑成品槽
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                XianxiaUiTheme.drawParchmentSlot(context, x + 171 + col * 24, y + 37 + row * 24);
            }
        }

        // 风门控温三档按钮（位于温度条右侧下方 x+116..215, y+105..117）
        int damper = this.handler.getDamperMode();
        String[] labels = {"文火", "中火", "武火"};
        int[] accents = {0xFFC88A46, 0xFFE07834, 0xFFD93E28};
        for (int i = 0; i < 3; i++) {
            int bx = x + 118 + i * 33;
            int by = y + 104;
            int bw = 30;
            int bh = 13;
            boolean active = damper == i;
            boolean hovered = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + bh;
            int bg = active ? 0xDD4C2918 : (hovered ? 0xBB7A5E42 : 0x88C8B492);
            int border = active ? accents[i] : 0xAA846848;
            context.fill(bx, by, bx + bw, by + bh, bg);
            XianxiaUiTheme.drawBorder(context, bx, by, bw, bh, border);
            int lw = this.textRenderer.getWidth(labels[i]);
            context.drawText(this.textRenderer, labels[i], bx + (bw - lw) / 2, by + 3,
                    active ? 0xFFFFEBC2 : XianxiaUiTheme.INK_TEXT, false);
        }

        // 玩家背包 3×9 + 快捷栏 1×9 宣纸凹槽
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                XianxiaUiTheme.drawParchmentSlot(context, x + 37 + col * 18, y + 123 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            XianxiaUiTheme.drawParchmentSlot(context, x + 37 + col * 18, y + 181);
        }
    }

    private static void drawTickMark(DrawContext context, int x, int y, int h) {
        context.fill(x, y, x + 1, y + h, 0xCCFAF0D8);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, XianxiaUiTheme.INK_TITLE, false);
        context.drawText(this.textRenderer, Text.literal("素胚入窑"), 24, 24, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, Text.literal("釉彩"), 108, 20, XianxiaUiTheme.INK_GOLD, false);
        context.drawText(this.textRenderer, Text.literal("出窑成品"), 172, 24, XianxiaUiTheme.INK_JADE, false);

        int temp = this.handler.getTemperature();
        String stage = temp >= 1100 ? "高温窑变" : (temp >= 900 ? "中温釉烧" : (temp >= 600 ? "低温陶烧" : "冷窑待火"));
        String tempLabel = temp + "°C · " + stage;
        int labelCol = temp >= 1100 ? XianxiaUiTheme.INK_CINNABAR : (temp >= 900 ? XianxiaUiTheme.INK_GOLD : XianxiaUiTheme.INK_MUTED);
        context.drawText(this.textRenderer, Text.literal(tempLabel), 22, 106, labelCol, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = 0; i < 3; i++) {
                int bx = this.x + 118 + i * 33;
                int by = this.y + 104;
                if (click.x() >= bx && click.x() <= bx + 30 && click.y() >= by && click.y() <= by + 13) {
                    if (this.client != null && this.client.interactionManager != null) {
                        this.client.interactionManager.clickButton(this.handler.syncId, i);
                        if (this.client.player != null) {
                            this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.15F);
                        }
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        super.render(context, mouseX, mouseY, deltaTicks);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
