package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.block.custom.ForgingAnvilBlock;
import com.qingning.aura_recovery.block.entity.custom.ForgingAnvilBlockEntity;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

/**
 * 锻灵砧右侧「宣纸竖笺」浮动 HUD：
 * 准星对准放有「赤热灵胚」的锻灵砧时，小竖幅古笺自上而下丝滑展开，展示预期成品、三段塑形、余温、纯度与折数。
 */
@Environment(EnvType.CLIENT)
public final class ForgingAnvilHudRenderer {

    private static final Identifier HUD_ID = Identifier.of(Aura_Recovery.MOD_ID, "forging_anvil_preview");
    private static final int SLIP_W = 168;
    private static final int SLIP_H = 130;

    private static BlockPos lastAnvilPos = null;
    private static long shownAtMs = 0L;

    private ForgingAnvilHudRenderer() {
    }

    public static void register() {
        HudElementRegistry.addLast(HUD_ID, ForgingAnvilHudRenderer::render);
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.options.hudHidden) {
            lastAnvilPos = null;
            return;
        }
        HitResult hit = client.crosshairTarget;
        if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK) {
            lastAnvilPos = null;
            return;
        }
        BlockPos pos = bhr.getBlockPos();
        BlockState state = client.world.getBlockState(pos);
        if (!(state.getBlock() instanceof ForgingAnvilBlock)
                || !(client.world.getBlockEntity(pos) instanceof ForgingAnvilBlockEntity anvil)) {
            lastAnvilPos = null;
            return;
        }
        ItemStack held = anvil.getHeldItem();
        if (!held.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            lastAnvilPos = null;
            return;
        }

        long now = Util.getMeasuringTimeMs();
        if (!pos.equals(lastAnvilPos)) {
            lastAnvilPos = pos.toImmutable();
            shownAtMs = now;
        }
        float unroll = XianxiaUiTheme.easeOutCubic(now - shownAtMs, 220.0);

        HotBlankData data = HotSpiritBlankItem.getData(held);
        int aimZone = ForgingAnvilBlock.resolveZone(state, pos, bhr.getPos());
        int hotspot = anvil.getHotspotZone();
        ForgingWeaponType exact = ForgingWeaponType.matchExact(data);
        ForgingWeaponType expected = ForgingWeaponType.closestMatch(data);

        TextRenderer tr = client.textRenderer;
        int x = client.getWindow().getScaledWidth() - SLIP_W - 8;
        int y = (client.getWindow().getScaledHeight() - SLIP_H) / 2;

        // 宣纸小竖笺自上而下真实展开（上轴定住、画心拉伸、下轴滚落）
        int topH = 13;
        int botH = 14;
        int bodyFullH = SLIP_H - topH - botH;
        int curBodyH = Math.round(bodyFullH * unroll);

        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, XianxiaUiTheme.TEX_ANVIL_SLIP,
                x, y, 0.0F, 0.0F, SLIP_W, topH, SLIP_W, SLIP_H);
        if (curBodyH > 0) {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, XianxiaUiTheme.TEX_ANVIL_SLIP,
                    x, y + topH, 0.0F, (float) (topH + bodyFullH - curBodyH), SLIP_W, curBodyH, SLIP_W, SLIP_H);
        }
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, XianxiaUiTheme.TEX_ANVIL_SLIP,
                x, y + topH + curBodyH, 0.0F, (float) (topH + bodyFullH), SLIP_W, botH, SLIP_W, SLIP_H);

        if (unroll < 0.80F) {
            return;
        }

        int padX = x + 16;
        int contentW = SLIP_W - 32;

        // 标题栏
        ctx.drawText(tr, Text.translatable("hud.aura_recovery.anvil.title"), padX, y + 18, XianxiaUiTheme.INK_TITLE, false);
        ctx.fill(padX, y + 28, padX + contentW, y + 29, XianxiaUiTheme.INK_DIVIDER);

        // 预期成品行
        int curY = y + 32;
        Text weaponName = Text.translatable(expected.translationKey());
        boolean malformed = data.isMalformed();
        if (exact != null) {
            ctx.drawText(tr, Text.translatable("hud.aura_recovery.anvil.ready", weaponName),
                    padX, curY, XianxiaUiTheme.INK_GOLD, false);
        } else if (malformed) {
            ctx.drawText(tr, Text.translatable("hud.aura_recovery.anvil.malformed"),
                    padX, curY, XianxiaUiTheme.INK_CINNABAR, false);
        } else {
            ctx.drawText(tr, Text.translatable("hud.aura_recovery.anvil.expected", weaponName),
                    padX, curY, XianxiaUiTheme.INK_JADE, false);
        }
        curY += 12;

        // 三段塑形进度条（锋 / 脊 / 柄）
        drawZoneRow(ctx, tr, padX, curY, contentW,
                Text.translatable("hud.aura_recovery.anvil.zone_tip"),
                data.tipShape(), expected.targetTip(), aimZone == 0, hotspot == 0);
        curY += 11;
        drawZoneRow(ctx, tr, padX, curY, contentW,
                Text.translatable("hud.aura_recovery.anvil.zone_body"),
                data.bodyShape(), expected.targetBody(), aimZone == 1, hotspot == 1);
        curY += 11;
        drawZoneRow(ctx, tr, padX, curY, contentW,
                Text.translatable("hud.aura_recovery.anvil.zone_hilt"),
                data.hiltShape(), expected.targetHilt(), aimZone == 2, hotspot == 2);
        curY += 12;

        // 余温条
        int tempColor = data.isTooCold() ? XianxiaUiTheme.INK_MUTED
                : (data.temperature() >= 60 ? 0xFFC95A1E : XianxiaUiTheme.INK_CINNABAR);
        ctx.drawText(tr, Text.translatable("hud.aura_recovery.anvil.temp", data.temperature()), padX, curY, tempColor, false);
        int barX = padX + 54;
        int barW = contentW - 54;
        XianxiaUiTheme.drawInkProgressBar(ctx, barX, curY + 2, barW, 5, data.temperature() / 100.0F,
                data.isTooCold() ? 0xFF8C867C : 0xFFFF9A3C,
                data.isTooCold() ? 0xFF6B655C : 0xFFC93B1E);
        curY += 11;

        // 纯度与百炼折数
        ctx.drawText(tr, Text.translatable("hud.aura_recovery.anvil.purity_folds",
                data.purity(), data.purityCap(), data.folds()), padX, curY, XianxiaUiTheme.INK_JADE, false);
        curY += 11;

        // 操作提示
        ctx.drawText(tr, Text.translatable(data.isTooCold()
                        ? "hud.aura_recovery.anvil.hint_reheat"
                        : "hud.aura_recovery.anvil.hint_controls"),
                padX, curY, data.isTooCold() ? XianxiaUiTheme.INK_CINNABAR : XianxiaUiTheme.INK_MUTED, false);
    }

    private static void drawZoneRow(DrawContext ctx, TextRenderer tr, int x, int y, int width,
                                    Text zoneName, int current, int target, boolean aimed, boolean hotspot) {
        int nameColor = aimed ? XianxiaUiTheme.INK_TITLE : XianxiaUiTheme.INK_MUTED;
        if (aimed) {
            ctx.fill(x - 3, y - 1, x + width + 3, y + 9, 0x389B7034);
        }
        String prefix = hotspot ? "✦" : (aimed ? "▸" : " ");
        ctx.drawText(tr, Text.literal(prefix).append(zoneName), x, y, hotspot ? XianxiaUiTheme.INK_GOLD : nameColor, false);

        int segX = x + 38;
        int segW = 14;
        int gap = 3;
        for (int i = 1; i <= 4; i++) {
            int sx = segX + (i - 1) * (segW + gap);
            boolean filled = i <= current;
            boolean isTarget = i == target;
            int fillColor;
            if (filled) {
                fillColor = current > target ? XianxiaUiTheme.INK_CINNABAR
                        : (current == target ? 0xFF288A6B : 0xFFC9872C);
            } else {
                fillColor = 0x88BDA784;
            }
            ctx.fill(sx, y + 2, sx + segW, y + 7, fillColor);
            if (isTarget) {
                XianxiaUiTheme.drawBorder(ctx, sx - 1, y + 1, segW + 2, 7, 0xCCB87E1E);
            }
        }
    }
}
