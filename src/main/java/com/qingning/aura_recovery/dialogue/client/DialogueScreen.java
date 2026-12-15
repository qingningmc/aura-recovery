package com.qingning.aura_recovery.dialogue.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.dialogue.DialogueOption;
import com.qingning.aura_recovery.network.DialogueChoicePayload;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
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
import java.util.List;

/**
 * 通用「宣纸横卷 · 水墨丹青」古风对话框界面（供青玄残魂、六位九州匠人及后续宗门长老共用）：
 * <ul>
 *   <li>视觉体系与 {@link XianxiaUiTheme} / 修炼古卷 / 点茶 / 瓶花 100% 统一：紫檀木轴横卷、温润宣纸底纹、远山淡墨、浓墨书字与朱砂印签；</li>
 *   <li>初次打开时横卷自中向两侧顺滑展开（220ms 缓出动效），切换对话节点原地平滑流转不闪烁；</li>
 *   <li>左侧 64×64 描金立绘框与信赖度墨韵进度条，右侧名号/称号/正文（打字机逐字浮现），右上方悬浮宣纸选签，支持鼠标与 1~9 键快捷择言。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class DialogueScreen extends Screen {

    private static final Identifier TEX_SCROLL_BG =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/dialogue/dialogue_scroll_bg.png");
    private static final Identifier TEX_CHOICE_NORMAL =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/dialogue/choice_strip.png");
    private static final Identifier TEX_CHOICE_HOVER =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/dialogue/choice_strip_hover.png");

    private static final int SCROLL_W = 368;
    private static final int SCROLL_H = 134;
    private static final int ROLLER_W = 16;
    private static final int PORTRAIT_SIZE = 64;
    private static final int CHOICE_TEX_W = 240;
    private static final int CHOICE_TEX_H = 24;
    private static final double CHARS_PER_SEC = 54.0;
    private static final double UNROLL_DURATION_MS = 230.0;

    private record ChoiceHit(int x, int y, int w, int h, DialogueOption option, int index) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private DialogueOpenPayload payload;
    private final long screenOpenedAtMs;
    private long nodeOpenedAtMs;
    private boolean textRevealed;
    private int bodyScrollLines = 0;
    private int maxBodyScrollLines = 0;
    private final List<ChoiceHit> choiceHits = new ArrayList<>();

    public DialogueScreen(DialogueOpenPayload payload) {
        super(Text.literal(payload.speakerName()));
        this.screenOpenedAtMs = Util.getMeasuringTimeMs();
        applyPayload(payload);
    }

    public void applyPayload(DialogueOpenPayload payload) {
        this.payload = payload;
        this.nodeOpenedAtMs = Util.getMeasuringTimeMs();
        this.textRevealed = false;
        this.bodyScrollLines = 0;
        this.maxBodyScrollLines = 0;
    }

    /** 静态入口：由 S2C 网络包回调调用，若对话框已打开则原地平滑刷新。 */
    public static void openOrUpdate(DialogueOpenPayload payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.currentScreen instanceof DialogueScreen existing) {
                existing.applyPayload(payload);
            } else {
                mc.setScreen(new DialogueScreen(payload));
            }
        });
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // 仅在屏幕下半区铺设极柔暖墨暗角，保留上方 3D 九州山水视野
        context.fillGradient(0, this.height / 2, this.width, this.height, 0x00120E0B, 0x88100C09);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        this.renderBackground(context, mouseX, mouseY, deltaTicks);

        long now = Util.getMeasuringTimeMs();
        float unroll = XianxiaUiTheme.easeOutCubic(now - this.screenOpenedAtMs, UNROLL_DURATION_MS);

        int panelX = (this.width - SCROLL_W) / 2;
        int panelY = this.height - SCROLL_H - 10;

        // 1. 绘制紫檀宣纸横卷（初次唤出时自中向左右顺滑展开）
        drawUnrollingDialogueScroll(context, panelX, panelY, unroll);

        if (unroll < 0.72F) {
            super.render(context, mouseX, mouseY, deltaTicks);
            return;
        }

        // 2. 左侧描金立绘框内的 64x64 角色立绘
        int portraitX = panelX + 30;
        int portraitY = panelY + 28;
        Identifier portraitTex = Identifier.of(Aura_Recovery.MOD_ID,
                "textures/gui/portraits/" + this.payload.portraitId() + ".png");
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                portraitTex,
                portraitX, portraitY,
                0.0F, 0.0F,
                PORTRAIT_SIZE, PORTRAIT_SIZE,
                PORTRAIT_SIZE, PORTRAIT_SIZE);

        // 立绘下方：信赖度文字与墨韵进度条
        if (this.payload.maxTrust() > 0) {
            int barW = 66;
            int barH = 5;
            int barX = panelX + 29;
            int barY = panelY + 109;
            float ratio = MathHelper.clamp((float) this.payload.trust() / this.payload.maxTrust(), 0.0F, 1.0F);
            int fillStart = this.payload.trust() >= 85 ? 0xFFD99E32
                    : (this.payload.trust() >= 55 ? 0xFF2D8C78 : 0xFF4F7D9E);
            int fillEnd = this.payload.trust() >= 85 ? 0xFFB06D18
                    : (this.payload.trust() >= 55 ? 0xFF1E6355 : 0xFF345975);

            String trustText = this.payload.trustLabel() + " " + this.payload.trust() + "/" + this.payload.maxTrust();
            int tw = this.textRenderer.getWidth(trustText);
            int tx = barX + (barW - tw) / 2;
            context.drawText(this.textRenderer, trustText, tx, panelY + 98, XianxiaUiTheme.INK_MUTED, false);
            XianxiaUiTheme.drawInkProgressBar(context, barX, barY, barW, barH, ratio, fillStart, fillEnd);
        }

        // 3. 右侧名号、朱砂/青黛称号与古风分隔线
        int bodyX = panelX + 106;
        int bodyW = SCROLL_W - 106 - 24;
        int headerY = panelY + 22;

        context.drawText(this.textRenderer, this.payload.speakerName(), bodyX, headerY, XianxiaUiTheme.INK_TITLE, false);
        int nameW = this.textRenderer.getWidth(this.payload.speakerName());
        if (!this.payload.speakerTitle().isEmpty()) {
            String titleStr = "· " + this.payload.speakerTitle();
            int maxTitleW = Math.max(24, bodyW - nameW - 8);
            String trimmedTitle = this.textRenderer.trimToWidth(titleStr, maxTitleW);
            context.drawText(this.textRenderer, trimmedTitle, bodyX + nameW + 6, headerY, XianxiaUiTheme.INK_JADE, false);
        }

        XianxiaUiTheme.drawOrnamentalDivider(context, bodyX, panelY + 35, bodyW, 0x998B6A42);

        // 4. 正文（宣纸墨书，支持打字机逐字浮现 + 长对话滚轮/方向键丝滑翻阅，绝不截断！）
        String fullText = this.payload.bodyText();
        int visibleLen = this.textRevealed
                ? fullText.length()
                : Math.min(fullText.length(), (int) (((now - this.nodeOpenedAtMs) / 1000.0) * CHARS_PER_SEC));
        if (visibleLen >= fullText.length()) {
            this.textRevealed = true;
        }
        String shown = fullText.substring(0, Math.max(0, visibleLen));

        int bodyY = panelY + 40;
        int visibleLines = 7;
        int wrapW = Math.max(80, bodyW - 8);
        List<OrderedText> allLines = this.textRenderer.wrapLines(Text.literal(fullText), wrapW);
        List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(shown), wrapW);
        this.maxBodyScrollLines = Math.max(0, allLines.size() - visibleLines);
        int curMaxScroll = Math.max(0, lines.size() - visibleLines);
        this.bodyScrollLines = Math.clamp(this.bodyScrollLines, 0, curMaxScroll);

        for (int i = 0; i < visibleLines; i++) {
            int lineIdx = this.bodyScrollLines + i;
            if (lineIdx >= lines.size()) break;
            context.drawText(this.textRenderer, lines.get(lineIdx), bodyX, bodyY + i * 10, XianxiaUiTheme.INK_TEXT, false);
        }

        // 若全文超过 7 行，在正文区最右侧绘制精致古风墨金细滚动条
        if (curMaxScroll > 0) {
            int trackX = bodyX + bodyW - 4;
            int trackTop = bodyY;
            int trackH = visibleLines * 10 - 2;
            context.fill(trackX, trackTop, trackX + 2, trackTop + trackH, 0x33785F44);
            int thumbH = Math.max(12, Math.round(trackH * (visibleLines / (float) lines.size())));
            int thumbY = trackTop + Math.round((trackH - thumbH) * (this.bodyScrollLines / (float) curMaxScroll));
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xCC9E6B2C);
        }

        // 右下角淡墨提示
        String hint;
        if (!this.textRevealed) {
            hint = "点击或按空格展阅全文";
        } else if (this.maxBodyScrollLines > 0) {
            hint = (this.bodyScrollLines < this.maxBodyScrollLines ? "▼ 滚轮翻阅更多 · " : "▲ 滚轮回看上文 · ")
                    + "数字键 1-9 择言 · ESC 告辞";
        } else {
            hint = "数字键 1-9 择言 · ESC/H 告辞";
        }
        int hintW = this.textRenderer.getWidth(hint);
        context.drawText(this.textRenderer, hint, panelX + SCROLL_W - hintW - 24, panelY + SCROLL_H - 22, 0xAA785F44, false);

        // 5. 右上方悬浮宣纸选签列表
        renderChoices(context, panelX, panelY, mouseX, mouseY);

        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private static void drawUnrollingDialogueScroll(DrawContext ctx, int left, int top, float progress) {
        float p = MathHelper.clamp(progress, 0.0F, 1.0F);
        int centerX = left + SCROLL_W / 2;
        int maxHalf = (SCROLL_W - ROLLER_W * 2) / 2;
        int curHalf = Math.round(maxHalf * p);

        if (curHalf > 0) {
            int bodyW = curHalf * 2;
            int u = SCROLL_W / 2 - curHalf;
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_SCROLL_BG,
                    centerX - curHalf, top, (float) u, 0.0F,
                    bodyW, SCROLL_H, SCROLL_W, SCROLL_H);
        }
        // 左紫檀轴柄
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_SCROLL_BG,
                centerX - curHalf - ROLLER_W, top, 0.0F, 0.0F,
                ROLLER_W, SCROLL_H, SCROLL_W, SCROLL_H);
        // 右紫檀轴柄
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_SCROLL_BG,
                centerX + curHalf, top, (float) (SCROLL_W - ROLLER_W), 0.0F,
                ROLLER_W, SCROLL_H, SCROLL_W, SCROLL_H);
    }

    private void renderChoices(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        this.choiceHits.clear();
        List<DialogueOption> options = this.payload.options();
        if (options.isEmpty()) {
            return;
        }

        int choiceW = CHOICE_TEX_W;
        int choiceH = CHOICE_TEX_H;
        int gap = 3;

        int totalH = options.size() * choiceH + (options.size() - 1) * gap;
        int startX = panelX + SCROLL_W - choiceW - 18;
        int startY = Math.max(8, panelY - totalH - 6);

        for (int i = 0; i < options.size(); i++) {
            DialogueOption opt = options.get(i);
            int cy = startY + i * (choiceH + gap);
            ChoiceHit hit = new ChoiceHit(startX, cy, choiceW, choiceH, opt, i);
            this.choiceHits.add(hit);

            boolean hovered = opt.enabled() && hit.contains(mouseX, mouseY);
            Identifier stripTex = hovered ? TEX_CHOICE_HOVER : TEX_CHOICE_NORMAL;
            context.drawTexture(RenderPipelines.GUI_TEXTURED, stripTex,
                    startX, cy, 0.0F, 0.0F,
                    choiceW, choiceH, CHOICE_TEX_W, CHOICE_TEX_H);

            if (!opt.enabled()) {
                context.fill(startX + 1, cy + 1, startX + choiceW - 1, cy + choiceH - 1, 0x55A89B86);
            }

            // 序号 + 古典印签徽章 + 选项墨字
            int tx = startX + 10;
            int ty = cy + 8;
            String num = (i + 1) + ".";
            int numColor = !opt.enabled() ? 0xFF8C7E6B : (hovered ? XianxiaUiTheme.INK_CINNABAR : XianxiaUiTheme.INK_GOLD);
            context.drawText(this.textRenderer, num, tx, ty, numColor, false);
            tx += this.textRenderer.getWidth(num) + 4;

            if (!opt.badge().isEmpty()) {
                int badgeW = this.textRenderer.getWidth(opt.badge()) + 8;
                int badgeBg = sealBadgeColor(opt.badge(), opt.enabled());
                context.fill(tx, cy + 5, tx + badgeW, cy + choiceH - 5, badgeBg);
                XianxiaUiTheme.drawBorder(context, tx, cy + 5, badgeW, choiceH - 10,
                        opt.enabled() ? 0x55FFF2D8 : 0x33665A4A);
                context.drawText(this.textRenderer, opt.badge(), tx + 4, ty,
                        opt.enabled() ? 0xFFFAF3E4 : 0xFFD2C8B6, false);
                tx += badgeW + 6;
            }

            int maxLabelW = startX + choiceW - tx - 8;
            String label = this.textRenderer.trimToWidth(opt.label(), Math.max(24, maxLabelW));
            int labelColor = !opt.enabled() ? 0xFF8C7E6B : (hovered ? XianxiaUiTheme.INK_TITLE : XianxiaUiTheme.INK_TEXT);
            context.drawText(this.textRenderer, label, tx, ty, labelColor, false);
        }
    }

    /** 传统矿物颜料印签色（朱砂/石青/松绿/藤黄/紫檀），在温润宣纸上极清晰雅致。 */
    private static int sealBadgeColor(String badge, boolean enabled) {
        if (!enabled) {
            return 0xFF8A7E6E;
        }
        return switch (badge) {
            case "委托", "悬赏" -> 0xFFB03A2E; // 朱砂印
            case "请教", "问询" -> 0xFF2B647A; // 石青印
            case "闲谈", "论道" -> 0xFF2B735C; // 松绿印
            case "温养", "传承", "已得" -> 0xFFA67322; // 鎏金藤黄印
            case "易物", "交易", "拜师", "交友" -> 0xFF6B467C; // 丁香紫印
            case "返回" -> 0xFF5A656B; // 墨青印
            default -> 0xFF6E5740; // 紫檀褐印
        };
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (ChoiceHit hit : this.choiceHits) {
                if (hit.option().enabled() && hit.contains(click.x(), click.y())) {
                    selectOption(hit.option());
                    return true;
                }
            }
            if (!this.textRevealed) {
                this.textRevealed = true;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.maxBodyScrollLines > 0 && verticalAmount != 0) {
            if (!this.textRevealed) {
                this.textRevealed = true;
            }
            int step = verticalAmount > 0 ? -1 : 1;
            this.bodyScrollLines = Math.clamp(this.bodyScrollLines + step, 0, this.maxBodyScrollLines);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (DialogueKeybind.matches(input)) {
            this.close();
            return true;
        }
        if ((input.key() == GLFW.GLFW_KEY_SPACE || input.key() == GLFW.GLFW_KEY_ENTER) && !this.textRevealed) {
            this.textRevealed = true;
            return true;
        }
        if (this.maxBodyScrollLines > 0 && input.key() == GLFW.GLFW_KEY_UP) {
            this.bodyScrollLines = Math.max(0, this.bodyScrollLines - 1);
            return true;
        }
        if (this.maxBodyScrollLines > 0 && input.key() == GLFW.GLFW_KEY_DOWN) {
            this.bodyScrollLines = Math.min(this.maxBodyScrollLines, this.bodyScrollLines + 1);
            return true;
        }
        int numIdx = -1;
        if (input.key() >= GLFW.GLFW_KEY_1 && input.key() <= GLFW.GLFW_KEY_9) {
            numIdx = input.key() - GLFW.GLFW_KEY_1;
        }
        if (numIdx >= 0 && numIdx < this.payload.options().size()) {
            DialogueOption opt = this.payload.options().get(numIdx);
            if (opt.enabled()) {
                selectOption(opt);
                return true;
            }
        }
        return super.keyPressed(input);
    }

    private void selectOption(DialogueOption option) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.15F);
        }
        if ("close".equals(option.id())) {
            this.close();
            return;
        }
        if (ClientPlayNetworking.canSend(DialogueChoicePayload.ID)) {
            ClientPlayNetworking.send(new DialogueChoicePayload(this.payload.speakerId(), option.id()));
        }
    }
}
