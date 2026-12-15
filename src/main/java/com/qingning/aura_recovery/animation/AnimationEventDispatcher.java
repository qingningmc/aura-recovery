package com.qingning.aura_recovery.animation;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.Collection;

/**
 * 客户端关键帧事件实时触发器：
 * 无论是演武动作调整器点击播放，还是游戏内实战触发关键帧动作，经过带事件的帧时立刻播放对应音效与仙侠粒子！
 */
@Environment(EnvType.CLIENT)
public final class AnimationEventDispatcher {

    private AnimationEventDispatcher() {
    }

    public static void dispatchClientEvents(Collection<AnimationEventType> events) {
        if (events == null || events.isEmpty()) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null || mc.world == null) {
            return;
        }
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;
        Vec3d look = player.getRotationVec(1.0F);
        double px = player.getX();
        double py = player.getY() + 1.15;
        double pz = player.getZ();

        for (AnimationEventType ev : events) {
            switch (ev) {
                case SOUND_SWORD_SWING -> player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.75F, 1.18F);
                case SOUND_SWORD_CHIME -> player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.45F);
                case SOUND_HEAVY_IMPACT -> player.playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.45F, 1.35F);
                case PARTICLE_SWORD_ARC -> {
                    // 沿身前挥出一道青玉刃光弧线
                    Vec3d right = new Vec3d(-look.z, 0.0, look.x).normalize();
                    SpiritAuraParticleEffect jade = new SpiritAuraParticleEffect(0x7BF2DE);
                    for (int i = -4; i <= 4; i++) {
                        double t = i / 4.0;
                        double x = px + look.x * 1.15 + right.x * t * 0.95;
                        double y = py + 0.15 - t * 0.25;
                        double z = pz + look.z * 1.15 + right.z * t * 0.95;
                        world.addParticleClient(jade, x, y, z, look.x * 0.08, 0.02, look.z * 0.08);
                    }
                    world.addParticleClient(ParticleTypes.SWEEP_ATTACK,
                            px + look.x * 1.2, py, pz + look.z * 1.2, 0.0, 0.0, 0.0);
                }
                case PARTICLE_AURA_BURST -> {
                    SpiritAuraParticleEffect gold = new SpiritAuraParticleEffect(0xF5D06B);
                    for (int i = 0; i < 14; i++) {
                        double ang = (Math.PI * 2.0 * i) / 14.0;
                        double vx = Math.cos(ang) * 0.14;
                        double vz = Math.sin(ang) * 0.14;
                        world.addParticleClient(gold, px, py - 0.3, pz, vx, 0.05, vz);
                    }
                }
                case COMBAT_HIT_WINDOW, PARRY_WINDOW -> {
                    // 判定窗口在编辑器预览时发出一缕细微金光提示时机
                    SpiritAuraParticleEffect hint = new SpiritAuraParticleEffect(
                            ev == AnimationEventType.PARRY_WINDOW ? 0x7BF2DE : 0xFFE066);
                    world.addParticleClient(hint, px + look.x * 0.85, py, pz + look.z * 0.85, 0.0, 0.04, 0.0);
                }
            }
        }
    }
}
