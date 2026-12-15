package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * 神识感知：<b>自定义按键触发</b> + 感知范围<b>由内向外逐渐扩散</b>，而且只有本机玩家能看见。
 *
 * <p><b>怎么做到"只有我看见发光"</b>：原版发光效果（{@code StatusEffects.GLOWING}）是服务端的实体状态，
 * 必然所有人可见。但"要不要画描边"和"描边什么颜色"这两件事在客户端是分开决定的：
 * <ul>
 *   <li>{@code MinecraftClient#hasOutline(Entity)} → 这个实体要不要走发光描边通道；</li>
 *   <li>{@code Entity#getTeamColorValue()} → 描边用什么颜色（原版 {@code EntityRenderer} 就是这么取色的）。</li>
 * </ul>
 * 所以只要在<b>客户端</b>用两个 mixin（{@code MinecraftClientGlowMixin} / {@code EntityGlowColorMixin}）
 * 对"本次神识扫到的实体"回答 true / 返回对应颜色，就能得到原版发光的观感，
 * 而且只在你的客户端生效 —— 别人既看不到描边，也不会收到任何包。
 *
 * <p>一次"外放"分两段：{@link #EXPAND_TICKS} 刻（2 秒）把半径从 0 扩到境界上限，
 * 再保持 {@link #HOLD_TICKS} 刻（3 秒）后自动结束（外放期间会循环往复）。
 * 外放时相机交给 {@link ShenShiFreecam}（元神出窍，本体原地不动），感知中心也跟着元神走。
 * 颜色：敌对 = 红，友善（已驯服 / 村民）= 蓝，中立 = 白。
 */
public final class ShenShiRenderer {

    private ShenShiRenderer() {
    }

    /** 默认按键：V（可在 设置 → 按键 里改）。 */
    private static final int DEFAULT_KEY = GLFW.GLFW_KEY_V;
    /** 扩散阶段时长（刻）。 */
    private static final int EXPAND_TICKS = 40;
    /** 扩散到最大后保持的时长（刻）。 */
    private static final int HOLD_TICKS = 60;

    private static final int COLOR_HOSTILE = 0xFF4040;
    private static final int COLOR_FRIENDLY = 0x4A8CFF;
    private static final int COLOR_NEUTRAL = 0xFFFFFF;

    private static KeyBinding keyBinding;
    /** 当前一次外放已经过了多少刻；-1 = 未激活。 */
    private static int pulseAge = -1;
    /** 本次神识扫到的实体（身份比较，避免 equals 带来的意外）。 */
    private static final Set<Entity> sensed = Collections.newSetFromMap(new IdentityHashMap<>());
    /** 外放时临时切到的第三人称视角，结束后还原；null = 没改过。 */
    private static Perspective perspectiveBefore = null;

    public static void register() {
        keyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.shen_shi",
                InputUtil.Type.KEYSYM,
                DEFAULT_KEY,
                CultivationKeybinds.CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(ShenShiRenderer::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null) {
            endPulse(client);
            return;
        }
        while (keyBinding.wasPressed()) {
            if (CultivationData.stage(client.player).shenShiRange() <= 0.0) {
                // 炼体阶段还没有神识：给个提示，别静默无反应
                client.player.sendMessage(Text.translatable("cultivation.shen_shi.locked",
                        Text.translatable(CultivationStage.QI_REFINING.translationKey())), true);
                continue;
            }
            if (ShenShiFreecam.isActive()) {
                endPulse(client);
            } else {
                startPulse(client);
            }
        }
        if (!ShenShiFreecam.isActive()) {
            if (pulseAge >= 0 && ++pulseAge > EXPAND_TICKS + HOLD_TICKS) {
                endPulse(client);
                return;
            }
        } else {
            // 外放期间：元神飞行，感知脉冲循环往复（持续感知周围）
            ShenShiFreecam.tick(client);
            if (pulseAge >= 0 && ++pulseAge > EXPAND_TICKS + HOLD_TICKS) {
                pulseAge = 0;
            }
        }
        refreshSensed(client);
    }

    /** 起手：元神出窍（相机飞出去，本体留在原地）并隐藏第一人称手臂，同时开始一次由内向外的感知脉冲。 */
    private static void startPulse(MinecraftClient client) {
        pulseAge = 0;
        ShenShiFreecam.toggle(client);
        // 手部渲染看的是"视角设置"而不是相机，所以外放期间切成第三人称才能真正隐藏手臂；
        // 相机会被 CameraFreecamMixin 覆盖，不受这个设置影响。
        if (client.options.getPerspective().isFirstPerson()) {
            perspectiveBefore = client.options.getPerspective();
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        }
        client.player.sendMessage(Text.translatable("cultivation.shen_shi.active",
                (int) CultivationData.stage(client.player).shenShiRange()), true);
    }

    /** 收回：结束外放（相机与视角都回到本体）并清空感知集合。 */
    private static void endPulse(MinecraftClient client) {
        pulseAge = -1;
        sensed.clear();
        ShenShiFreecam.stop();
        if (perspectiveBefore != null) {
            client.options.setPerspective(perspectiveBefore);
            perspectiveBefore = null;
        }
    }

    /** 当前感知半径：0 → 境界上限（{@link #EXPAND_TICKS} 刻内线性扩散）。 */
    private static double currentRadius(double maxRange) {
        if (pulseAge < 0) {
            return 0.0;
        }
        return maxRange * Math.min(1.0, pulseAge / (double) EXPAND_TICKS);
    }

    private static void refreshSensed(MinecraftClient client) {
        sensed.clear();
        if (pulseAge < 0 || client.player == null || client.world == null) {
            return;
        }
        double range = currentRadius(CultivationData.stage(client.player).shenShiRange());
        if (range <= 0.5) {
            return;
        }
        Box search = Box.of(center(client), range * 2.0, range * 2.0, range * 2.0);
        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || !(entity instanceof LivingEntity)) {
                continue;
            }
            if (entity.getBoundingBox().intersects(search)) {
                sensed.add(entity);
            }
        }
    }

    /** 感知中心：**始终以本体为准**（检测范围由本体决定），元神只是在本体感知半径内飞行。 */
    private static Vec3d center(MinecraftClient client) {
        return client.player.getEyePos();
    }

    /** 供客户端 mixin 查询：这个实体是否被本次神识扫到。 */
    public static boolean isSensed(Entity entity) {
        return sensed.contains(entity);
    }

    /** 供客户端 mixin 查询：扫到的实体用哪个颜色描边。 */
    public static int glowColor(Entity entity) {
        if (entity instanceof Monster) {
            return COLOR_HOSTILE;
        }
        if (entity instanceof TameableEntity tameable && tameable.isTamed()) {
            return COLOR_FRIENDLY;
        }
        if (entity instanceof VillagerEntity) {
            return COLOR_FRIENDLY;
        }
        return COLOR_NEUTRAL;
    }
}
