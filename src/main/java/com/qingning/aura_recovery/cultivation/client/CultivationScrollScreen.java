package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.CultivationStats;
import com.qingning.aura_recovery.cultivation.CultivationTechniques;
import com.qingning.aura_recovery.cultivation.SeaOfConsciousness;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritRootGrade;
import com.qingning.aura_recovery.cultivation.TechniqueMastery;
import com.qingning.aura_recovery.cultivation.TribulationManager;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import com.qingning.aura_recovery.network.BreakthroughRequestPayload;
import com.qingning.aura_recovery.network.SelectSwordIntentPayload;
import com.qingning.aura_recovery.network.SelectTechniquePayload;
import com.qingning.aura_recovery.body.BodyData;
import com.qingning.aura_recovery.body.BodyRealm;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.sword.SwordHeartRealm;
import com.qingning.aura_recovery.sword.SwordIntentStyle;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 古风横幅多页「修炼卷轴」界面（支持无限功法自动分页）：
 * <ul>
 *   <li>第 1 卷（境界与灵气）：左栏展示五行灵根、境界/修为/灵气/体魄/气血/战力；右栏展示天地灵气、神识识海与破境/天劫按钮；</li>
 *   <li>第 2+ 卷（功法谱）：左右双栏每页展示 8 门功法（含入门→圆满熟练度进度条与主修切换），超出自动新增页码。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class CultivationScrollScreen extends Screen {

    private static final Identifier SCROLL_TEXTURE =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/cultivation_scroll_rich.png");
    private static final int SCROLL_TEX_W = 340;
    private static final int SCROLL_TEX_H = 202;
    private static final int SCROLL_WIDTH = 304;
    private static final int SCROLL_HEIGHT = 176;
    private static final int ROLLER_WIDTH = 19;
    private static final int LEFT_COL_OFFSET = 16;
    private static final int RIGHT_COL_OFFSET = 164;
    private static final int COL_WIDTH = 124;
    private static final double UNROLL_DURATION_MS = 280.0;
    private static final int TECHS_PER_COL = 4;
    private static final int TECHS_PER_PAGE = TECHS_PER_COL * 2;

    // 宣纸墨色系
    private static final int INK_TITLE = 0xFF3B2414;
    private static final int INK_TEXT = 0xFF2B1D12;
    private static final int INK_MUTED = 0xFF6E5740;
    private static final int INK_BLOOD = 0xFF8F2424;
    private static final int INK_READY = 0xFF1A6B4A;
    private static final int INK_TRIBULATION = 0xFF6D28A8;
    private static final int INK_AURA_RICH = 0xFF1A7A70;
    private static final int DIVIDER = 0x668B6D4B;
    private static final int BAR_BG = 0xFFCCB999;
    private static final int BAR_BORDER = 0xFF8B7355;
    private static final int BAR_REALM = 0xFF2B8A6E;
    private static final int BAR_REALM_READY = 0xFFD49B2A;
    private static final int BAR_QI = 0xFF2A7FB8;
    private static final int BAR_PHYSIQUE = 0xFFB86B2A;

    private record TechRowHit(int x, int y, int w, int h, String techId) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private record ForgetBtnHit(int x, int y, int w, int h, String techId) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private record ScrollBtnHit(int x, int y, int w, int h, Text label, int accent, boolean enabled, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private long openedAtMs;
    private int page = 0;
    private final List<ScrollBtnHit> scrollButtons = new ArrayList<>();
    private final List<TechRowHit> techHitBoxes = new ArrayList<>();
    private final List<ForgetBtnHit> forgetHitBoxes = new ArrayList<>();
    private String pendingForgetId = "";
    private long pendingForgetUntilMs = 0L;

    public CultivationScrollScreen() {
        super(Text.translatable("screen.aura_recovery.cultivation_scroll"));
    }

    private int scrollLeft() {
        return (this.width - SCROLL_WIDTH) / 2;
    }

    private int scrollTop() {
        return (this.height - SCROLL_HEIGHT) / 2 - 8;
    }

    private int totalPages() {
        ClientPlayerEntity player = this.client == null ? null : this.client.player;
        int techCount = player == null ? 0 : CultivationData.techniques(player).size();
        int techPages = Math.max(1, (techCount + TECHS_PER_PAGE - 1) / TECHS_PER_PAGE);
        return 3 + techPages; // 0=境界, 1=剑道, 2=体道, 3+=功法
    }

    private float unrollProgress() {
        double elapsed = Util.getMeasuringTimeMs() - this.openedAtMs;
        float t = MathHelper.clamp((float) (elapsed / UNROLL_DURATION_MS), 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    @Override
    protected void init() {
        this.openedAtMs = Util.getMeasuringTimeMs();
        updateControls(1.0F);
    }

    private void setPage(int nextPage) {
        this.page = Math.max(0, Math.min(totalPages() - 1, nextPage));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (CultivationScrollKeybind.matches(input)) {
            this.close();
            return true;
        }
        ClientPlayerEntity player = this.client == null ? null : this.client.player;
        if (player != null && CultivationData.stage(player) == CultivationStage.MORTAL) {
            return super.keyPressed(input);
        }
        if (input.key() == GLFW.GLFW_KEY_LEFT && this.page > 0) {
            setPage(this.page - 1);
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_RIGHT && this.page < totalPages() - 1) {
            setPage(this.page + 1);
            return true;
        }
        return super.keyPressed(input);
    }

    private record IntentRowHit(int x, int y, int w, int h, String intentId) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<IntentRowHit> intentHitBoxes = new ArrayList<>();

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            // 顶沿书签页签点击直达
            ClientPlayerEntity p = this.client == null ? null : this.client.player;
            if (p != null && CultivationData.stage(p) != CultivationStage.MORTAL && unrollProgress() >= 0.85F) {
                int left = scrollLeft();
                int top = scrollTop();
                int tabW = 44;
                int gap = 5;
                int totalW = 4 * tabW + 3 * gap;
                int startX = left + (SCROLL_WIDTH - totalW) / 2;
                int baseY = top - 14;
                for (int i = 0; i < 4; i++) {
                    int tx = startX + i * (tabW + gap);
                    if (click.x() >= tx && click.x() <= tx + tabW && click.y() >= baseY && click.y() <= top + 4) {
                        p.playSound(net.minecraft.sound.SoundEvents.ITEM_BOOK_PAGE_TURN, 0.55F, 1.05F);
                        setPage(i);
                        return true;
                    }
                }
            }
            for (ScrollBtnHit btn : this.scrollButtons) {
                if (btn.enabled() && btn.contains(click.x(), click.y())) {
                    if (this.client != null && this.client.player != null) {
                        this.client.player.playSound(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.15F);
                    }
                    btn.action().run();
                    return true;
                }
            }
        }
        if (click.button() == 0 && this.page == 1) {
            for (IntentRowHit hit : this.intentHitBoxes) {
                if (hit.contains(click.x(), click.y())) {
                    if (ClientPlayNetworking.canSend(SelectSwordIntentPayload.ID)) {
                        ClientPlayNetworking.send(new SelectSwordIntentPayload(hit.intentId()));
                    }
                    return true;
                }
            }
        }
        if (click.button() == 0 && this.page >= 3) {
            long nowMs = Util.getMeasuringTimeMs();
            for (ForgetBtnHit fhit : this.forgetHitBoxes) {
                if (fhit.contains(click.x(), click.y())) {
                    if (fhit.techId().equals(this.pendingForgetId) && nowMs <= this.pendingForgetUntilMs) {
                        this.pendingForgetId = "";
                        this.pendingForgetUntilMs = 0L;
                        if (ClientPlayNetworking.canSend(com.qingning.aura_recovery.network.ForgetTechniquePayload.ID)) {
                            ClientPlayNetworking.send(new com.qingning.aura_recovery.network.ForgetTechniquePayload(fhit.techId()));
                        }
                    } else {
                        this.pendingForgetId = fhit.techId();
                        this.pendingForgetUntilMs = nowMs + 3000L;
                    }
                    if (this.client != null && this.client.player != null) {
                        this.client.player.playSound(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.0F);
                    }
                    return true;
                }
            }
            for (TechRowHit hit : this.techHitBoxes) {
                if (hit.contains(click.x(), click.y())) {
                    if (ClientPlayNetworking.canSend(SelectTechniquePayload.ID)) {
                        ClientPlayNetworking.send(new SelectTechniquePayload(hit.techId()));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        super.renderBackground(context, mouseX, mouseY, deltaTicks);
        drawUnrollingScroll(context, unrollProgress());
    }

    private void drawUnrollingScroll(DrawContext context, float progress) {
        int fullLeft = scrollLeft() - 18;
        int top = scrollTop() - 4;
        int centerX = fullLeft + SCROLL_TEX_W / 2;

        int maxBodyHalf = (SCROLL_TEX_W - ROLLER_WIDTH * 2) / 2;
        int curBodyHalf = Math.round(maxBodyHalf * progress);

        if (curBodyHalf > 0) {
            int bodyW = curBodyHalf * 2;
            int u = SCROLL_TEX_W / 2 - curBodyHalf;
            context.drawTexture(
                    RenderPipelines.GUI_TEXTURED,
                    SCROLL_TEXTURE,
                    centerX - curBodyHalf, top,
                    (float) u, 0.0F,
                    bodyW, SCROLL_TEX_H,
                    SCROLL_TEX_W, SCROLL_TEX_H);
        }

        // 左右紫檀翠玉卷轴柄（携垂坠朱红双流苏随展开向两侧丝滑滑开！）
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                SCROLL_TEXTURE,
                centerX - curBodyHalf - ROLLER_WIDTH, top,
                0.0F, 0.0F,
                ROLLER_WIDTH, SCROLL_TEX_H,
                SCROLL_TEX_W, SCROLL_TEX_H);

        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                SCROLL_TEXTURE,
                centerX + curBodyHalf, top,
                (float) (SCROLL_TEX_W - ROLLER_WIDTH), 0.0F,
                ROLLER_WIDTH, SCROLL_TEX_H,
                SCROLL_TEX_W, SCROLL_TEX_H);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        float unroll = unrollProgress();
        int total = totalPages();
        if (this.page >= total) {
            this.page = total - 1;
        }
        updateControls(unroll);

        super.render(context, mouseX, mouseY, deltaTicks);

        if (unroll < 0.85F) {
            return;
        }

        MinecraftClient client = this.client;
        ClientPlayerEntity player = client == null ? null : client.player;
        if (player == null) {
            return;
        }

        int left = scrollLeft();
        int top = scrollTop();

        if (CultivationData.stage(player) == CultivationStage.MORTAL) {
            this.techHitBoxes.clear();
            renderMortalBlankScroll(context, left, top);
            return;
        }

        String chapterKey = switch (this.page) {
            case 0 -> "screen.aura_recovery.cultivation_scroll.tab_realm";
            case 1 -> "screen.aura_recovery.cultivation_scroll.tab_sword";
            case 2 -> "screen.aura_recovery.cultivation_scroll.tab_body";
            default -> "screen.aura_recovery.cultivation_scroll.tab_techniques";
        };
        Text pageLabel = Text.translatable(chapterKey).append(Text.literal(" " + (this.page + 1) + "/" + total));
        int pw = this.textRenderer.getWidth(pageLabel);
        context.drawText(this.textRenderer, pageLabel, left + (SCROLL_WIDTH - pw) / 2, top + SCROLL_HEIGHT + 8, 0xFFF2E4C6, true);

        this.techHitBoxes.clear();
        this.forgetHitBoxes.clear();
        this.intentHitBoxes.clear();
        if (this.page == 0) {
            renderRealmLeftColumn(context, player, left + LEFT_COL_OFFSET, top + 24, COL_WIDTH, mouseX, mouseY);
            renderRealmRightColumn(context, player, left + RIGHT_COL_OFFSET, top + 24, COL_WIDTH, mouseX, mouseY);
        } else if (this.page == 1) {
            renderSwordPage(context, player, left, top + 24, mouseX, mouseY);
        } else if (this.page == 2) {
            renderBodyPage(context, player, left, top + 24, mouseX, mouseY);
        } else {
            renderTechniquesSpread(context, player, left, top + 24, this.page - 3, mouseX, mouseY);
        }

        // 绘制古卷顶沿宣纸书签页签（境界 / 剑道 / 体道 / 功法，点击直达！）
        drawTopBookmarkTabs(context, left, top, mouseX, mouseY);

        // 绘制古卷印章鎏金风按钮（破境 / 上一卷 / 下一卷）
        for (ScrollBtnHit btn : this.scrollButtons) {
            boolean hovered = btn.enabled() && btn.contains(mouseX, mouseY);
            com.qingning.aura_recovery.client.ui.XianxiaUiTheme.drawScrollButton(
                    context, this.textRenderer, btn.x(), btn.y(), btn.w(), btn.h(),
                    btn.label(), btn.accent(), hovered, btn.enabled());
        }
    }

    /** 顶沿古籍宣纸书签页签（打破顶边平直感，选中项微浮并点朱砂印）。 */
    private void drawTopBookmarkTabs(DrawContext context, int left, int top, int mouseX, int mouseY) {
        String[] tabKeys = {
                "screen.aura_recovery.cultivation_scroll.tab_realm",
                "screen.aura_recovery.cultivation_scroll.tab_sword",
                "screen.aura_recovery.cultivation_scroll.tab_body",
                "screen.aura_recovery.cultivation_scroll.tab_techniques"
        };
        int tabW = 44;
        int gap = 5;
        int totalW = tabKeys.length * tabW + (tabKeys.length - 1) * gap;
        int startX = left + (SCROLL_WIDTH - totalW) / 2;
        int baseY = top - 11;

        for (int i = 0; i < tabKeys.length; i++) {
            boolean selected = (i < 3 && this.page == i) || (i == 3 && this.page >= 3);
            int tx = startX + i * (tabW + gap);
            int ty = selected ? baseY - 3 : baseY;
            int th = selected ? 18 : 15;
            boolean hovered = mouseX >= tx && mouseX <= tx + tabW && mouseY >= ty && mouseY <= ty + th;

            int bgTop = selected ? 0xFFF3E6CA : (hovered ? 0xFFE6D5B4 : 0xD8CBB896);
            int bgBot = selected ? 0xFFE4D1AD : (hovered ? 0xFFD6C098 : 0xD8B5A07D);
            int border = selected ? 0xFFB87E1E : 0xCC7F6644;
            context.fillGradient(tx, ty, tx + tabW, ty + th, bgTop, bgBot);
            // 上左右三面细金/褐边，底边自然融入卷轴锦绫
            context.fill(tx, ty, tx + tabW, ty + 1, border);
            context.fill(tx, ty, tx + 1, ty + th, border);
            context.fill(tx + tabW - 1, ty, tx + tabW, ty + th, border);
            if (selected) {
                // 书签顶端朱砂小红印点缀
                context.fill(tx + tabW / 2 - 4, ty + 1, tx + tabW / 2 + 4, ty + 3, 0xFFB83228);
            }
            Text label = Text.translatable(tabKeys[i]);
            int lw = this.textRenderer.getWidth(label);
            context.drawText(this.textRenderer, label, tx + (tabW - lw) / 2, ty + (selected ? 5 : 4),
                    selected ? INK_TITLE : INK_MUTED, false);
        }
    }

    /** 未破凡入道前呈现「无字残卷」：隐藏境界、灵根与功法，仅留一缕极简墨迹意境。 */
    private void renderMortalBlankScroll(DrawContext context, int left, int top) {
        int centerX = left + SCROLL_WIDTH / 2;
        Text title = Text.translatable("screen.aura_recovery.cultivation_scroll.mortal_title");
        int tw = this.textRenderer.getWidth(title);
        context.drawText(this.textRenderer, title, centerX - tw / 2, top + 48, INK_TITLE, false);

        context.fill(centerX - 38, top + 64, centerX + 38, top + 65, DIVIDER);

        Text line1 = Text.translatable("screen.aura_recovery.cultivation_scroll.mortal_body_1");
        int w1 = this.textRenderer.getWidth(line1);
        context.drawText(this.textRenderer, line1, centerX - w1 / 2, top + 78, INK_MUTED, false);

        Text line2 = Text.translatable("screen.aura_recovery.cultivation_scroll.mortal_body_2");
        int w2 = this.textRenderer.getWidth(line2);
        context.drawText(this.textRenderer, line2, centerX - w2 / 2, top + 96, INK_MUTED, false);
    }

    private void updateControls(float unroll) {
        this.scrollButtons.clear();
        boolean readyShow = unroll >= 0.85F;
        ClientPlayerEntity player = this.client == null ? null : this.client.player;
        boolean isMortal = player == null || CultivationData.stage(player) == CultivationStage.MORTAL;
        if (!readyShow || isMortal) {
            return;
        }
        int left = scrollLeft();
        int top = scrollTop();
        int total = totalPages();

        this.scrollButtons.add(new ScrollBtnHit(
                left + 26, top + SCROLL_HEIGHT + 4, 62, 16,
                Text.translatable("screen.aura_recovery.cultivation_scroll.prev_page"),
                0xFFD2AD62, this.page > 0, () -> setPage(this.page - 1)));

        this.scrollButtons.add(new ScrollBtnHit(
                left + SCROLL_WIDTH - 88, top + SCROLL_HEIGHT + 4, 62, 16,
                Text.translatable("screen.aura_recovery.cultivation_scroll.next_page"),
                0xFFD2AD62, this.page < total - 1, () -> setPage(this.page + 1)));

        if (this.page == 0) {
            CultivationStage stage = CultivationData.stage(player);
            com.qingning.aura_recovery.cultivation.SubRealm sub = CultivationData.subRealm(player);
            Text label;
            int accent;
            boolean active;
            if (stage.isLast() && sub.isPeak()) {
                label = Text.translatable("screen.aura_recovery.cultivation_scroll.btn_max");
                accent = 0xFF8B7355;
                active = false;
            } else if (!sub.isPeak()) {
                label = Text.translatable("screen.aura_recovery.cultivation_scroll.btn_minor_breakthrough",
                        Text.translatable(sub.next().translationKey()));
                accent = 0xFF288C78;
                active = isBreakthroughReady(player, stage);
            } else {
                CultivationStage next = stage.next();
                boolean needsTrib = TribulationManager.requiresTribulation(next);
                label = Text.translatable(needsTrib
                        ? "screen.aura_recovery.cultivation_scroll.btn_tribulation"
                        : "screen.aura_recovery.cultivation_scroll.btn_breakthrough");
                accent = needsTrib ? 0xFFC47BFF : 0xFFE65B4B;
                active = isBreakthroughReady(player, stage);
            }
            this.scrollButtons.add(new ScrollBtnHit(
                    left + RIGHT_COL_OFFSET + (COL_WIDTH - 88) / 2, top + 132, 88, 18,
                    label, accent, active, () -> {
                        if (ClientPlayNetworking.canSend(BreakthroughRequestPayload.ID)) {
                            ClientPlayNetworking.send(new BreakthroughRequestPayload());
                        }
                        this.close();
                    }));
        }
    }

    private boolean isBreakthroughReady(ClientPlayerEntity player, CultivationStage stage) {
        if (stage == CultivationStage.MORTAL) {
            return false;
        }
        com.qingning.aura_recovery.cultivation.SubRealm sub = CultivationData.subRealm(player);
        if (stage.isLast() && sub.isPeak()) {
            return false;
        }
        double realm = CultivationStats.realmOf(player);
        double cap = sub.isPeak() ? stage.next().entryValue() : CultivationProgression.subRealmCap(stage, sub);
        if (realm < cap - 0.5) {
            return false;
        }
        int curIns = CultivationData.insight(player);
        int reqIns = CultivationProgression.requiredInsightForNext(stage, sub);
        if (curIns < reqIns) {
            int curMind = CultivationData.mindState(player);
            int demonicMin = (int) Math.ceil(reqIns * 0.8);
            boolean canDemonicForce = CultivationData.isDemonicMind(curMind)
                    && curIns >= demonicMin
                    && player.getHealth() > player.getMaxHealth() * 0.5F + 1.0F;
            if (!canDemonicForce) {
                return false;
            }
        }
        int roots = CultivationData.spiritRoots(player);
        double qiCost = sub.isPeak()
                ? SpiritElement.breakthroughQiCost(stage, roots)
                : CultivationProgression.minorBreakthroughQiCost(stage, sub);
        return qiCost <= 0.0 || CultivationData.qi(player) >= qiCost - 1e-6;
    }

    private void renderRealmLeftColumn(DrawContext context, ClientPlayerEntity player, int x, int y, int width, int mouseX, int mouseY) {
        CultivationStage stage = CultivationData.stage(player);
        double realm = CultivationStats.realmOf(player);
        double qi = CultivationData.qi(player);
        double physique = CultivationData.physique(player);
        int roots = CultivationData.spiritRoots(player);
        SpiritRootGrade grade = CultivationData.spiritRootGrade(player);

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.overview"),
                x, y, INK_TITLE, false);
        y += 10;
        context.fill(x, y, x + width, y + 1, DIVIDER);
        y += 4;

        int rootRowY = y;
        renderSpiritRootBar(context, x, rootRowY, width, roots, grade);
        y += 16;

        com.qingning.aura_recovery.cultivation.SubRealm sub = CultivationData.subRealm(player);
        Text stageName = Text.translatable(stage.translationKey());
        Text realmLine;
        if (stage != CultivationStage.MORTAL) {
            Text fullStage = Text.translatable("hud.aura_recovery.stage_sub",
                    stageName, Text.translatable(sub.translationKey()));
            realmLine = Text.translatable("screen.aura_recovery.cultivation_scroll.stage", fullStage);
        } else {
            realmLine = Text.translatable("screen.aura_recovery.cultivation_scroll.stage", stageName);
        }
        drawFitText(context, realmLine, x, y, width, INK_TEXT);
        y += 11;

        double target = sub.isPeak()
                ? (stage.isLast() ? stage.maxValue() : stage.next().entryValue())
                : CultivationProgression.subRealmCap(stage, sub);
        double base = CultivationProgression.subRealmFloor(stage, sub);
        double denom = Math.max(1.0, target - base);
        double realmProgress = Math.max(0.0, Math.min(1.0, (realm - base) / denom));
        boolean canBreakthrough = !(stage.isLast() && sub.isPeak()) && realm >= target - 0.5;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.realm", fmt(realm), fmt(target)),
                x, y, canBreakthrough ? INK_READY : INK_TEXT, false);
        y += 9;
        drawProgressBar(context, x, y, width, 4, realmProgress, canBreakthrough ? BAR_REALM_READY : BAR_REALM);
        y += 8;

        // 游历感悟门槛与正魔双极心性展示（取消心性硬门槛）
        int curIns = CultivationData.insight(player);
        int reqIns = CultivationProgression.requiredInsightForNext(stage, sub);
        int curMind = CultivationData.mindState(player);
        drawFitText(context,
                Text.translatable("screen.aura_recovery.cultivation_scroll.insight", curIns, reqIns),
                x, y, width, curIns >= reqIns ? INK_READY : INK_MUTED);
        y += 9;
        String signedMind = (curMind > 0 ? "+" : "") + curMind;
        drawFitText(context,
                Text.translatable("screen.aura_recovery.cultivation_scroll.mind_state",
                        signedMind, Text.translatable(CultivationData.mindAlignmentTranslationKey(curMind))),
                x, y, width, CultivationData.mindAlignmentColor(curMind));
        y += 9;

        double maxQi = CultivationProgression.maxQi(stage, sub, roots);
        if (maxQi <= 0.0) {
            context.drawText(this.textRenderer,
                    Text.translatable("screen.aura_recovery.cultivation_scroll.qi_locked"),
                    x, y, INK_MUTED, false);
            y += 10;
        } else {
            context.drawText(this.textRenderer,
                    Text.translatable("screen.aura_recovery.cultivation_scroll.qi", fmt(qi), fmt(maxQi)),
                    x, y, INK_TEXT, false);
            y += 8;
            drawProgressBar(context, x, y, width, 4, Math.min(1.0, qi / maxQi), BAR_QI);
            y += 7;
        }

        double bodyProgress = CultivationProgression.physiqueProgress(physique);
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.physique",
                        fmt(physique), fmt(CultivationProgression.BODY_FULL_PHYSIQUE)),
                x, y, INK_TEXT, false);
        y += 8;
        drawProgressBar(context, x, y, width, 4, bodyProgress, BAR_PHYSIQUE);
        y += 7;

        float hp = player.getHealth();
        float maxHp = player.getMaxHealth();
        float absorption = player.getAbsorptionAmount();
        Text hpText = absorption > 0.05F
                ? Text.translatable("screen.aura_recovery.cultivation_scroll.health_abs", fmt(hp), fmt(maxHp), fmt(absorption))
                : Text.translatable("screen.aura_recovery.cultivation_scroll.health", fmt(hp), fmt(maxHp));
        drawFitText(context, hpText, x, y, width, INK_BLOOD);
        y += 10;

        int armor = player.getArmor();
        double attack = player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.combat", armor, fmt(attack)),
                x, y, INK_TEXT, false);

        if (mouseX >= x && mouseX <= x + width && mouseY >= rootRowY && mouseY <= rootRowY + 12) {
            List<Text> tip = new ArrayList<>();
            tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_grade",
                    Text.translatable(grade.translationKey()),
                    Text.translatable(SpiritElement.countTranslationKey(roots))));
            List<SpiritElement> ownedRoots = SpiritElement.fromMask(roots);
            if (!ownedRoots.isEmpty()) {
                net.minecraft.text.MutableText names = Text.empty();
                for (int i = 0; i < ownedRoots.size(); i++) {
                    if (i > 0) {
                        names.append(Text.literal(" · "));
                    }
                    SpiritElement el = ownedRoots.get(i);
                    names.append(Text.translatable(el.translationKey()).withColor(0xFF000000 | el.color()));
                }
                tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_elements", names));
            }
            tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_eff",
                    Math.round(grade.efficiencyMultiplier() * 100.0),
                    Math.round(grade.matchingMultiplier() * 100.0)));
            tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_cap",
                    Math.round(SpiritElement.qiCapacityMultiplier(roots) * 100.0)));
            tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_stone_qi",
                    Math.round(SpiritElement.stoneQiRootMultiplier(roots) * 100.0)));
            tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_breakthrough",
                    Math.round(SpiritElement.breakthroughQiMultiplier(roots) * 100.0)));
            double nextQiCost = SpiritElement.breakthroughQiCost(stage, roots);
            if (nextQiCost > 0.0) {
                tip.add(Text.translatable("screen.aura_recovery.cultivation_scroll.root_tip_cost", fmt(nextQiCost)));
            }
            context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
        }
    }

    private void renderRealmRightColumn(DrawContext context, ClientPlayerEntity player, int x, int y, int width, int mouseX, int mouseY) {
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.aura_section"),
                x, y, INK_TITLE, false);
        y += 10;
        context.fill(x, y, x + width, y + 1, DIVIDER);
        y += 5;

        WorldAuraManager.AuraReading aura = ClientAuraState.current();
        int auraColor = aura.totalDensity() >= WorldAuraManager.RICH_THRESHOLD ? INK_AURA_RICH : INK_TEXT;
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.aura",
                        fmt(aura.totalDensity()), Text.translatable(aura.tierTranslationKey())),
                x, y, auraColor, false);
        y += 11;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.aura_world_short", fmt(aura.worldDensity())),
                x, y, INK_MUTED, false);
        y += 10;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.aura_chunk_short", fmt(aura.chunkBonus())),
                x, y, INK_MUTED, false);
        y += 12;

        CultivationStage stage = CultivationData.stage(player);
        Text seaState = SeaOfConsciousness.isUnlocked(player)
                ? Text.translatable("screen.aura_recovery.cultivation_scroll.unlocked")
                : Text.translatable("screen.aura_recovery.cultivation_scroll.locked");
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.spirit", fmt(stage.shenShiRange()), seaState),
                x, y, INK_TEXT, false);

        int sepY = scrollTop() + 92;
        context.fill(x, sepY, x + width, sepY + 1, DIVIDER);

        int infoY = sepY + 5;
        if (stage.isLast()) {
            context.drawText(this.textRenderer,
                    Text.translatable("screen.aura_recovery.cultivation_scroll.btn_max"),
                    x, infoY, INK_MUTED, false);
            return;
        }

        CultivationStage next = stage.next();
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.next_stage",
                        Text.translatable(next.translationKey())),
                x, infoY, INK_TITLE, false);
        infoY += 10;

        int roots = CultivationData.spiritRoots(player);
        double qiCost = SpiritElement.breakthroughQiCost(stage, roots);
        if (qiCost > 0.0) {
            boolean enoughQi = CultivationData.qi(player) >= qiCost - 1e-6;
            context.drawText(this.textRenderer,
                    Text.translatable("screen.aura_recovery.cultivation_scroll.need_qi", fmt(qiCost)),
                    x, infoY, enoughQi ? INK_READY : INK_BLOOD, false);
            infoY += 9;
        }

        if (TribulationManager.requiresTribulation(next)) {
            int waves = TribulationManager.waveCountFor(next);
            boolean demonic = CultivationData.isDemonicMind(CultivationData.mindState(player));
            context.drawText(this.textRenderer,
                    Text.translatable(demonic
                            ? "screen.aura_recovery.cultivation_scroll.demonic_tribulation_warn"
                            : "screen.aura_recovery.cultivation_scroll.tribulation_warn", waves),
                    x, infoY, demonic ? 0xFF8F1428 : INK_TRIBULATION, false);
        } else {
            context.drawText(this.textRenderer,
                    Text.translatable("screen.aura_recovery.cultivation_scroll.no_tribulation"),
                    x, infoY, INK_MUTED, false);
        }
    }

    private void renderTechniquesSpread(DrawContext context, ClientPlayerEntity player, int left, int topY, int techPageIdx, int mouseX, int mouseY) {
        int leftColX = left + LEFT_COL_OFFSET;
        int leftColW = COL_WIDTH;
        int rightColX = left + RIGHT_COL_OFFSET;
        int rightColW = COL_WIDTH;

        List<String> learned = CultivationData.techniques(player);
        String activeMindId = CultivationData.activeMindTechnique(player);

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.techniques_cap",
                        learned.size(), CultivationData.MAX_LEARNED_TECHNIQUES),
                leftColX, topY, INK_TITLE, false);
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.tech_click_hint"),
                rightColX, topY, INK_MUTED, false);
        context.fill(leftColX, topY + 10, leftColX + leftColW, topY + 11, DIVIDER);
        context.fill(rightColX, topY + 10, rightColX + rightColW, topY + 11, DIVIDER);

        if (learned.isEmpty()) {
            context.drawText(this.textRenderer,
                    Text.translatable("cultivation.technique.none"),
                    leftColX, topY + 18, INK_MUTED, false);
            return;
        }

        long nowMs = Util.getMeasuringTimeMs();
        if (!this.pendingForgetId.isEmpty() && nowMs > this.pendingForgetUntilMs) {
            this.pendingForgetId = "";
        }

        int startIdx = techPageIdx * TECHS_PER_PAGE;
        int endIdx = Math.min(learned.size(), startIdx + TECHS_PER_PAGE);

        for (int idx = startIdx; idx < endIdx; idx++) {
            int local = idx - startIdx;
            boolean onLeft = local < TECHS_PER_COL;
            int colX = onLeft ? leftColX : rightColX;
            int colW = onLeft ? leftColW : rightColW;
            int rowIdx = onLeft ? local : (local - TECHS_PER_COL);
            int ry = topY + 16 + rowIdx * 28;

            String rawId = learned.get(idx);
            Optional<CultivationTechniques.Technique> techOpt = CultivationTechniques.findByString(rawId);
            boolean isActive = false;
            if (techOpt.isPresent()) {
                CultivationTechniques.Technique t = techOpt.get();
                if (t.category() == CultivationTechniques.Category.INNER_MIND) {
                    isActive = rawId.equals(activeMindId);
                } else if (t.category() == CultivationTechniques.Category.WEAPON_ART && t.weaponArtType() != null) {
                    isActive = rawId.equals(CultivationData.activeWeaponArt(player, t.weaponArtType()));
                }
            }

            boolean confirmingForget = rawId.equals(this.pendingForgetId) && nowMs <= this.pendingForgetUntilMs;
            int forgetW = confirmingForget ? 34 : 20;
            int forgetX = colX + colW - forgetW;
            int forgetY = ry + 12;
            int forgetH = 10;
            boolean forgetHovered = mouseX >= forgetX && mouseX <= forgetX + forgetW
                    && mouseY >= forgetY && mouseY <= forgetY + forgetH;

            boolean hovered = !forgetHovered
                    && mouseX >= colX - 1 && mouseX <= colX + colW + 1
                    && mouseY >= ry - 1 && mouseY <= ry + 24;

            if (isActive) {
                context.fill(colX - 1, ry - 1, colX + colW + 1, ry + 24, 0x38D49B2A);
            } else if (hovered) {
                context.fill(colX - 1, ry - 1, colX + colW + 1, ry + 24, 0x248B7355);
            }
            this.techHitBoxes.add(new TechRowHit(colX - 1, ry - 1, colW - forgetW - 2, 25, rawId));
            this.forgetHitBoxes.add(new ForgetBtnHit(forgetX, forgetY, forgetW, forgetH, rawId));

            if (techOpt.isPresent()) {
                CultivationTechniques.Technique tech = techOpt.get();
                TechniqueMastery mastery = CultivationData.techniqueMastery(player, rawId);
                int prof = CultivationData.techniqueProficiency(player, rawId);

                Text masteryText = Text.translatable(mastery.translationKey());
                int mw = this.textRenderer.getWidth(masteryText);
                context.drawText(this.textRenderer, masteryText, colX + colW - mw, ry, 0xFF000000 | mastery.color(), false);

                String catBadge = switch (tech.category()) {
                    case INNER_MIND -> "[心法]";
                    case WEAPON_ART -> tech.weaponArtType() != null
                            ? "[兵·" + tech.weaponArtType().shortLabel() + "]" : "[兵诀]";
                    case SPELL_ART -> tech.element() != null
                            ? "[术·" + tech.element().glyph() + "]" : "[术法]";
                };
                String prefix = isActive ? "★" : "";
                Text name = Text.literal(prefix + catBadge).append(Text.translatable(tech.translationKey()));
                drawFitText(context, name, colX, ry, Math.max(24, colW - mw - 4), isActive ? 0xFF9A6608 : INK_TEXT);

                drawProgressBar(context, colX, ry + 14, Math.max(20, colW - forgetW - 6), 4,
                        Math.min(1.0, prof / 700.0), 0xFF000000 | tech.particleColor());

                // 散功忘却小印章按钮（首次点击变朱砂确认，3 秒内二次点击发送 ForgetTechniquePayload）
                int fBg = confirmingForget ? 0xFFB82820 : (forgetHovered ? 0xAA8B4838 : 0x55705540);
                int fTxt = confirmingForget ? 0xFFFFF4DC : (forgetHovered ? 0xFFFFE6CC : INK_MUTED);
                context.fill(forgetX, forgetY, forgetX + forgetW, forgetY + forgetH, fBg);
                Text fLabel = Text.translatable(confirmingForget
                        ? "screen.aura_recovery.cultivation_scroll.forget_confirm"
                        : "screen.aura_recovery.cultivation_scroll.forget_btn");
                int flw = this.textRenderer.getWidth(fLabel);
                context.drawText(this.textRenderer, fLabel, forgetX + (forgetW - flw) / 2, forgetY + 1, fTxt, false);
            } else {
                context.drawText(this.textRenderer, Text.translatable("cultivation.technique.entry", rawId), colX, ry, INK_TEXT, false);
            }
        }
    }

    private void renderSpiritRootBar(DrawContext context, int x, int y, int width, int roots, SpiritRootGrade grade) {
        double timeSec = Util.getMeasuringTimeMs() / 1000.0;
        Text tierText = Text.translatable(grade.translationKey());
        int tierW = this.textRenderer.getWidth(tierText);

        List<SpiritElement> owned = SpiritElement.fromMask(roots);
        int count = owned.size();
        int boxH = 12;
        int gap = 1;
        int availW = Math.max(24, width - tierW - 3);
        int boxW = 12;
        if (count > 0 && count * (boxW + gap) - gap > availW) {
            boxW = Math.max(9, (availW + gap) / count - gap);
        }

        for (int i = 0; i < count; i++) {
            SpiritElement el = owned.get(i);
            int bx = x + i * (boxW + gap);

            float pulse = 0.5F + 0.5F * MathHelper.sin((float) (timeSec * 3.2 - i * 0.75));
            int rgb = el.color();
            int borderAlpha = (int) MathHelper.lerp(pulse, 170.0F, 255.0F);
            int fillAlpha = (int) MathHelper.lerp(pulse, 55.0F, 110.0F);
            int borderColor = (borderAlpha << 24) | rgb;
            int fillColor = (fillAlpha << 24) | rgb;

            context.fill(bx, y, bx + boxW, y + boxH, borderColor);
            context.fill(bx + 1, y + 1, bx + boxW - 1, y + boxH - 1, 0xFFFAF0DC);
            context.fill(bx + 1, y + 1, bx + boxW - 1, y + boxH - 1, fillColor);

            int glintX = bx + 1 + (int) (Math.max(1, boxW - 3) * pulse);
            context.fill(glintX, y, Math.min(bx + boxW - 1, glintX + 2), y + 1, 0xFFFFFFFF);

            int glyphW = this.textRenderer.getWidth(el.glyph());
            int textColor = darkenRgb(rgb, 0.52F);
            context.drawText(this.textRenderer, el.glyph(), bx + (boxW - glyphW) / 2, y + 2, 0xFF000000 | textColor, false);
        }

        int tierColor = 0xFF000000 | grade.color();
        context.drawText(this.textRenderer, tierText, x + width - tierW, y + 2, tierColor, false);
    }

    /** 独立第 2 页：剑修大道篇（左栏剑心/剑势/养剑，右栏四大剑意流派点击切换）。 */
    private void renderSwordPage(DrawContext context, ClientPlayerEntity player, int left, int top, int mouseX, int mouseY) {
        int lx = left + LEFT_COL_OFFSET;
        int lw = COL_WIDTH;
        int y = top;

        SwordHeartRealm realm = SwordData.realm(player);
        SwordHeartRealm next = realm.next();
        int xp = SwordData.swordHeartXp(player);

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.sword_page_left"),
                lx, y, INK_TITLE, false);
        y += 10;
        context.fill(lx, y, lx + lw, y + 1, DIVIDER);
        y += 6;

        context.drawText(this.textRenderer,
                Text.translatable(realm.translationKey()),
                lx, y, INK_TITLE, false);
        String xpStr = next != null ? (xp + "/" + next.requiredXp()) : (xp + " MAX");
        int xpw = this.textRenderer.getWidth(xpStr);
        context.drawText(this.textRenderer, xpStr, lx + lw - xpw, y, INK_MUTED, false);
        y += 11;

        double xpRatio = next == null ? 1.0 : (double) (xp - realm.requiredXp()) / Math.max(1, next.requiredXp() - realm.requiredXp());
        drawProgressBar(context, lx, y, lw, 6, xpRatio, BAR_REALM);
        y += 12;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.sword_bonus", Math.round(realm.damageBonus() * 100.0F)),
                lx, y, INK_TEXT, false);
        y += 14;

        // 剑势进度条
        int mom = SwordData.momentum(player);
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.sword_momentum", mom),
                lx, y, mom >= 100 ? INK_READY : INK_TEXT, false);
        y += 10;
        drawProgressBar(context, lx, y, lw, 6, mom / 100.0, mom >= 100 ? BAR_REALM_READY : BAR_QI);
        y += 12;

        // 养剑进度条
        int nur = SwordData.nurture(player);
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.sword_nurture", nur),
                lx, y, nur >= 40 ? INK_AURA_RICH : INK_TEXT, false);
        y += 10;
        drawProgressBar(context, lx, y, lw, 6, nur / 100.0, BAR_PHYSIQUE);
        y += 12;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.sword_hint"),
                lx, y, INK_MUTED, false);

        // 右栏：四大剑意流派列表（点击直接切换已解锁剑意）
        int rx = left + RIGHT_COL_OFFSET;
        int rw = COL_WIDTH;
        int ry = top;
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.sword_page_right"),
                rx, ry, INK_TITLE, false);
        ry += 10;
        context.fill(rx, ry, rx + rw, ry + 1, DIVIDER);
        ry += 6;

        SwordIntentStyle active = SwordData.intent(player);
        for (SwordIntentStyle style : SwordIntentStyle.values()) {
            boolean unlocked = SwordData.isIntentUnlocked(player, style);
            boolean selected = style == active;
            int rowH = 21;
            boolean hovered = mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rowH;
            if (unlocked) {
                this.intentHitBoxes.add(new IntentRowHit(rx, ry, rw, rowH, style.id()));
            }
            int bg = selected ? 0x3A2B8A6E : (hovered && unlocked ? 0x26705030 : 0x14604830);
            context.fill(rx, ry, rx + rw, ry + rowH - 2, bg);
            String prefix = selected ? "◆ " : (unlocked ? "◇ " : "× ");
            context.drawText(this.textRenderer,
                    Text.literal(prefix).append(Text.translatable(style.translationKey())),
                    rx + 3, ry + 5,
                    unlocked ? (selected ? INK_READY : INK_TITLE) : INK_MUTED, false);

            if (hovered) {
                List<Text> tip = new ArrayList<>();
                tip.add(Text.translatable(style.translationKey()).withColor(style.accentColor()));
                tip.add(Text.translatable(style.descKey()));
                tip.add(Text.translatable(unlocked
                        ? (selected ? "screen.aura_recovery.cultivation_scroll.intent_active" : "screen.aura_recovery.cultivation_scroll.intent_click")
                        : "screen.aura_recovery.cultivation_scroll.intent_locked"));
                context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
            }
            ry += rowH;
        }
    }

    /** 独立第 3 页：体修大道篇（左栏肉身境/血气/药浴余韵，右栏体修能力与开山拳档位）。 */
    private void renderBodyPage(DrawContext context, ClientPlayerEntity player, int left, int top, int mouseX, int mouseY) {
        int lx = left + LEFT_COL_OFFSET;
        int lw = COL_WIDTH;
        int y = top;

        BodyRealm realm = BodyData.realm(player);
        BodyRealm next = realm.next();
        int xp = BodyData.bodyXp(player);

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_page_left"),
                lx, y, INK_TITLE, false);
        y += 10;
        context.fill(lx, y, lx + lw, y + 1, DIVIDER);
        y += 6;

        context.drawText(this.textRenderer,
                Text.translatable(realm.translationKey()),
                lx, y, INK_TITLE, false);
        String xpStr = next != null ? (xp + "/" + next.requiredXp()) : (xp + " MAX");
        int xpw = this.textRenderer.getWidth(xpStr);
        context.drawText(this.textRenderer, xpStr, lx + lw - xpw, y, INK_MUTED, false);
        y += 11;

        double xpRatio = next == null ? 1.0 : (double) (xp - realm.requiredXp()) / Math.max(1, next.requiredXp() - realm.requiredXp());
        drawProgressBar(context, lx, y, lw, 6, xpRatio, BAR_PHYSIQUE);
        y += 14;

        // 血气战意条
        int blood = BodyData.bloodQi(player);
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_blood_qi", blood),
                lx, y, blood >= 100 ? INK_BLOOD : INK_TEXT, false);
        y += 10;
        drawProgressBar(context, lx, y, lw, 6, blood / 100.0, blood >= 100 ? BAR_REALM_READY : 0xFFC04838);
        y += 14;

        // 药浴余韵倒计时
        int afterSec = BodyData.bathAfterglowTicks(player) / 20;
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_afterglow", afterSec),
                lx, y, afterSec > 0 ? INK_READY : INK_MUTED, false);
        y += 12;
        drawProgressBar(context, lx, y, lw, 5, Math.min(1.0, afterSec / 300.0), BAR_REALM);

        // 右栏：肉身秘术与实战能力
        int rx = left + RIGHT_COL_OFFSET;
        int rw = COL_WIDTH;
        int ry = top;
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_page_right"),
                rx, ry, INK_TITLE, false);
        ry += 10;
        context.fill(rx, ry, rx + rw, ry + 1, DIVIDER);
        ry += 6;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_fist", fmt(realm.bareHandBonus())),
                rx, ry, INK_TEXT, false);
        ry += 12;

        String shatterLabel = switch (realm.shatterTier()) {
            case 1 -> "1×2×2";
            case 2 -> "3×3×2";
            case 3 -> "3×3×4";
            case 4 -> "5×5×5";
            default -> "—";
        };
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_shatter", shatterLabel),
                rx, ry, realm.shatterTier() > 0 ? INK_TITLE : INK_MUTED, false);
        ry += 14;

        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_hint_1"),
                rx, ry, INK_MUTED, false);
        ry += 11;
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_hint_2"),
                rx, ry, INK_MUTED, false);
        ry += 11;
        context.drawText(this.textRenderer,
                Text.translatable("screen.aura_recovery.cultivation_scroll.body_hint_3"),
                rx, ry, INK_MUTED, false);
    }

    private static int darkenRgb(int rgb, float factor) {
        int r = (int) (((rgb >> 16) & 0xFF) * factor);
        int g = (int) (((rgb >> 8) & 0xFF) * factor);
        int b = (int) ((rgb & 0xFF) * factor);
        return (r << 16) | (g << 8) | b;
    }

    private void drawFitText(DrawContext context, Text text, int x, int y, int maxWidth, int color) {
        if (this.textRenderer.getWidth(text) <= maxWidth) {
            context.drawText(this.textRenderer, text, x, y, color, false);
            return;
        }
        String raw = text.getString();
        String trimmed = this.textRenderer.trimToWidth(raw, Math.max(8, maxWidth - 6)) + "…";
        context.drawText(this.textRenderer, trimmed, x, y, color, false);
    }

    private void drawProgressBar(DrawContext context, int x, int y, int width, int height, double ratio, int fillColor) {
        int darker = 0xFF000000 | darkenRgb(fillColor & 0x00FFFFFF, 0.72F);
        com.qingning.aura_recovery.client.ui.XianxiaUiTheme.drawInkProgressBar(
                context, x + 1, y + 1, Math.max(1, width - 2), Math.max(1, height - 2),
                (float) ratio, 0xFF000000 | (fillColor & 0x00FFFFFF), darker);
    }

    private static String fmt(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
