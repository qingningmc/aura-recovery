package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.network.NameArtifactPayload;
import com.qingning.aura_recovery.network.OpenArtifactNamingPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * 法宝成器可选赐名 & 重题落款 · 横卷古画轻弹窗：
 * 打开时左右紫檀翠玉卷轴自中轴丝滑展开，铺开温润宣纸，可题铭落款或恢复原名。
 */
@Environment(EnvType.CLIENT)
public class ArtifactNamingScreen extends Screen {

    private static final int BOX_W = XianxiaUiTheme.HSCROLL_TEX_W; // 276
    private static final int BOX_H = XianxiaUiTheme.HSCROLL_TEX_H; // 136
    private static final double UNROLL_MS = 240.0;

    private record BtnHit(int x, int y, int w, int h, Text label, int accent, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final ItemStack previewStack;
    private final PillGrade grade;
    private final int accentColor;
    private final String initialName;
    private final boolean canClear;
    private long openedAtMs;
    private TextFieldWidget nameField;
    private final List<BtnHit> actionButtons = new ArrayList<>();

    public ArtifactNamingScreen(OpenArtifactNamingPayload payload) {
        super(Text.translatable(payload.canClear()
                ? "screen.aura_recovery.naming.title_rename"
                : "screen.aura_recovery.naming.title"));
        PillGrade[] grades = PillGrade.values();
        this.grade = grades[Math.clamp(payload.gradeOrdinal(), 0, grades.length - 1)];
        this.accentColor = payload.accentColor();
        this.initialName = payload.currentName() == null ? "" : payload.currentName();
        this.canClear = payload.canClear();

        Item item = Registries.ITEM.get(Identifier.tryParse(payload.itemId()));
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) this.grade.ordinal()),
                List.of(),
                List.of(this.grade.id()),
                List.of(this.accentColor)
        ));
        if (this.grade.hasGlint()) {
            stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        this.previewStack = stack;
    }

    public static void open(OpenArtifactNamingPayload payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new ArtifactNamingScreen(payload)));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private float unrollProgress() {
        return XianxiaUiTheme.easeOutCubic(Util.getMeasuringTimeMs() - this.openedAtMs, UNROLL_MS);
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = Util.getMeasuringTimeMs();
        this.actionButtons.clear();
        int left = (this.width - BOX_W) / 2;
        int top = (this.height - BOX_H) / 2;

        this.nameField = new TextFieldWidget(
                this.textRenderer,
                left + 28,
                top + 64,
                BOX_W - 56,
                18,
                Text.translatable("screen.aura_recovery.naming.placeholder")
        );
        this.nameField.setMaxLength(18);
        this.nameField.setPlaceholder(Text.translatable("screen.aura_recovery.naming.placeholder").withColor(0xFF8C7B66));
        if (!this.initialName.isEmpty()) {
            this.nameField.setText(this.initialName);
        }
        this.addDrawableChild(this.nameField);
        this.setInitialFocus(this.nameField);

        if (this.canClear) {
            int btnW = 68;
            int gap = 6;
            int bx = left + (BOX_W - (btnW * 3 + gap * 2)) / 2;
            this.actionButtons.add(new BtnHit(bx, top + 92, btnW, 19,
                    Text.translatable("screen.aura_recovery.naming.confirm"), XianxiaUiTheme.BORDER_GOLD, this::confirmName));
            this.actionButtons.add(new BtnHit(bx + btnW + gap, top + 92, btnW, 19,
                    Text.translatable("screen.aura_recovery.naming.clear"), XianxiaUiTheme.TEXT_CINNABAR, this::clearCustomName));
            this.actionButtons.add(new BtnHit(bx + (btnW + gap) * 2, top + 92, btnW, 19,
                    Text.translatable("screen.aura_recovery.naming.cancel"), XianxiaUiTheme.BORDER_JADE_BRIGHT, this::close));
        } else {
            this.actionButtons.add(new BtnHit(left + 32, top + 92, 98, 19,
                    Text.translatable("screen.aura_recovery.naming.confirm"), XianxiaUiTheme.BORDER_GOLD, this::confirmName));
            this.actionButtons.add(new BtnHit(left + BOX_W - 130, top + 92, 98, 19,
                    Text.translatable("screen.aura_recovery.naming.skip"), XianxiaUiTheme.BORDER_JADE_BRIGHT, this::close));
        }
    }

    private void confirmName() {
        String trimmed = this.nameField == null ? "" : this.nameField.getText().trim();
        if (!trimmed.isEmpty() && ClientPlayNetworking.canSend(NameArtifactPayload.ID)) {
            ClientPlayNetworking.send(new NameArtifactPayload(trimmed, false));
        }
        close();
    }

    private void clearCustomName() {
        if (ClientPlayNetworking.canSend(NameArtifactPayload.ID)) {
            ClientPlayNetworking.send(new NameArtifactPayload("", true));
        }
        close();
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER) {
            confirmName();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0 && unrollProgress() >= 0.82F) {
            for (BtnHit btn : this.actionButtons) {
                if (btn.contains(click.x(), click.y())) {
                    if (this.client != null && this.client.player != null) {
                        this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.15F);
                    }
                    btn.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x660B0908);

        int left = (this.width - BOX_W) / 2;
        int top = (this.height - BOX_H) / 2;
        float unroll = unrollProgress();

        // 横卷古画自中轴向左右双轴真实展开
        XianxiaUiTheme.drawUnrollingHorizontalScroll(context, left, top, unroll);

        if (this.nameField != null) {
            this.nameField.visible = unroll >= 0.85F;
        }
        if (unroll < 0.85F) {
            return;
        }

        int tw = this.textRenderer.getWidth(this.title);
        context.drawText(this.textRenderer, this.title, left + (BOX_W - tw) / 2, top + 19, XianxiaUiTheme.INK_TITLE, false);
        XianxiaUiTheme.drawOrnamentalDivider(context, left + 28, top + 30, BOX_W - 56, XianxiaUiTheme.INK_DIVIDER);

        XianxiaUiTheme.drawParchmentSlot(context, left + 28, top + 36);
        context.drawItem(this.previewStack, left + 29, top + 37);

        Text baseName = this.previewStack.getName();
        context.drawText(this.textRenderer, baseName, left + 52, top + 37, XianxiaUiTheme.INK_TEXT, false);
        Text gradeInfo = Text.translatable("screen.aura_recovery.naming.grade_badge",
                Text.translatable(this.grade.translationKey()));
        context.drawText(this.textRenderer, gradeInfo, left + 52, top + 48, XianxiaUiTheme.INK_JADE, false);

        for (BtnHit btn : this.actionButtons) {
            boolean hovered = btn.contains(mouseX, mouseY);
            XianxiaUiTheme.drawScrollButton(context, this.textRenderer, btn.x(), btn.y(), btn.w(), btn.h(),
                    btn.label(), btn.accent(), hovered, true);
        }

        super.render(context, mouseX, mouseY, delta);
    }
}
