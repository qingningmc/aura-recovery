package com.qingning.aura_recovery.screen;

import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/**
 * 聚灵台立轴古画界面：
 * 打开时紫檀地轴携朱红双流苏自上而下垂落展开，铺开宣纸画心呈现聚灵阵脉与玉质凹印槽位。
 */
@Environment(EnvType.CLIENT)
public class AccumulateSpiritTableScreen extends HandledScreen<AccumulateSpiritTableScreenHandler> {

    private static final double UNROLL_MS = 260.0;
    private long openedAtMs;

    public AccumulateSpiritTableScreen(AccumulateSpiritTableScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 176;
        this.backgroundHeight = 166;
        this.titleX = 12;
        this.titleY = 8;
        this.playerInventoryTitleX = 10;
        this.playerInventoryTitleY = 73;
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = Util.getMeasuringTimeMs();
    }

    private float unrollProgress() {
        return XianxiaUiTheme.easeOutCubic(Util.getMeasuringTimeMs() - this.openedAtMs, UNROLL_MS);
    }

    @Override
    protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;
        float unroll = unrollProgress();

        // 立轴古画真实垂落展开（画心微调 y-4 以完美包裹 166px 槽位）
        XianxiaUiTheme.drawUnrollingVerticalScroll(context, x, y - 4, unroll);
        if (unroll < 0.80F) {
            return;
        }

        // 上半聚灵阵台宣纸内框
        XianxiaUiTheme.drawParchmentSubPanel(context, x + 9, y + 18, this.backgroundWidth - 18, 52);

        // 左右对称青黛聚灵阵脉线与玉菱
        int cx = x + 88;
        int cy = y + 43;
        context.fill(x + 26, cy, cx - 12, cy + 1, 0x77367A6E);
        context.fill(cx + 12, cy, x + this.backgroundWidth - 26, cy + 1, 0x77367A6E);
        XianxiaUiTheme.drawDiamond(context, x + 26, cy, 2, 0xCC9B7034);
        XianxiaUiTheme.drawDiamond(context, x + this.backgroundWidth - 26, cy, 2, 0xCC9B7034);

        // 上方输入槽（80, 11 -> 框 79, 10）与下方输出槽（80, 59 -> 框 79, 58）
        XianxiaUiTheme.drawParchmentSlot(context, x + 79, y + 10);
        XianxiaUiTheme.drawParchmentSlot(context, x + 79, y + 58);

        // 竖直聚灵青玉流光柱
        int px = x + 85;
        int py = y + 30;
        int pw = 6;
        int ph = 26;
        context.fill(px, py, px + pw, py + ph, 0xAAC8B490);
        XianxiaUiTheme.drawBorder(context, px - 1, py - 1, pw + 2, ph + 2, 0xCC7F6644);
        if (this.handler.isCrafting()) {
            int progress = Math.min(ph, Math.max(0, this.handler.getScaledProgress()));
            if (progress > 0) {
                context.fillGradient(px, py, px + pw, py + progress, 0xFF6AE6CC, 0xFF217A6D);
                context.fill(px + 2, py, px + 4, py + progress, 0x66FFFFFF);
            }
        }

        // 玩家背包与快捷栏宣纸凹印槽
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                XianxiaUiTheme.drawParchmentSlot(context, x + 7 + col * 18, y + 83 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            XianxiaUiTheme.drawParchmentSlot(context, x + 7 + col * 18, y + 141);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        if (unrollProgress() < 0.82F) {
            return;
        }
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, XianxiaUiTheme.INK_TITLE, false);
        context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, XianxiaUiTheme.INK_MUTED, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
