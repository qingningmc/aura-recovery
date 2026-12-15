package com.qingning.aura_recovery.compendium.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.compendium.MultiblockDiagram;
import com.qingning.aura_recovery.compendium.MultiblockDiagram.VoxelCell;
import com.qingning.aura_recovery.mixin.client.CameraAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockModelRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * 植物魔法风格「真实方块模型全息虚影投影器」：
 * <ul>
 *   <li>直接渲染每个格位对应的真实 3D 方块模型（含贴图与朝向旋转）并施加半透明发光全息效果；</li>
 *   <li>未锚定时跟手贴合准星落点，右键方块即可原地锚定；</li>
 *   <li>按 {@code [} 顺时针旋转 90°（同步旋转方块模型朝向），按 {@code ]} 逐层切片，按 {@code \} 收起虚影；</li>
 *   <li>摆对自动隐去、误放脉动朱红警示盒，全部齐备后清音提示并功成消散！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class MultiblockHologramController {

    private static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");
    private static final Identifier HUD_ID = Identifier.of(Aura_Recovery.MOD_ID, "multiblock_hologram_hud");

    private static @Nullable MultiblockDiagram activeDiagram = null;
    private static @Nullable BlockPos anchorOrigin = null;
    private static boolean anchored = false;
    private static int rotation = 0; // 0..3 × 90°
    private static int layerFilter = -1;
    private static int lastPlacedCount = 0;
    private static int lastRequiredCount = 0;
    private static int lastWrongCount = 0;

    private static boolean prevRotateKey = false;
    private static boolean prevLayerKey = false;
    private static boolean prevCancelKey = false;

    private MultiblockHologramController() {
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(MultiblockHologramController::renderWorld);
        HudElementRegistry.addLast(HUD_ID, MultiblockHologramController::renderHud);
        ClientTickEvents.END_CLIENT_TICK.register(MultiblockHologramController::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear(false));

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() && activeDiagram != null && !anchored && hitResult != null) {
                BlockPos base = computeAnchorFromHit(hitResult.getBlockPos().offset(hitResult.getSide()), activeDiagram);
                anchorOrigin = base;
                anchored = true;
                player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.55F, 1.35F);
                player.sendMessage(Text.translatable("screen.aura_recovery.compendium.hologram_anchored")
                        .withColor(0xFF8CEAD8), true);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    public static boolean isActive() {
        return activeDiagram != null;
    }

    public static boolean isShowing(@Nullable MultiblockDiagram diagram) {
        return diagram != null && activeDiagram != null && activeDiagram.id().equals(diagram.id());
    }

    public static void start(MultiblockDiagram diagram) {
        activeDiagram = diagram;
        anchored = false;
        anchorOrigin = null;
        rotation = 0;
        layerFilter = -1;
        lastPlacedCount = 0;
        lastRequiredCount = 0;
        lastWrongCount = 0;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.5F, 1.25F);
            mc.player.sendMessage(Text.translatable("screen.aura_recovery.compendium.hologram_started",
                    Text.translatable(diagram.titleKey())).withColor(0xFFF2D288), true);
        }
    }

    public static void clear(boolean notify) {
        boolean had = activeDiagram != null;
        activeDiagram = null;
        anchored = false;
        anchorOrigin = null;
        layerFilter = -1;
        if (notify && had) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 0.9F);
                mc.player.sendMessage(Text.translatable("screen.aura_recovery.compendium.hologram_cleared")
                        .withColor(0xFFC8C0B4), true);
            }
        }
    }

    private static void tick(MinecraftClient client) {
        if (activeDiagram == null || client.world == null || client.player == null) {
            return;
        }
        if (client.currentScreen == null) {
            boolean rotKey = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_BRACKET);
            boolean layKey = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_BRACKET);
            boolean clrKey = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_BACKSLASH);

            if (rotKey && !prevRotateKey) {
                rotation = (rotation + 1) % 4;
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.25F);
            }
            if (layKey && !prevLayerKey) {
                layerFilter++;
                if (layerFilter >= activeDiagram.sizeY()) {
                    layerFilter = -1;
                }
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.15F);
            }
            if (clrKey && !prevCancelKey) {
                clear(true);
                prevRotateKey = rotKey;
                prevLayerKey = layKey;
                prevCancelKey = clrKey;
                return;
            }
            prevRotateKey = rotKey;
            prevLayerKey = layKey;
            prevCancelKey = clrKey;
        }

        if (!anchored) {
            HitResult hit = client.crosshairTarget;
            if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
                anchorOrigin = computeAnchorFromHit(bhr.getBlockPos().offset(bhr.getSide()), activeDiagram);
            } else {
                Vec3d ahead = client.player.getEyePos().add(client.player.getRotationVector().multiply(4.2));
                anchorOrigin = computeAnchorFromHit(BlockPos.ofFloored(ahead), activeDiagram);
            }
        }

        if (anchorOrigin != null) {
            int req = 0;
            int ok = 0;
            int wrong = 0;
            for (VoxelCell cell : activeDiagram.cells()) {
                if (!cell.checkInWorld()) continue;
                req++;
                BlockPos wp = toWorldPos(anchorOrigin, activeDiagram, cell.x(), cell.y(), cell.z(), rotation);
                BlockState state = client.world.getBlockState(wp);
                if (cell.worldMatcher().test(state)) {
                    ok++;
                } else if (!state.isAir() && !state.isReplaceable()) {
                    wrong++;
                }
            }
            lastRequiredCount = req;
            lastPlacedCount = ok;
            lastWrongCount = wrong;

            if (anchored && req > 0 && ok >= req) {
                String doneTitle = Text.translatable(activeDiagram.titleKey()).getString();
                client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.65F, 1.25F);
                client.player.sendMessage(Text.translatable("screen.aura_recovery.compendium.hologram_complete", doneTitle)
                        .withColor(0xFF7BE8C8), true);
                clear(false);
            }
        }
    }

    private static BlockPos computeAnchorFromHit(BlockPos centerBase, MultiblockDiagram diagram) {
        return centerBase.add(-(diagram.sizeX() / 2), 0, -(diagram.sizeZ() / 2));
    }

    private static BlockRotation blockRotationFor(int rot) {
        return switch (rot & 3) {
            case 1 -> BlockRotation.CLOCKWISE_90;
            case 2 -> BlockRotation.CLOCKWISE_180;
            case 3 -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        };
    }

    private static BlockPos toWorldPos(BlockPos origin, MultiblockDiagram d, int cx, int cy, int cz, int rot) {
        int maxX = d.sizeX() - 1;
        int maxZ = d.sizeZ() - 1;
        int rx;
        int rz;
        switch (rot & 3) {
            case 1 -> { rx = maxZ - cz; rz = cx; }
            case 2 -> { rx = maxX - cx; rz = maxZ - cz; }
            case 3 -> { rx = cz; rz = maxX - cx; }
            default -> { rx = cx; rz = cz; }
        }
        return origin.add(rx, cy, rz);
    }

    private static void renderWorld(WorldRenderContext ctx) {
        if (activeDiagram == null || anchorOrigin == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.gameRenderer == null) {
            return;
        }
        MatrixStack matrices = ctx.matrices();
        VertexConsumerProvider consumers = ctx.consumers();
        if (matrices == null || consumers == null) {
            return;
        }

        Vec3d camPos = ((CameraAccessor) mc.gameRenderer.getCamera()).aura_recovery$getPos();
        float pulse = 0.5F + 0.5F * (float) Math.sin(Util.getMeasuringTimeMs() * 0.0055);
        BlockRenderManager blockRenderManager = mc.getBlockRenderManager();
        BlockRotation blockRot = blockRotationFor(rotation);

        // 1. 渲染半透明真实 3D 方块模型虚影（复用方块图集半透明管线 + 透明度包装器）
        RenderLayer blockGhostLayer = RenderLayers.entityTranslucent(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
        VertexConsumer rawBlockVc = consumers.getBuffer(blockGhostLayer);
        float ghostAlpha = (anchored ? 0.56F : 0.48F) + pulse * 0.14F;
        GhostAlphaVertexConsumer ghostVc = new GhostAlphaVertexConsumer(rawBlockVc, ghostAlpha);

        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);

        for (VoxelCell cell : activeDiagram.cells()) {
            if (layerFilter >= 0 && cell.y() != layerFilter) {
                continue;
            }
            BlockPos wp = toWorldPos(anchorOrigin, activeDiagram, cell.x(), cell.y(), cell.z(), rotation);
            BlockState real = mc.world.getBlockState(wp);

            if (!cell.checkInWorld()) {
                continue; // 净空示意格由下方轻雾薄框绘制
            }
            if (cell.worldMatcher().test(real)) {
                continue; // 已正确摆放：隐去虚影，让玩家放下的真实方块清晰呈现
            }

            BlockState ghostState = cell.ghostStateSupplier() != null ? cell.ghostStateSupplier().get() : null;
            if (ghostState != null) {
                BlockState rotatedGhost = ghostState.rotate(blockRot);
                BlockStateModel model = blockRenderManager.getModel(rotatedGhost);
                boolean wrongHere = !real.isAir() && !real.isReplaceable();
                float rTint = wrongHere ? 1.0F : 0.86F;
                float gTint = wrongHere ? 0.36F : 0.98F;
                float bTint = wrongHere ? 0.34F : 1.0F;

                matrices.push();
                // 略微缩进 0.002 防止与相邻实块表面 Z-fighting
                matrices.translate(wp.getX() + 0.002F, wp.getY() + 0.002F, wp.getZ() + 0.002F);
                matrices.scale(0.996F, 0.996F, 0.996F);
                BlockModelRenderer.render(
                        matrices.peek(),
                        ghostVc,
                        model,
                        rTint, gTint, bTint,
                        0x00F000F0,
                        OverlayTexture.DEFAULT_UV
                );
                matrices.pop();
            }
        }

        // 2. 渲染净空示意轻雾格 & 误放方块脉动朱红警示框
        RenderLayer tintLayer = RenderLayers.entityTranslucent(WHITE_TEX);
        VertexConsumer tintVc = consumers.getBuffer(tintLayer);
        for (VoxelCell cell : activeDiagram.cells()) {
            if (layerFilter >= 0 && cell.y() != layerFilter) {
                continue;
            }
            BlockPos wp = toWorldPos(anchorOrigin, activeDiagram, cell.x(), cell.y(), cell.z(), rotation);
            BlockState real = mc.world.getBlockState(wp);

            if (!cell.checkInWorld()) {
                emitTranslucentBox(matrices, tintVc,
                        wp.getX() + 0.08F, wp.getY() + 0.08F, wp.getZ() + 0.08F,
                        wp.getX() + 0.92F, wp.getY() + 0.92F, wp.getZ() + 0.92F,
                        0x7AE4D2, (int) (32 + pulse * 18));
            } else if (!cell.worldMatcher().test(real) && !real.isAir() && !real.isReplaceable()) {
                // 误放警示红罩（略包在错放方块之外）
                emitTranslucentBox(matrices, tintVc,
                        wp.getX() - 0.01F, wp.getY() - 0.01F, wp.getZ() - 0.01F,
                        wp.getX() + 1.01F, wp.getY() + 1.01F, wp.getZ() + 1.01F,
                        0xFF3E34, (int) (80 + pulse * 55));
            }
        }

        matrices.pop();
    }

    private static void renderHud(DrawContext ctx, RenderTickCounter tickCounter) {
        if (activeDiagram == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.currentScreen != null) {
            return;
        }
        TextRenderer tr = mc.textRenderer;
        String title = Text.translatable(activeDiagram.titleKey()).getString();
        String layerStr = layerFilter < 0 ? "全层" : ("第 " + (layerFilter + 1) + " 层");
        String status = anchored
                ? String.format("已锚定 · %d/%d 块%s · %s",
                lastPlacedCount, lastRequiredCount,
                lastWrongCount > 0 ? (" · 误放 " + lastWrongCount) : "",
                layerStr)
                : ("瞄准地面右键锚定 · " + layerStr);
        String keys = "[ 顺转90°  ·  ] 切换层级  ·  \\ 收起虚影";

        int w = Math.max(Math.max(tr.getWidth(title) + 28, tr.getWidth(status) + 28), tr.getWidth(keys) + 28);
        int h = 42;
        int x = (mc.getWindow().getScaledWidth() - w) / 2;
        int y = 10;

        ctx.fill(x, y, x + w, y + h, 0xCC161B24);
        XianxiaUiTheme.drawBorder(ctx, x, y, w, h, lastWrongCount > 0 ? 0xEED95848 : 0xCC7BE8D8);
        ctx.drawTextWithShadow(tr, "✦ 全息虚影 · " + title, x + (w - tr.getWidth("✦ 全息虚影 · " + title)) / 2, y + 5, 0xFFF5E6C2);
        ctx.drawTextWithShadow(tr, status, x + (w - tr.getWidth(status)) / 2, y + 17,
                lastWrongCount > 0 ? 0xFFFF8878 : 0xFF8AEBD8);
        ctx.drawText(tr, keys, x + (w - tr.getWidth(keys)) / 2, y + 29, 0xFFB8C4CE, false);
    }

    /**
     * 半透明方块顶点包装器：拦截 BakedQuad 与 vertex 写入，统一乘上全息透明度系数。
     */
    private static final class GhostAlphaVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final float alphaScale;

        GhostAlphaVertexConsumer(VertexConsumer delegate, float alphaScale) {
            this.delegate = delegate;
            this.alphaScale = Math.clamp(alphaScale, 0.05F, 1.0F);
        }

        private int scaleArgb(int argb) {
            int a = (argb >>> 24) & 0xFF;
            int na = Math.clamp(Math.round(a * this.alphaScale), 10, 255);
            return (na << 24) | (argb & 0x00FFFFFF);
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            this.delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            int na = Math.clamp(Math.round(alpha * this.alphaScale), 10, 255);
            this.delegate.color(red, green, blue, na);
            return this;
        }

        @Override
        public VertexConsumer color(int argb) {
            this.delegate.color(scaleArgb(argb));
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            this.delegate.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            this.delegate.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            this.delegate.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.delegate.normal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer lineWidth(float width) {
            this.delegate.lineWidth(width);
            return this;
        }

        @Override
        public void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                           float normalX, float normalY, float normalZ) {
            this.delegate.vertex(x, y, z, scaleArgb(color), u, v, overlay, light, normalX, normalY, normalZ);
        }

        @Override
        public void quad(MatrixStack.Entry matrixEntry, BakedQuad quad, float red, float green, float blue,
                         float alpha, int light, int overlay) {
            this.delegate.quad(matrixEntry, quad, red, green, blue, alpha * this.alphaScale, light, overlay);
        }

        @Override
        public void quad(MatrixStack.Entry matrixEntry, BakedQuad quad, float[] brightnesses,
                         float red, float green, float blue, float alpha, int[] lights, int overlay) {
            this.delegate.quad(matrixEntry, quad, brightnesses, red, green, blue, alpha * this.alphaScale, lights, overlay);
        }
    }

    private static void emitTranslucentBox(MatrixStack matrices, VertexConsumer vc,
                                           float x0, float y0, float z0,
                                           float x1, float y1, float z1,
                                           int rgb, int alpha) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f m = entry.getPositionMatrix();
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int light = 0x00F000F0;

        quad(vc, entry, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, alpha, 0, 1, 0, light);
        quad(vc, entry, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, alpha, 0, -1, 0, light);
        quad(vc, entry, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, alpha, 0, 0, -1, light);
        quad(vc, entry, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, alpha, 0, 0, 1, light);
        quad(vc, entry, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, alpha, -1, 0, 0, light);
        quad(vc, entry, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, alpha, 1, 0, 0, light);
    }

    private static void quad(VertexConsumer vc, MatrixStack.Entry e, Matrix4f m,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int a,
                             float nx, float ny, float nz, int light) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
    }
}
