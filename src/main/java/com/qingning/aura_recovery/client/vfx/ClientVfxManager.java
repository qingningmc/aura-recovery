package com.qingning.aura_recovery.client.vfx;

import com.qingning.aura_recovery.mixin.client.CameraAccessor;
import com.qingning.aura_recovery.network.SpawnVfxPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 仙侠 3D 程序化特效统一客户端调度中心：
 * 管理五大 3D 特效原语的生命周期、服务端广播接收与 {@link WorldRenderEvents#END_MAIN} 统一批渲染。
 */
@Environment(EnvType.CLIENT)
public final class ClientVfxManager {

    private static final int MAX_ACTIVE_VFX = 256;
    private static final List<VfxInstance> ACTIVE = new ArrayList<>();

    private ClientVfxManager() {
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(ClientVfxManager::renderWorld);
        ClientTickEvents.END_CLIENT_TICK.register(ClientVfxManager::tickClient);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());

        ClientPlayNetworking.registerGlobalReceiver(SpawnVfxPayload.ID, (payload, context) ->
                context.client().execute(() -> handlePayload(payload)));
    }

    public static void add(VfxInstance instance) {
        if (instance == null) return;
        if (ACTIVE.size() >= MAX_ACTIVE_VFX) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(instance);
    }

    private static void handlePayload(SpawnVfxPayload p) {
        switch (p.kind()) {
            case SpawnVfxPayload.KIND_RIBBON_HELIX -> {
                if (p.entityId() >= 0) {
                    for (VfxInstance v : ACTIVE) {
                        if (v instanceof RibbonTrailVfx helix && helix.matchesFollowHelix(p.entityId())) {
                            helix.refresh(p.durationTicks(), p.color());
                            return;
                        }
                    }
                }
                add(RibbonTrailVfx.createHelix(
                        new Vec3d(p.x1(), p.y1(), p.z1()),
                        (float) p.x2(),
                        (float) p.y2(),
                        p.color(),
                        p.durationTicks(),
                        p.extra(),
                        p.entityId()
                ));
            }
            case SpawnVfxPayload.KIND_RIBBON_ENTITY_TRAIL -> {
                // 若该实体已有活跃流光拖尾，直接续期而非叠出重复绸带
                for (VfxInstance v : ACTIVE) {
                    if (v instanceof RibbonTrailVfx trail && trail.matchesEntityTrail(p.entityId())) {
                        trail.extendDuration(p.durationTicks());
                        return;
                    }
                }
                add(RibbonTrailVfx.createEntityTrail(
                        p.entityId(),
                        p.extra() / 1000.0,
                        p.scale(),
                        p.color(),
                        p.durationTicks()
                ));
            }
            case SpawnVfxPayload.KIND_LIGHTNING_ARC -> add(new LightningArcVfx(
                    new Vec3d(p.x1(), p.y1(), p.z1()),
                    new Vec3d(p.x2(), p.y2(), p.z2()),
                    p.color(),
                    p.scale(),
                    p.durationTicks(),
                    p.extra()
            ));
            case SpawnVfxPayload.KIND_RIPPLE_SHIELD -> add(new RippleShieldVfx(
                    p.entityId(),
                    new Vec3d(p.x1(), p.y1(), p.z1()),
                    new Vec3d(p.x2(), p.y2(), p.z2()),
                    p.color(),
                    p.scale(),
                    p.durationTicks()
            ));
            case SpawnVfxPayload.KIND_GROUND_BAGUA_RING -> {
                if (p.entityId() >= 0) {
                    for (VfxInstance v : ACTIVE) {
                        if (v instanceof GroundRuneRingVfx ring && ring.matchesFollowBagua(p.entityId())) {
                            ring.refresh(p.durationTicks(), p.color());
                            return;
                        }
                    }
                }
                add(new GroundRuneRingVfx(
                        false,
                        new Vec3d(p.x1(), p.y1(), p.z1()),
                        p.color(),
                        p.scale(),
                        p.durationTicks(),
                        p.entityId()
                ));
            }
            case SpawnVfxPayload.KIND_GROUND_WATER_RIPPLE -> add(new GroundRuneRingVfx(
                    true,
                    new Vec3d(p.x1(), p.y1(), p.z1()),
                    p.color(),
                    p.scale(),
                    p.durationTicks(),
                    -1
            ));
            case SpawnVfxPayload.KIND_SPELL_CONSTRUCT -> add(new SpellConstructVfx(
                    p.extra(),
                    new Vec3d(p.x1(), p.y1(), p.z1()),
                    new Vec3d(p.x2(), p.y2(), p.z2()),
                    p.color(),
                    p.scale(),
                    p.durationTicks()
            ));
            case SpawnVfxPayload.KIND_BLADE_SWEEP -> {
                int stage = Math.clamp((int) Math.round(p.y2()), 1, 3);
                byte style = (byte) p.extra();
                for (VfxInstance v : ACTIVE) {
                    if (v instanceof BladeSweepVfx sweep && sweep.isRecentMatch(p.entityId(), stage, style)) {
                        return; // 本地已零延迟预测生成，避免双份重影
                    }
                }
                add(new BladeSweepVfx(
                        p.entityId(),
                        style,
                        (float) p.x1(),
                        (float) p.y1(),
                        (float) p.z1(),
                        (float) p.x2(),
                        stage,
                        (float) p.z2(),
                        p.color(),
                        p.scale(),
                        p.durationTicks()
                ));
            }
            default -> {
            }
        }
    }

    private static void tickClient(MinecraftClient client) {
        if (client.world == null || client.isPaused()) {
            return;
        }
        MeditationWorldStoneRenderer.tick(client);
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<VfxInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (!it.next().tick(client.world)) {
                it.remove();
            }
        }
    }

    private static void renderWorld(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.gameRenderer == null) {
            return;
        }
        boolean hasMeditationStones = mc.currentScreen instanceof com.qingning.aura_recovery.screen.MeditationScreen;
        if (ACTIVE.isEmpty() && !hasMeditationStones) {
            return;
        }
        MatrixStack matrices = ctx.matrices();
        VertexConsumerProvider consumers = ctx.consumers();
        if (matrices == null || consumers == null) {
            return;
        }
        Vec3d camPos = ((CameraAccessor) mc.gameRenderer.getCamera()).aura_recovery$getPos();
        float tickDelta = mc.getRenderTickCounter().getTickProgress(false);

        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);
        for (int i = 0; i < ACTIVE.size(); i++) {
            ACTIVE.get(i).render(mc.world, matrices, consumers, camPos, tickDelta);
        }
        if (hasMeditationStones) {
            MeditationWorldStoneRenderer.render(mc, matrices, consumers, camPos, tickDelta);
        }
        matrices.pop();
    }
}
