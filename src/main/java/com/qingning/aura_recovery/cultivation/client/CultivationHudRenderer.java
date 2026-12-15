package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.CultivationStats;
import com.qingning.aura_recovery.cultivation.CultivationTechniques;
import com.qingning.aura_recovery.cultivation.WorldAuraEpoch;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * 左上角常驻「古玉丹田灵珠 + 宣纸飞白水墨飘带」HUD：
 * <ul>
 *   <li>彻底告别矩形信息卡：左侧是一枚圆形古玉金环丹田灵珠（内部灵液波面随灵气/体魄实时涨落晃动），右侧自然飘出一道毛笔飞白宣纸云带；</li>
 *   <li>按 {@code O} 键在「完整玉珠飘带 → 极简玉珠 → 隐藏」三档间切换，且自带飘带丝滑展开/收卷动效！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class CultivationHudRenderer {

    private static final Identifier HUD_ID = Identifier.of(Aura_Recovery.MOD_ID, "cultivation_jade_hud");
    private static final int ORB_SIZE = 40;
    private static final int RIBBON_W = 160;
    private static final int RIBBON_H = 44;

    /** 0 = 完整丹田玉珠+宣纸飘带, 1 = 极简玉珠, 2 = 隐藏 */
    private static int hudMode = 0;
    private static float ribbonOpenAnim = 1.0F;
    private static long lastFrameMs = 0L;
    private static KeyBinding toggleKey;

    private CultivationHudRenderer() {
    }

    public static boolean isHudHidden() {
        return hudMode == 2;
    }

    public static void register() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.toggle_hud",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                CultivationKeybinds.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }
            while (toggleKey.wasPressed()) {
                hudMode = (hudMode + 1) % 3;
                String modeKey = switch (hudMode) {
                    case 0 -> "hud.aura_recovery.mode.full";
                    case 1 -> "hud.aura_recovery.mode.compact";
                    default -> "hud.aura_recovery.mode.hidden";
                };
                client.player.sendMessage(Text.translatable(modeKey).withColor(0xFF7BE8D4), true);
            }
        });

        HudElementRegistry.addLast(HUD_ID, CultivationHudRenderer::render);
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (hudMode == 2 || client.world == null || client.player == null
                || client.options.hudHidden || client.debugHudEntryList.isF3Enabled()
                || client.currentScreen instanceof com.qingning.aura_recovery.world.origin.client.JiuzhouOriginScreen) {
            return;
        }

        long now = Util.getMeasuringTimeMs();
        float dt = lastFrameMs == 0L ? 0.016F : Math.min(0.1F, (now - lastFrameMs) / 1000.0F);
        lastFrameMs = now;

        ClientPlayerEntity player = client.player;
        TextRenderer tr = client.textRenderer;
        CultivationStage stage = CultivationData.stage(player);
        double realm = CultivationStats.realmOf(player);
        WorldAuraManager.AuraReading aura = ClientAuraState.current();
        WorldAuraEpoch epoch = ClientAuraState.epoch();

        // 目标飘带展开度（完整模式=1.0，极简模式=0.0，丝滑过渡）
        float targetOpen = (hudMode == 0) ? 1.0F : 0.0F;
        ribbonOpenAnim += (targetOpen - ribbonOpenAnim) * Math.min(1.0F, dt * 10.0F);
        if (Math.abs(targetOpen - ribbonOpenAnim) < 0.01F) {
            ribbonOpenAnim = targetOpen;
        }

        // 计算境界名（所有修真大境统一显示 前期/中期/后期/圆满）与小境/大境瓶颈进度
        com.qingning.aura_recovery.cultivation.SubRealm sub = CultivationData.subRealm(player);
        MutableText stageLabel = Text.translatable(stage.translationKey());
        if (stage != CultivationStage.MORTAL) {
            stageLabel = Text.translatable("hud.aura_recovery.stage_sub",
                    stageLabel, Text.translatable(sub.translationKey()));
        }

        double minVal = stage == CultivationStage.MORTAL
                ? 0.0 : CultivationProgression.subRealmFloor(stage, sub);
        double targetVal = stage == CultivationStage.MORTAL
                ? 1.0 : CultivationProgression.subRealmCap(stage, sub);
        float realmRatio = targetVal > minVal
                ? (float) Math.max(0.0, Math.min(1.0, (realm - minVal) / (targetVal - minVal)))
                : 1.0F;
        boolean canBreak = stage != CultivationStage.MORTAL
                && (!(stage.isLast() && sub.isPeak()))
                && realm >= targetVal - 0.5;

        // 计算丹田灵珠内液面比例（炼气及以上显示灵气占比，凡人显示微弱凡尘气息）
        float orbRatio;
        int liquidTopColor;
        int liquidBotColor;
        String orbCenterNum;
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            double maxQi = CultivationProgression.maxQi(stage, sub, CultivationData.spiritRoots(player));
            double curQi = CultivationData.qi(player);
            orbRatio = maxQi > 0.0 ? (float) Math.min(1.0, curQi / maxQi) : 0.0F;
            liquidTopColor = canBreak ? 0xDDFFE680 : 0xDD7BF2DE;
            liquidBotColor = canBreak ? 0xEEC48722 : 0xEE1E8276;
            orbCenterNum = String.valueOf((int) Math.floor(curQi));
        } else {
            orbRatio = 0.18F;
            liquidTopColor = 0x9995A8A4;
            liquidBotColor = 0xAA566664;
            orbCenterNum = "凡";
        }

        int x = 8;
        int y = 8;

        // ---------------- 1. 先画右侧飘出的宣纸飞白水墨云带（从玉珠后面展开） ----------------
        if (ribbonOpenAnim > 0.03F) {
            int ribbonX = x + 31;
            int ribbonY = y + 1;
            int drawW = Math.max(8, Math.round(RIBBON_W * ribbonOpenAnim));
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, XianxiaUiTheme.TEX_HUD_RIBBON,
                    ribbonX, ribbonY, 0.0F, 0.0F,
                    drawW, RIBBON_H, RIBBON_W, RIBBON_H);

            if (ribbonOpenAnim > 0.78F) {
                float textAlpha = Math.min(1.0F, (ribbonOpenAnim - 0.78F) / 0.22F);
                int tx = ribbonX + 12;

                // 第一行：浓墨境界名 + 右侧朱砂/青黛纪元灵气印
                int titleColor = XianxiaUiTheme.withAlpha(canBreak ? 0xFF8F241E : XianxiaUiTheme.INK_TITLE, textAlpha);
                ctx.drawText(tr, stageLabel, tx, ribbonY + 7, titleColor, false);

                String auraText = Text.translatable("hud.aura_recovery.epoch_short." + epoch.id()).getString()
                        + String.format(Locale.ROOT, " ×%.2f", aura.totalDensity());
                int aw = tr.getWidth(auraText);
                int epochInkColor = epoch == WorldAuraEpoch.DEPLETED ? 0xFF6B5A49
                        : (epoch == WorldAuraEpoch.GOLDEN_AGE ? 0xFFB06D14 : 0xFF1F6E62);
                ctx.drawText(tr, auraText, ribbonX + RIBBON_W - 22 - aw, ribbonY + 7,
                        XianxiaUiTheme.withAlpha(epochInkColor, textAlpha), false);

                // 第二行：极细墨韵修为进度线（可破境时金红呼吸提示）
                int barX = tx;
                int barY = ribbonY + 19;
                int barW = 114;
                if (stage != CultivationStage.MORTAL) {
                    XianxiaUiTheme.drawInkProgressBar(ctx, barX, barY, barW, 4, realmRatio,
                            canBreak ? 0xFFE6A82E : 0xFF3FA38E,
                            canBreak ? 0xFFB83924 : 0xFF21695C);
                } else {
                    ctx.fill(barX, barY + 1, barX + barW - 12, barY + 2, XianxiaUiTheme.withAlpha(0x888B6D4B, textAlpha));
                }

                // 第三行：可破境朱砂印 / 主修功法 / 药力淤积小字
                int pillSat = CultivationData.pillSaturation(player);
                String activeTechId = CultivationData.activeTechnique(player);
                var techOpt = activeTechId.isEmpty() ? java.util.Optional.<CultivationTechniques.Technique>empty()
                        : CultivationTechniques.findByString(activeTechId);

                int footY = ribbonY + 26;
                if (canBreak) {
                    float pulse = 0.65F + 0.35F * (float) Math.sin(now / 280.0);
                    ctx.drawText(tr, Text.translatable("hud.aura_recovery.ready_breakthrough"), tx, footY,
                            XianxiaUiTheme.withAlpha(XianxiaUiTheme.INK_CINNABAR, textAlpha * pulse), false);
                } else if (techOpt.isPresent()) {
                    Text techTxt = Text.translatable("hud.aura_recovery.active_tech",
                            Text.translatable(techOpt.get().translationKey()));
                    ctx.drawText(tr, techTxt, tx, footY, XianxiaUiTheme.withAlpha(XianxiaUiTheme.INK_JADE, textAlpha), false);
                } else if (stage != CultivationStage.MORTAL) {
                    String ratioTxt = String.format(Locale.ROOT, "%d / %d", (int) Math.floor(realm), (int) Math.ceil(targetVal));
                    ctx.drawText(tr, ratioTxt, tx, footY, XianxiaUiTheme.withAlpha(XianxiaUiTheme.INK_MUTED, textAlpha), false);
                }

                if (pillSat >= 25) {
                    Text satTxt = Text.translatable("hud.aura_recovery.pill_sat", pillSat);
                    int sw = tr.getWidth(satTxt);
                    ctx.drawText(tr, satTxt, ribbonX + RIBBON_W - 24 - sw, footY,
                            XianxiaUiTheme.withAlpha(XianxiaUiTheme.INK_CINNABAR, textAlpha), false);
                }
            }
        }

        // ---------------- 2. 再画左侧圆形古玉金环丹田灵珠 + 动态灵液波面 ----------------
        int orbCx = x + ORB_SIZE / 2;
        int orbCy = y + ORB_SIZE / 2;
        int innerR = 13;

        // 珠心实时灵液（按圆形切片 + 正弦波面微荡）
        double wavePhase = now / 360.0;
        int fillTopY = orbCy + innerR - Math.round(innerR * 2 * orbRatio);
        for (int dy = -innerR; dy <= innerR; dy++) {
            int py = orbCy + dy;
            int halfW = (int) Math.floor(Math.sqrt(Math.max(0.0, innerR * innerR - dy * dy)));
            if (halfW <= 0) {
                continue;
            }
            // 轻微正弦水波起伏
            int waveShift = (int) Math.round(Math.sin(wavePhase + dy * 0.25) * 1.1);
            if (py >= fillTopY + waveShift) {
                float depth = (float) (py - fillTopY) / Math.max(1.0F, innerR * 2);
                int col = py <= fillTopY + waveShift + 1 ? liquidTopColor : liquidBotColor;
                if (depth > 0.65F) {
                    col = liquidBotColor;
                }
                ctx.fill(orbCx - halfW, py, orbCx + halfW + 1, py + 1, col);
            }
        }

        // 覆盖古玉金环外框贴图
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, XianxiaUiTheme.TEX_DANTIAN_ORB,
                x, y, 0.0F, 0.0F, ORB_SIZE, ORB_SIZE, ORB_SIZE, ORB_SIZE);

        // 珠心精致小数字（当前灵气 / 体魄）
        int nw = tr.getWidth(orbCenterNum);
        ctx.drawTextWithShadow(tr, orbCenterNum, orbCx - nw / 2, orbCy - 4,
                canBreak ? 0xFFFFF0A8 : 0xFFF2FBF8);
    }
}
