package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.body.BodyData;
import com.qingning.aura_recovery.body.BodyRealm;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationTechniques;
import com.qingning.aura_recovery.cultivation.ElementCatalystHelper;
import com.qingning.aura_recovery.network.CastSkillPayload;
import com.qingning.aura_recovery.network.SkillCooldownSyncPayload;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.sword.SwordHeartRealm;
import com.qingning.aura_recovery.sword.SwordIntentStyle;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.resource.ResourceManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 左下角「快捷招式栏（Alt + 1~8 秒放 / G 键瞬发焦点）+ 独立 [C] 圆形奥义充能印」HUD。
 * <p>严格遵循贴图未就位优雅回退规范：通过 {@link ResourceManager#getResource} 检测美术贴图是否已合并，
 * 未就位时自动以程序化古铜青玉边框 + 元素古篆印章优雅绘制，绝不出现紫黑缺贴图块！</p>
 */
@Environment(EnvType.CLIENT)
public final class SkillBarHudRenderer {

    private static final Identifier HUD_ID = Identifier.of(Aura_Recovery.MOD_ID, "skill_bar_hud");
    private static final Identifier TEX_SLOT_FRAME =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/skill_slot_frame.png");
    private static final Identifier TEX_SLOT_ACTIVE =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/skill_slot_active.png");
    private static final Identifier TEX_ULTIMATE_ORB =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/xianxia/ultimate_seal_orb.png");

    private static final int SLOT_SIZE = 24;
    private static final int SLOT_STEP = 28;
    private static final int ORB_SIZE = 28;

    private record CooldownEntry(long expireMs, long totalMs) {
    }

    private static final Map<Identifier, CooldownEntry> CLIENT_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<Identifier, Boolean> RESOURCE_EXISTS_CACHE = new ConcurrentHashMap<>();
    private static @Nullable ResourceManager lastResourceManager = null;

    private static @Nullable Identifier focusedSkillId = null;

    private SkillBarHudRenderer() {
    }

    public static void register() {
        HudElementRegistry.addLast(HUD_ID, SkillBarHudRenderer::render);
    }

    public static void clearClientState() {
        CLIENT_COOLDOWNS.clear();
        focusedSkillId = null;
    }

    public static void onCooldownSync(SkillCooldownSyncPayload payload) {
        if (payload.remainingTicks() <= 0 || payload.totalTicks() <= 0) {
            CLIENT_COOLDOWNS.remove(payload.skillId());
            return;
        }
        long now = Util.getMeasuringTimeMs();
        long remMs = payload.remainingTicks() * 50L;
        long totMs = Math.max(remMs, payload.totalTicks() * 50L);
        CLIENT_COOLDOWNS.put(payload.skillId(), new CooldownEntry(now + remMs, totMs));
    }

    /** Alt + 1..8：切换焦点槽位并当场秒放该招式。 */
    public static void triggerAltSlot(MinecraftClient client, int slotIndex) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isSpectator()) {
            return;
        }
        List<CultivationTechniques.SkillDefinition> visible = CultivationTechniques.buildVisibleSkillBar(player);
        if (slotIndex < 0 || slotIndex >= visible.size()) {
            return;
        }
        CultivationTechniques.SkillDefinition skill = visible.get(slotIndex);
        focusedSkillId = skill.id();
        if (ClientPlayNetworking.canSend(CastSkillPayload.ID)) {
            ClientPlayNetworking.send(new CastSkillPayload(skill.id()));
        }
    }

    /** 单按 G 键：瞬发当前焦点槽位招式（若焦点因切武器消失，自动回落至第 1 个可见槽位）。 */
    public static void castFocusedSkill(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isSpectator()) {
            return;
        }
        List<CultivationTechniques.SkillDefinition> visible = CultivationTechniques.buildVisibleSkillBar(player);
        if (visible.isEmpty()) {
            player.sendMessage(Text.translatable("cultivation.skill.none"), true);
            return;
        }
        CultivationTechniques.SkillDefinition chosen = resolveFocusedSkill(visible);
        focusedSkillId = chosen.id();
        if (ClientPlayNetworking.canSend(CastSkillPayload.ID)) {
            ClientPlayNetworking.send(new CastSkillPayload(chosen.id()));
        }
    }

    private static CultivationTechniques.SkillDefinition resolveFocusedSkill(List<CultivationTechniques.SkillDefinition> visible) {
        if (focusedSkillId != null) {
            for (CultivationTechniques.SkillDefinition s : visible) {
                if (s.id().equals(focusedSkillId)) {
                    return s;
                }
            }
        }
        return visible.get(0);
    }

    private static boolean hasTexture(MinecraftClient client, Identifier id) {
        ResourceManager rm = client.getResourceManager();
        if (rm != lastResourceManager) {
            lastResourceManager = rm;
            RESOURCE_EXISTS_CACHE.clear();
        }
        return RESOURCE_EXISTS_CACHE.computeIfAbsent(id, k -> rm.getResource(k).isPresent());
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (CultivationHudRenderer.isHudHidden() || client.world == null || client.player == null
                || client.options.hudHidden || client.debugHudEntryList.isF3Enabled()
                || client.currentScreen instanceof com.qingning.aura_recovery.world.origin.client.JiuzhouOriginScreen
                || client.currentScreen instanceof com.qingning.aura_recovery.screen.MeditationScreen) {
            return;
        }

        ClientPlayerEntity player = client.player;
        List<CultivationTechniques.SkillDefinition> visible = CultivationTechniques.buildVisibleSkillBar(player);

        // 判断是否需要显示左侧圆形奥义充能印（持剑或空手体修）
        CultivationTechniques.WeaponArtType heldType =
                CultivationTechniques.WeaponArtType.fromMainHand(player.getMainHandStack());
        boolean showSwordOrb = heldType == CultivationTechniques.WeaponArtType.SWORD
                && (SwordData.realm(player).ordinal() > SwordHeartRealm.NONE.ordinal()
                || SwordData.momentum(player) > 0);
        boolean showBodyOrb = !showSwordOrb && heldType == CultivationTechniques.WeaponArtType.BARE_FIST
                && (BodyData.realm(player).ordinal() > BodyRealm.MORTAL.ordinal()
                || BodyData.bloodQi(player) > 0);
        boolean showUltimateOrb = showSwordOrb || showBodyOrb;

        if (visible.isEmpty() && !showUltimateOrb) {
            return;
        }

        int screenH = ctx.getScaledWindowHeight();
        int baseX = 10;
        int baseY = screenH - 36;
        // 聊天栏打开时上移避让
        if (client.currentScreen instanceof ChatScreen) {
            baseY -= 24;
        }

        TextRenderer tr = client.textRenderer;
        long nowMs = Util.getMeasuringTimeMs();

        int slotsStartX = baseX;
        if (showUltimateOrb) {
            renderUltimateOrb(ctx, client, tr, player, baseX, baseY - 3, showSwordOrb, nowMs);
            slotsStartX = baseX + ORB_SIZE + 8;
        }

        if (visible.isEmpty()) {
            return;
        }

        CultivationTechniques.SkillDefinition focused = resolveFocusedSkill(visible);
        focusedSkillId = focused.id();

        // 栏首微缩 Alt 玉牌提示
        int altTagX = slotsStartX;
        int altTagY = baseY - 10;
        ctx.fill(altTagX, altTagY, altTagX + 20, altTagY + 9, 0xCC1E2624);
        ctx.fill(altTagX, altTagY, altTagX + 20, altTagY + 1, 0xCCA88D56);
        ctx.drawText(tr, "Alt", altTagX + 3, altTagY + 1, 0xFFEAD49A, false);

        // 当前焦点招式名浮标（极简仙侠提示）
        Text focusName = Text.translatable(focused.translationKey());
        ctx.drawText(tr, focusName, altTagX + 24, altTagY + 1, 0xEEEDE3C8, true);

        boolean hasFrameTex = hasTexture(client, TEX_SLOT_FRAME);
        boolean hasActiveTex = hasTexture(client, TEX_SLOT_ACTIVE);
        double curQi = CultivationData.qi(player);

        for (int i = 0; i < visible.size(); i++) {
            CultivationTechniques.SkillDefinition skill = visible.get(i);
            int sx = slotsStartX + i * SLOT_STEP;
            int sy = baseY;
            boolean isFocused = skill.id().equals(focused.id());

            // 1. 槽位底框（贴图优先 + 程序化古铜青玉边框回退）
            if (hasFrameTex) {
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_SLOT_FRAME,
                        sx, sy, 0.0F, 0.0F, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
            } else {
                drawProceduralSlotFrame(ctx, sx, sy, SLOT_SIZE, isFocused, skill.color());
            }

            // 2. 技能图标（textures/gui/skills/<skill_id>.png 优先 + 元素古篆印章回退）
            Identifier iconTex = Identifier.of(Aura_Recovery.MOD_ID,
                    "textures/gui/skills/" + skill.id().getPath() + ".png");
            if (hasTexture(client, iconTex)) {
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, iconTex,
                        sx + 4, sy + 4, 0.0F, 0.0F, 16, 16, 16, 16);
            } else {
                drawProceduralSealGlyph(ctx, tr, sx + 4, sy + 4, skill);
            }

            // 3. 焦点高亮框
            if (isFocused) {
                if (hasActiveTex) {
                    ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_SLOT_ACTIVE,
                            sx - 1, sy - 1, 0.0F, 0.0F, SLOT_SIZE + 2, SLOT_SIZE + 2, SLOT_SIZE + 2, SLOT_SIZE + 2);
                } else {
                    drawBorder(ctx, sx - 1, sy - 1, SLOT_SIZE + 2, SLOT_SIZE + 2, 0xFFFFDC7A);
                }
            }

            // 4. 触媒/灵气校验遮罩
            boolean hasCatalyst = ElementCatalystHelper.canCastElement(player, skill.requiredElement());
            boolean hasEnoughQi = hasEnoughResource(player, skill, curQi);
            if (!hasCatalyst || !hasEnoughQi) {
                ctx.fill(sx + 2, sy + 2, sx + SLOT_SIZE - 2, sy + SLOT_SIZE - 2, 0x88101416);
            }

            // 5. 独立冷却遮罩 + 0.1s 倒计时
            CooldownEntry cd = CLIENT_COOLDOWNS.get(skill.id());
            if (cd != null) {
                long remMs = cd.expireMs() - nowMs;
                if (remMs <= 0L) {
                    CLIENT_COOLDOWNS.remove(skill.id());
                } else {
                    float ratio = MathHelper.clamp((float) remMs / (float) Math.max(1L, cd.totalMs()), 0.0F, 1.0F);
                    int maskH = Math.max(1, Math.round((SLOT_SIZE - 4) * ratio));
                    ctx.fill(sx + 2, sy + SLOT_SIZE - 2 - maskH, sx + SLOT_SIZE - 2, sy + SLOT_SIZE - 2, 0xB80A0C10);
                    String cdStr = String.format(Locale.ROOT, "%.1f", remMs / 1000.0);
                    int cw = tr.getWidth(cdStr);
                    ctx.drawText(tr, cdStr, sx + (SLOT_SIZE - cw) / 2, sy + 7, 0xFFFFF4CC, true);
                }
            }

            // 6. 左上角武器/锁角标
            if (!hasCatalyst) {
                ctx.fill(sx + SLOT_SIZE - 8, sy + 1, sx + SLOT_SIZE - 1, sy + 8, 0xCC241C1C);
                ctx.drawText(tr, "锁", sx + SLOT_SIZE - 8, sy + 1, 0xFFBBBBBB, false);
            } else if (skill.isWeaponSkill() && skill.weaponArtType() != null) {
                ctx.fill(sx + SLOT_SIZE - 9, sy + 1, sx + SLOT_SIZE - 1, sy + 9, 0xB02B2012);
                ctx.drawText(tr, skill.weaponArtType().shortLabel(), sx + SLOT_SIZE - 9, sy + 1, 0xFFFFD878, false);
            }

            // 7. 底部快捷键序号 (1~8)
            String numStr = String.valueOf(i + 1);
            ctx.drawText(tr, numStr, sx + 2, sy + SLOT_SIZE - 8, isFocused ? 0xFFFFE682 : 0xFFD4C29A, true);
        }
    }

    private static boolean hasEnoughResource(ClientPlayerEntity player, CultivationTechniques.SkillDefinition skill, double curQi) {
        if (player.isCreative()) {
            return true;
        }
        double cost = effectiveClientQiCost(player, skill);
        if (curQi >= cost) {
            return true;
        }
        // 金刚伏魔拳允许凡人体修消耗血气或饱食度释放
        if (skill.id().equals(CultivationTechniques.SKILL_VAJRA_DEMON_FIST.id())) {
            return BodyData.bloodQi(player) >= 35 || player.getHungerManager().getFoodLevel() >= 6;
        }
        return false;
    }

    private static double effectiveClientQiCost(ClientPlayerEntity player, CultivationTechniques.SkillDefinition skill) {
        double cost = skill.qiCost();
        if (skill.isSpellSkill()) {
            double xuanming = CultivationData.mindTechniqueResonance(player, CultivationTechniques.XUANMING_WAVE);
            if (xuanming > 0.0) {
                cost *= (1.0 - 0.15 * xuanming);
            }
        }
        return cost;
    }

    private static void renderUltimateOrb(DrawContext ctx, MinecraftClient client, TextRenderer tr,
                                          ClientPlayerEntity player, int x, int y, boolean isSword, long nowMs) {
        int val = isSword ? SwordData.momentum(player) : BodyData.bloodQi(player);
        float ratio = MathHelper.clamp(val / 100.0F, 0.0F, 1.0F);
        boolean full = val >= 100;

        int baseRgb;
        if (isSword) {
            SwordIntentStyle style = SwordData.intent(player);
            baseRgb = style.accentColor() & 0xFFFFFF;
        } else {
            baseRgb = 0xE85A2A;
        }

        int cx = x + ORB_SIZE / 2;
        int cy = y + ORB_SIZE / 2;
        int innerR = 11;

        // 满值金芒呼吸光晕
        if (full) {
            float pulse = 0.5F + 0.5F * MathHelper.sin(nowMs / 180.0F);
            int glowAlpha = (int) (90 + pulse * 110);
            int glowCol = (glowAlpha << 24) | 0xFFD966;
            drawCircleFill(ctx, cx, cy, innerR + 3, glowCol);
        }

        // 圆形墨底
        drawCircleFill(ctx, cx, cy, innerR, 0xDD12181B);

        // 动态正弦波灵液切片填充
        if (ratio > 0.01F) {
            float wavePhase = nowMs / 240.0F;
            int topCol = 0xDD000000 | brighten(baseRgb, 1.25F);
            int botCol = 0xEE000000 | darken(baseRgb, 0.72F);
            int fillTopBase = (int) (cy + innerR - ratio * (innerR * 2));
            for (int dy = -innerR; dy <= innerR; dy++) {
                int py = cy + dy;
                int halfW = (int) Math.sqrt(Math.max(0, innerR * innerR - dy * dy));
                if (halfW <= 0) {
                    continue;
                }
                int waveOff = Math.round(MathHelper.sin(wavePhase + dy * 0.25F) * 1.2F);
                if (py >= fillTopBase + waveOff) {
                    float t = MathHelper.clamp((py - (cy - innerR)) / (float) (innerR * 2), 0.0F, 1.0F);
                    ctx.fill(cx - halfW, py, cx + halfW, py + 1, t < 0.45F ? topCol : botCol);
                }
            }
        }

        // 外圈玉环贴图或程序化古铜青玉圆环
        if (hasTexture(client, TEX_ULTIMATE_ORB)) {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_ULTIMATE_ORB,
                    x, y, 0.0F, 0.0F, ORB_SIZE, ORB_SIZE, ORB_SIZE, ORB_SIZE);
        } else {
            int ringCol = full ? 0xFFFFDC70 : 0xFFC8A96B;
            drawCircleRing(ctx, cx, cy, innerR + 1, ringCol);
            drawCircleRing(ctx, cx, cy, innerR, 0xAA2F5E56);
        }

        // 中心文字：满值显示 [C]，平时显示数值与 剑/血 字
        if (full) {
            String keyLabel = "[C]";
            int kw = tr.getWidth(keyLabel);
            ctx.drawText(tr, keyLabel, cx - kw / 2, cy - 4, 0xFFFFF2A8, true);
        } else {
            String glyph = isSword ? "剑" : "血";
            int gw = tr.getWidth(glyph);
            ctx.drawText(tr, glyph, cx - gw / 2, cy - 6, 0xFFEAE2CC, true);
            String num = String.valueOf(val);
            int nw = tr.getWidth(num);
            ctx.drawText(tr, num, cx - nw / 2, cy + 2, 0xFFBFD4CC, false);
        }
    }

    private static void drawProceduralSlotFrame(DrawContext ctx, int x, int y, int size, boolean focused, int accentRgb) {
        ctx.fillGradient(x, y, x + size, y + size, 0xE2182120, 0xE2101616);
        int borderCol = focused ? 0xFFE8C46A : 0xCC9E8354;
        drawBorder(ctx, x, y, size, size, borderCol);
        drawBorder(ctx, x + 1, y + 1, size - 2, size - 2, 0x663B6E65);
        // 四角青玉铆点
        int dot = 0xAA000000 | (accentRgb & 0xFFFFFF);
        ctx.fill(x + 1, y + 1, x + 3, y + 3, dot);
        ctx.fill(x + size - 3, y + 1, x + size - 1, y + 3, dot);
        ctx.fill(x + 1, y + size - 3, x + 3, y + size - 1, dot);
        ctx.fill(x + size - 3, y + size - 3, x + size - 1, y + size - 1, dot);
    }

    private static void drawProceduralSealGlyph(DrawContext ctx, TextRenderer tr, int x, int y,
                                                CultivationTechniques.SkillDefinition skill) {
        int rgb = skill.color() & 0xFFFFFF;
        // 内部微光印章底
        ctx.fillGradient(x + 1, y + 1, x + 15, y + 15,
                0x55000000 | rgb, 0x22000000 | darken(rgb, 0.5F));
        drawBorder(ctx, x + 1, y + 1, 14, 14, 0x88000000 | rgb);
        String g = skill.glyph();
        int gw = tr.getWidth(g);
        ctx.drawText(tr, g, x + (16 - gw) / 2, y + 4, 0xFF000000 | brighten(rgb, 1.15F), true);
    }

    private static void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y + 1, x + 1, y + h - 1, color);
        ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static void drawCircleFill(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int hw = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            if (hw > 0) {
                ctx.fill(cx - hw, cy + dy, cx + hw, cy + dy + 1, color);
            }
        }
    }

    private static void drawCircleRing(DrawContext ctx, int cx, int cy, int r, int color) {
        int r2 = r * r;
        int inner2 = (r - 1) * (r - 1);
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int d2 = dx * dx + dy * dy;
                if (d2 <= r2 && d2 >= inner2) {
                    ctx.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
                }
            }
        }
    }

    private static int brighten(int rgb, float factor) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.min(255, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    private static int darken(int rgb, float factor) {
        int r = Math.max(0, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.max(0, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.max(0, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }
}
