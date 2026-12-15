package com.qingning.aura_recovery.client.vfx;

import com.qingning.aura_recovery.cultivation.client.MeditationCameraController;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.screen.MeditationScreen;
import com.qingning.aura_recovery.screen.MeditationScreenHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * 打坐内观 3D 实景联动渲染器：
 * <ul>
 *   <li>在盘膝打坐的玩家左膝外侧、右膝外侧、身前下方（三才方位）实时渲染已装填的悬浮自转 3D 灵石晶簇；</li>
 *   <li>每隔数 tick 从悬浮灵石向玩家丹田牵引一缕细微灵气流光，让 2D 阵眼灵圈与 3D 实景浑然一体！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class MeditationWorldStoneRenderer {

    private static int tickCounter = 0;

    private MeditationWorldStoneRenderer() {
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || !(client.currentScreen instanceof MeditationScreen screen)) {
            return;
        }
        tickCounter++;
        if (tickCounter % 7 != 0) {
            return;
        }
        ClientPlayerEntity player = client.player;
        MeditationScreenHandler handler = screen.getScreenHandler();
        float timeSec = Util.getMeasuringTimeMs() / 1000.0F;
        Vec3d dantian = MeditationCameraController.getDantianWorldPos(player);

        int slotToEmit = (tickCounter / 7) % MeditationScreenHandler.STONE_SLOTS;
        ItemStack stack = handler.stoneInventory().getStack(slotToEmit);
        if (stack.isEmpty() || !(stack.getItem() instanceof SpiritStoneItem stone)) {
            return;
        }
        int color = resolveStoneColor(stack, stone);
        Vec3d stonePos = MeditationCameraController.getSpiritStoneWorldPos(player, slotToEmit, timeSec);
        Vec3d toDantian = dantian.subtract(stonePos);
        Vec3d vel = toDantian.multiply(0.065);
        client.world.addParticleClient(
                ModParticles.inkWisp(color, 0.55F),
                stonePos.x, stonePos.y, stonePos.z,
                vel.x, vel.y, vel.z
        );
    }

    public static void render(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider consumers,
                              Vec3d camPos, float tickDelta) {
        if (client.world == null || client.player == null || !(client.currentScreen instanceof MeditationScreen screen)) {
            return;
        }
        ClientPlayerEntity player = client.player;
        MeditationScreenHandler handler = screen.getScreenHandler();
        float timeSec = Util.getMeasuringTimeMs() / 1000.0F;

        RenderLayer layer = VfxTextureHelper.emissiveTranslucent(VfxTextureHelper.WHITE_TEX);
        VertexConsumer vc = consumers.getBuffer(layer);
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;

        for (int i = 0; i < MeditationScreenHandler.STONE_SLOTS; i++) {
            ItemStack stack = handler.stoneInventory().getStack(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof SpiritStoneItem stone)) {
                continue;
            }
            int color = resolveStoneColor(stack, stone);
            Vec3d pos = MeditationCameraController.getSpiritStoneWorldPos(player, i, timeSec);

            int cr = VfxTextureHelper.coreMixR(color, 0.58F);
            int cg = VfxTextureHelper.coreMixG(color, 0.58F);
            int cb = VfxTextureHelper.coreMixB(color, 0.58F);
            int br = (color >> 16) & 0xFF;
            int bg = (color >> 8) & 0xFF;
            int bb = color & 0xFF;

            float spinDeg = (timeSec * 52.0F + i * 120.0F) % 360.0F;
            float tiltDeg = MathHelper.sin(timeSec * 2.1F + i) * 11.0F;

            matrices.push();
            matrices.translate(pos.x, pos.y, pos.z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spinDeg));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tiltDeg));
            MatrixStack.Entry entry = matrices.peek();

            // 1. 立体六棱双锥灵晶本体（上下尖峰 + 腰部六面晶棱）
            emitCrystalPrism(entry, vc, 0.088F, 0.165F, br, bg, bb, cr, cg, cb, 225, light);
            // 2. 内部炽白灵核
            emitCrystalPrism(entry, vc, 0.042F, 0.085F, 255, 255, 255, cr, cg, cb, 240, light);

            // 3. 灵晶腰部轻薄水平灵韵光圈
            float ringR = 0.145F + 0.015F * MathHelper.sin(timeSec * 4.0F + i);
            int ringSegs = 12;
            for (int s = 0; s < ringSegs; s++) {
                float a0 = (float) (s * Math.PI * 2.0 / ringSegs);
                float a1 = (float) ((s + 1) * Math.PI * 2.0 / ringSegs);
                float c0 = MathHelper.cos(a0), s0 = MathHelper.sin(a0);
                float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
                float inR = ringR * 0.78F;
                VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                        c0 * ringR, 0.0F, s0 * ringR, 0F, 0F, br, bg, bb, 0,
                        c1 * ringR, 0.0F, s1 * ringR, 1F, 0F, br, bg, bb, 0,
                        c1 * inR, 0.0F, s1 * inR, 1F, 1F, cr, cg, cb, 115,
                        c0 * inR, 0.0F, s0 * inR, 0F, 1F, cr, cg, cb, 115, light);
            }

            matrices.pop();
        }
    }

    private static void emitCrystalPrism(MatrixStack.Entry entry, VertexConsumer vc,
                                         float radius, float halfHeight,
                                         int r, int g, int b, int tipR, int tipG, int tipB,
                                         int alpha, int light) {
        int sides = 6;
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / sides);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / sides);
            float x0 = MathHelper.cos(a0) * radius;
            float z0 = MathHelper.sin(a0) * radius;
            float x1 = MathHelper.cos(a1) * radius;
            float z1 = MathHelper.sin(a1) * radius;

            // 上锥面
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    0.0F, halfHeight, 0.0F, 0.5F, 0.0F, tipR, tipG, tipB, alpha,
                    0.0F, halfHeight, 0.0F, 0.5F, 0.0F, tipR, tipG, tipB, alpha,
                    x1, 0.0F, z1, 1.0F, 1.0F, r, g, b, alpha,
                    x0, 0.0F, z0, 0.0F, 1.0F, r, g, b, alpha, light);

            // 下锥面
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    x0, 0.0F, z0, 0.0F, 0.0F, r, g, b, alpha,
                    x1, 0.0F, z1, 1.0F, 0.0F, r, g, b, alpha,
                    0.0F, -halfHeight, 0.0F, 0.5F, 1.0F, tipR, tipG, tipB, alpha,
                    0.0F, -halfHeight, 0.0F, 0.5F, 1.0F, tipR, tipG, tipB, alpha, light);
        }
    }

    public static int resolveStoneColor(ItemStack stack, SpiritStoneItem stone) {
        if (stone.element() != null) {
            return stone.particleColor() & 0xFFFFFF;
        }
        return SpiritStoneItem.getData(stack).blendColor() & 0xFFFFFF;
    }
}
