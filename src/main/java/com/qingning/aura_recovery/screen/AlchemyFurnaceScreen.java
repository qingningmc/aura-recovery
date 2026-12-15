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
 * 紫金八卦炼丹炉 · 古卷丹方立轴界面：
 * 打开时立轴古画自上而下真实展开，铺开宣纸丹方，呈现药材六格、三昧炉火、青玉成丹条与丹渣槽。
 */
@Environment(EnvType.CLIENT)
public class AlchemyFurnaceScreen extends HandledScreen<AlchemyFurnaceScreenHandler> {

    private static final double UNROLL_MS = 260.0;
    private long openedAtMs;

    public AlchemyFurnaceScreen(AlchemyFurnaceScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 176;
        this.backgroundHeight = 178;
        this.titleX = 12;
        this.titleY = 8;
        this.playerInventoryTitleX = 10;
        this.playerInventoryTitleY = 84;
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

        // 立轴古画真实垂落展开
        XianxiaUiTheme.drawUnrollingVerticalScroll(context, x, y, unroll);
        if (unroll < 0.80F) {
            return;
        }

        // 上半丹方炼制宣纸内框
        XianxiaUiTheme.drawParchmentSubPanel(context, x + 9, y + 18, this.backgroundWidth - 18, 63);

        // 左侧 6 格药材槽框
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                XianxiaUiTheme.drawParchmentSlot(context, x + 15 + col * 20, y + 25 + row * 20);
            }
        }
        // 中下燃料槽框
        XianxiaUiTheme.drawParchmentSlot(context, x + 83, y + 57);
        // 右侧成丹与药渣槽框
        XianxiaUiTheme.drawParchmentSlot(context, x + 133, y + 25);
        XianxiaUiTheme.drawParchmentSlot(context, x + 133, y + 51);

        // 玩家背包与快捷栏宣纸凹印槽
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                XianxiaUiTheme.drawParchmentSlot(context, x + 7 + col * 18, y + 95 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            XianxiaUiTheme.drawParchmentSlot(context, x + 7 + col * 18, y + 153);
        }

        // 动态三昧炉火能量条（燃料槽正上方）
        int fx = x + 85;
        int fy = y + 40;
        int fw = 14;
        int fh = 13;
        context.fill(fx, fy, fx + fw, fy + fh, 0xBBC6B28D);
        XianxiaUiTheme.drawBorder(context, fx - 1, fy - 1, fw + 2, fh + 2, 0xCC8A5A2A);
        int maxBurn = this.handler.getMaxBurnTime();
        int burn = this.handler.getBurnTime();
        if (maxBurn > 0 && burn > 0) {
            int filled = Math.max(1, Math.round((float) burn / maxBurn * fh));
            context.fillGradient(fx, fy + fh - filled, fx + fw, fy + fh, 0xFFFF9E36, 0xFFC93B1E);
            if (filled > 3) {
                context.fill(fx + 3, fy + fh - filled + 2, fx + fw - 3, fy + fh, 0xFFFFE97A);
            }
        }

        // 动态青玉丹韵进度条（药材 -> 成丹）
        int px = x + 79;
        int py = y + 29;
        int pw = 46;
        int ph = 7;
        int maxProg = this.handler.getMaxProgress();
        int prog = this.handler.getProgress();
        float ratio = maxProg > 0 ? (float) prog / maxProg : 0.0F;
        XianxiaUiTheme.drawInkProgressBar(context, px, py, pw, ph, ratio, 0xFF56C9AE, 0xFF1F7568);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        if (unrollProgress() < 0.82F) {
            return;
        }
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, XianxiaUiTheme.INK_TITLE, false);
        context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.alchemy.herbs"), 16, 18, XianxiaUiTheme.INK_JADE, false);
        context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.alchemy.fuel"), 83, 73, XianxiaUiTheme.INK_CINNABAR, false);
        context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.alchemy.pill"), 132, 18, XianxiaUiTheme.INK_GOLD, false);
        context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.alchemy.dregs"), 132, 43, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, XianxiaUiTheme.INK_MUTED, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        super.render(context, mouseX, mouseY, deltaTicks);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
