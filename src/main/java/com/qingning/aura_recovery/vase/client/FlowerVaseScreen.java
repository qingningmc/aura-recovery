package com.qingning.aura_recovery.vase.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.vase.FlowerVaseBlockEntity;
import com.qingning.aura_recovery.vase.FlowerVasePlantValidator;
import com.qingning.aura_recovery.vase.FlowerVaseScreenHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * 雅室插花界面（独立正面特写镜头 + 右侧半透宣纸卷轴背包）：
 * <ul>
 *   <li>左侧大视口完全通透，通过 {@link VaseCameraController} 直对花瓶正面特写，并支持拖拽环视与滚轮缩放；</li>
 *   <li>右侧为非方框化宣纸立轴，内置三才花位（主枝 / 客枝 / 衬花）、高低/倾角/旋转实时微调，以及完整可交互的玩家背包；</li>
 *   <li>若尝试将非植物物品放入花位，将温柔拦回并浮现朱砂雅示。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class FlowerVaseScreen extends HandledScreen<FlowerVaseScreenHandler> {

    private static final Identifier SCROLL_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/vase_scroll_panel.png");
    private static final int PANEL_W = FlowerVaseScreenHandler.PANEL_W; // 216
    private static final int PANEL_H = FlowerVaseScreenHandler.PANEL_H; // 260

    private static final String[] SLOT_NAMES = {"主枝", "客枝", "衬花"};
    private static final int[] SLOT_Y = {42, 74, 106};

    private record MiniButton(int x, int y, int w, int h, String label, int buttonId, Runnable customAction) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<MiniButton> miniButtons = new ArrayList<>();
    private boolean orbitingViewport = false;
    private String warningMessage = "";
    private int warningTicks = 0;

    public FlowerVaseScreen(FlowerVaseScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = PANEL_W;
        this.backgroundHeight = PANEL_H;
        this.titleX = 9999;
        this.playerInventoryTitleX = 9999;
    }

    @Override
    protected void init() {
        super.init();
        // 将宣纸卷轴优雅停靠在屏幕右侧，让左侧留给直对花瓶正面的独立 3D 特写镜头
        this.x = Math.max(10, this.width - this.backgroundWidth - 18);
        this.y = Math.max(6, (this.height - this.backgroundHeight) / 2);
        VaseCameraController.activate(this.handler.getVasePos());
    }

    @Override
    public void removed() {
        super.removed();
        VaseCameraController.deactivate();
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        VaseCameraController.tickLerp();
        if (this.warningTicks > 0) {
            this.warningTicks--;
        }
    }

    private void rebuildMiniButtons() {
        this.miniButtons.clear();
        // 三才花位右侧微调按钮：高(-/+)、斜(-/+)、转(-/+)
        for (int i = 0; i < FlowerVaseBlockEntity.SLOT_COUNT; i++) {
            int rowY = this.y + SLOT_Y[i] + 2;
            int baseX = this.x + 68;
            // 高低
            this.miniButtons.add(new MiniButton(baseX, rowY, 13, 13, "-", i * 6 + 0, null));
            this.miniButtons.add(new MiniButton(baseX + 28, rowY, 13, 13, "+", i * 6 + 1, null));
            // 倾角
            this.miniButtons.add(new MiniButton(baseX + 46, rowY, 13, 13, "-", i * 6 + 2, null));
            this.miniButtons.add(new MiniButton(baseX + 74, rowY, 13, 13, "+", i * 6 + 3, null));
            // 朝向旋转
            this.miniButtons.add(new MiniButton(baseX + 92, rowY, 13, 13, "↺", i * 6 + 4, null));
            this.miniButtons.add(new MiniButton(baseX + 112, rowY, 13, 13, "↻", i * 6 + 5, null));
        }
        // 左侧 3D 视口左下角「正视复位」小印章按钮
        this.miniButtons.add(new MiniButton(16, this.height - 30, 56, 18, "正视复位", -1, () -> {
            VaseCameraController.resetFrontView();
            playClick(1.18F);
        }));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // 跳过原版全屏模糊与深黑遮罩，保持左侧 3D 花瓶特写清澈通透！
        // HandledScreen 原本是在 renderBackground 里调用 drawBackground 的，这里必须显式调用以绘出宣纸卷轴与背包格！
        context.fillGradient(this.x - 28, 0, this.width, this.height, 0x00100D0A, 0x38100D0A);
        this.drawBackground(context, delta, mouseX, mouseY);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        rebuildMiniButtons();

        // 1. 左侧 3D 花瓶特写视口轻盈雅致导览语
        String viewHint = "左键拖拽 360° 赏花 · 滚轮缩放近景";
        context.fill(14, 12, 26 + this.textRenderer.getWidth(viewHint), 30, 0x7215120F);
        XianxiaUiTheme.drawBorder(context, 14, 12, 12 + this.textRenderer.getWidth(viewHint), 18, 0x55C8AF7E);
        context.drawTextWithShadow(this.textRenderer, viewHint, 20, 17, 0xFFF3E4C6);

        // 2. 右侧定制非方框化宣纸立轴底图
        context.drawTexture(RenderPipelines.GUI_TEXTURED, SCROLL_TEX,
                this.x, this.y, 0.0F, 0.0F,
                PANEL_W, PANEL_H, PANEL_W, PANEL_H);

        // 3. 宣纸卷轴题额
        String titleStr = this.title.getString();
        int tw = this.textRenderer.getWidth(titleStr);
        context.drawText(this.textRenderer, titleStr, this.x + (PANEL_W - tw) / 2, this.y + 14, XianxiaUiTheme.INK_TITLE, false);

        // 列头微标：高 / 斜 / 转
        int hdrY = this.y + 30;
        context.drawText(this.textRenderer, "花材", this.x + 22, hdrY, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, "高低", this.x + 81, hdrY, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, "倾角", this.x + 127, hdrY, XianxiaUiTheme.INK_MUTED, false);
        context.drawText(this.textRenderer, "朝向", this.x + 170, hdrY, XianxiaUiTheme.INK_MUTED, false);

        // 4. 三才花位定制宣纸花格 + 实时数值
        for (int i = 0; i < FlowerVaseBlockEntity.SLOT_COUNT; i++) {
            int sy = this.y + SLOT_Y[i];
            // 精巧宣纸槽底与玉青边线
            XianxiaUiTheme.drawParchmentSlot(context, this.x + 23, sy - 1);
            boolean filled = this.handler.getSlot(i).hasStack();
            if (filled) {
                XianxiaUiTheme.drawBorder(context, this.x + 22, sy - 2, 20, 20, 0xAA3A7E6E);
            }
            context.drawText(this.textRenderer, SLOT_NAMES[i], this.x + 45, sy + 4,
                    filled ? XianxiaUiTheme.INK_JADE : XianxiaUiTheme.INK_TEXT, false);

            // 数值显示
            int hVal = this.handler.getHeightOffset(i);
            int tVal = this.handler.getTiltStep(i);
            String hStr = (hVal > 0 ? "+" : "") + hVal;
            String tStr = (tVal > 0 ? "+" : "") + tVal;
            int hw = this.textRenderer.getWidth(hStr);
            int tWidth = this.textRenderer.getWidth(tStr);
            context.drawText(this.textRenderer, hStr, this.x + 88 - hw / 2, sy + 5, XianxiaUiTheme.INK_TITLE, false);
            context.drawText(this.textRenderer, tStr, this.x + 134 - tWidth / 2, sy + 5, XianxiaUiTheme.INK_TITLE, false);
        }

        // 5. 宣纸分隔线与背包区标题（或非植物朱砂提示）
        context.fill(this.x + 20, this.y + 132, this.x + PANEL_W - 20, this.y + 133, 0x558B704D);
        if (this.warningTicks > 0 && !this.warningMessage.isEmpty()) {
            int alpha = Math.min(255, this.warningTicks * 9);
            int ww = this.textRenderer.getWidth(this.warningMessage);
            int wx = this.x + (PANEL_W - ww) / 2;
            int bgA = Math.min(180, alpha * 180 / 255);
            context.fill(wx - 6, this.y + 137, wx + ww + 6, this.y + 150, (bgA << 24) | 0x4A1814);
            context.drawText(this.textRenderer, this.warningMessage, wx, this.y + 140, (alpha << 24) | 0xFFE6D4, false);
        } else {
            context.drawText(this.textRenderer, "行囊花木（仅花草枝叶可入瓶）", this.x + 27, this.y + 141, XianxiaUiTheme.INK_MUTED, false);
        }

        // 6. 玩家背包 3×9 + 快捷栏 1×9 宣纸定制格子（彻底告别原版灰框！）
        int invX = this.x + 26;
        int invY = this.y + 157;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                XianxiaUiTheme.drawParchmentSlot(context, invX + col * 18, invY + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            XianxiaUiTheme.drawParchmentSlot(context, invX + col * 18, invY + 58);
        }

        // 7. 绘制微调按钮与左下角正视复位按钮
        for (MiniButton btn : this.miniButtons) {
            boolean hovered = btn.contains(mouseX, mouseY);
            if (btn.buttonId() < 0) {
                context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), hovered ? 0xBB3A2D22 : 0x881B1612);
                XianxiaUiTheme.drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), hovered ? 0xEEF0D290 : 0xAAC8AF7E);
                int lw = this.textRenderer.getWidth(btn.label());
                context.drawTextWithShadow(this.textRenderer, btn.label(),
                        btn.x() + (btn.w() - lw) / 2, btn.y() + 5, 0xFFF5E6C8);
            } else {
                int bg = hovered ? 0x55C89E54 : 0x248A6F4A;
                int border = hovered ? 0xCCA87B36 : 0x668C7250;
                context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bg);
                XianxiaUiTheme.drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), border);
                int lw = this.textRenderer.getWidth(btn.label());
                context.drawText(this.textRenderer, btn.label(),
                        btn.x() + (btn.w() - lw) / 2, btn.y() + 3, XianxiaUiTheme.INK_TITLE, false);
            }
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        // 标题与提示已统一在 drawBackground 以宣纸墨色精绘，此处留空避免重复重叠
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }

    private void showNonPlantTip() {
        this.warningMessage = "此物非花木枝叶，难以入瓶清供";
        this.warningTicks = 70;
        playClick(0.68F);
    }

    @Override
    protected void onMouseClick(Slot slot, int slotId, int button, SlotActionType actionType) {
        if (slot != null) {
            ItemStack cursor = this.handler.getCursorStack();
            // 1. 手持非植物物品尝试点击花瓶花位槽
            if (slot.id < FlowerVaseBlockEntity.SLOT_COUNT && !cursor.isEmpty()
                    && !FlowerVasePlantValidator.isValidPlant(cursor)) {
                showNonPlantTip();
                return;
            }
            // 2. 在背包中 Shift 点击非植物物品尝试快速入瓶
            if (actionType == SlotActionType.QUICK_MOVE && slot.id >= FlowerVaseBlockEntity.SLOT_COUNT
                    && slot.hasStack() && !FlowerVasePlantValidator.isValidPlant(slot.getStack())) {
                showNonPlantTip();
                return;
            }
        }
        super.onMouseClick(slot, slotId, button, actionType);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        if (click.button() == 0) {
            for (MiniButton btn : this.miniButtons) {
                if (btn.contains(mx, my)) {
                    if (btn.customAction() != null) {
                        btn.customAction().run();
                    } else if (this.client != null && this.client.interactionManager != null) {
                        this.client.interactionManager.clickButton(this.handler.syncId, btn.buttonId());
                        playClick(1.22F);
                    }
                    return true;
                }
            }
            // 点击在右侧宣纸卷轴之外（即左侧 3D 花瓶视口）时开启环视拖拽
            if (mx < this.x - 4) {
                this.orbitingViewport = true;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.orbitingViewport) {
            VaseCameraController.dragOrbit(offsetX, offsetY);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.orbitingViewport = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX < this.x - 4) {
            VaseCameraController.scrollZoom(verticalAmount);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void playClick(float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, pitch);
        }
    }
}
