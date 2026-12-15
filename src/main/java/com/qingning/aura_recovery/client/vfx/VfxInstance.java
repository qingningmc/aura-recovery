package com.qingning.aura_recovery.client.vfx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/**
 * 客户端程序化 3D 特效实例统一接口。
 */
@Environment(EnvType.CLIENT)
public interface VfxInstance {

    /** 每客户端 tick 推进一次状态；返回 false 表示寿终移除。 */
    boolean tick(ClientWorld world);

    /** 在世界空间中渲染（调用前 MatrixStack 已平移至 -camPos）。 */
    void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta);
}
