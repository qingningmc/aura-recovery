package com.qingning.aura_recovery.cultivation.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 神识外放的"元神"：本体原地不动，视角像旁观一样飞出去。
 *
 * <p>实现要点：
 * <ul>
 *   <li>视线由<b>鼠标增量</b>驱动：vanilla 每帧已经把鼠标增量加到玩家朝向上了，这里取差值转给元神，
 *       再把玩家朝向还原 —— 于是身体不转头、也不会因为转头给服务端发包。</li>
 *   <li>本体不动：{@code PlayerFreecamMixin} 在外放期间取消 {@code ClientPlayerEntity#tickMovement}。</li>
 *   <li>平滑：位置/朝向按客户端刻记录 {@code prev*}，渲染时按 {@code tickProgress} 插值
 *       （否则相机会以 20 次/秒跳变，看起来"卡卡的"）。</li>
 *   <li><b>活动范围</b>：元神不能飞出本体的神识感知半径（{@link com.qingning.aura_recovery.cultivation.CultivationStage#shenShiRange()}），
 *       超出就被拉回球面 —— 所以"放出范围"永远不大于检测范围。</li>
 *   <li><b>穿墙规则</b>：目标位置被方块挡住时，沿移动方向最多再找 {@link #MAX_PENETRATION} 格；
 *       找到空位就直接穿过去（薄墙、窄缝），找不到就原地不动 —— 永远不会卡在方块里。</li>
 * </ul>
 */
public final class ShenShiFreecam {

    private ShenShiFreecam() {
    }

    /** 每刻移动距离（格）。 */
    private static final double SPEED = 0.45;
    /** 按住疾跑键时的倍率。 */
    private static final double SPRINT_MULTIPLIER = 2.5;
    /** 可以直接穿透的厚度上限（格）—— 需求里的"小于三格"。 */
    private static final double MAX_PENETRATION = 3.0;
    /** 寻找空位时的步长。 */
    private static final double STEP = 0.25;

    private static boolean active;
    private static Vec3d pos = Vec3d.ZERO;
    private static Vec3d prevPos = Vec3d.ZERO;
    private static float yaw;
    private static float pitch;
    private static float prevYaw;
    private static float prevPitch;
    /** 上一刻的玩家朝向，用于把鼠标增量转给元神并还原身体朝向。 */
    private static float playerYawBefore;
    private static float playerPitchBefore;
    /** 外放开始时的移动输入：之后每刻覆盖回去，让本体沿用原有轨迹（含重力）。 */
    private static Vec2f frozenMovement = Vec2f.ZERO;
    private static PlayerInput frozenInput = PlayerInput.DEFAULT;

    public static Vec2f getFrozenMovement() {
        return frozenMovement;
    }

    public static PlayerInput getFrozenInput() {
        return frozenInput;
    }

    public static boolean isActive() {
        return active;
    }

    public static Vec3d getPos() {
        return pos;
    }

    public static float getYaw() {
        return yaw;
    }

    public static float getPitch() {
        return pitch;
    }

    /** 渲染用位置：在上一刻与当前之间插值，避免 20 次/秒的跳变。 */
    public static Vec3d getRenderPos(float tickProgress) {
        return prevPos.lerp(pos, tickProgress);
    }

    /** 渲染用朝向：偏航按最短弧插值。 */
    public static float getRenderYaw(float tickProgress) {
        return prevYaw + MathHelper.wrapDegrees(yaw - prevYaw) * tickProgress;
    }

    public static float getRenderPitch(float tickProgress) {
        return MathHelper.lerp(tickProgress, prevPitch, pitch);
    }

    /** 开/关外放。开的时候以玩家眼睛位置与朝向作为起点。 */
    public static void toggle(MinecraftClient client) {
        if (client.player == null) {
            return;
        }
        if (active) {
            stop();
            return;
        }
        active = true;
        pos = client.player.getEyePos();
        prevPos = pos;
        yaw = client.player.getYaw();
        pitch = client.player.getPitch();
        prevYaw = yaw;
        prevPitch = pitch;
        playerYawBefore = client.player.getYaw();
        playerPitchBefore = client.player.getPitch();

        // 记下当前的移动输入：外放期间每刻覆盖回去，本体就会沿原有轨迹继续走/继续下落。
        // 跳跃不延续（否则会变成原地连跳），其余（前后左右、潜行、疾跑）保持。
        frozenMovement = client.player.input.getMovementInput();
        PlayerInput current = client.player.input.playerInput;
        frozenInput = new PlayerInput(current.forward(), current.backward(), current.left(), current.right(),
                false, current.sneak(), current.sprint());
    }

    public static void stop() {
        active = false;
    }

    /** 每客户端刻调用：接鼠标、按 WASD/空格/Shift 移动，并执行范围限制与穿墙规则。 */
    public static void tick(MinecraftClient client) {
        if (!active || client.player == null || client.world == null) {
            return;
        }
        prevPos = pos;
        prevYaw = yaw;
        prevPitch = pitch;

        // 1) 鼠标增量 → 元神朝向；同时把玩家朝向还原（身体不转头、不发朝向包）
        float deltaYaw = MathHelper.wrapDegrees(client.player.getYaw() - playerYawBefore);
        float deltaPitch = client.player.getPitch() - playerPitchBefore;
        if (deltaYaw != 0.0F || deltaPitch != 0.0F) {
            yaw += deltaYaw;
            pitch = MathHelper.clamp(pitch + deltaPitch, -90.0F, 90.0F);
        }
        client.player.setYaw(playerYawBefore);
        client.player.setPitch(playerPitchBefore);

        // 2) 输入：WASD 水平移动，空格上升、Shift 下降（与旁观一致）
        double forward = (pressed(client.options.forwardKey) ? 1 : 0) - (pressed(client.options.backKey) ? 1 : 0);
        double strafe = (pressed(client.options.rightKey) ? 1 : 0) - (pressed(client.options.leftKey) ? 1 : 0);
        double up = (pressed(client.options.jumpKey) ? 1 : 0) - (pressed(client.options.sneakKey) ? 1 : 0);
        boolean moving = forward != 0.0 || strafe != 0.0 || up != 0.0;

        if (moving) {
            double speed = SPEED * (pressed(client.options.sprintKey) ? SPRINT_MULTIPLIER : 1.0);
            double yawRad = Math.toRadians(yaw);
            Vec3d front = new Vec3d(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
            // 右方向：面向 +Z（偏航 0）时右手边是 -X，所以这里两个分量都取负
            Vec3d right = new Vec3d(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
            Vec3d direction = front.multiply(forward)
                    .add(right.multiply(strafe))
                    .add(0.0, up, 0.0);
            if (direction.lengthSquared() > 1.0E-6) {
                pos = move(client.world, pos, direction.normalize().multiply(speed));
            }
        }

        // 3) 活动范围：不能超出本体当前的神识半径
        pos = clampToSenseRange(client, pos);
    }

    /** 把元神拉回"以本体为中心、半径 = 当前神识范围"的球内。 */
    private static Vec3d clampToSenseRange(MinecraftClient client, Vec3d point) {
        double range = com.qingning.aura_recovery.cultivation.CultivationData
                .stage(client.player).shenShiRange();
        Vec3d body = client.player.getEyePos();
        if (range <= 0.0) {
            return body;
        }
        Vec3d offset = point.subtract(body);
        double distance = offset.length();
        if (distance <= range || distance < 1.0E-6) {
            return point;
        }
        return body.add(offset.multiply(range / distance));
    }

    /**
     * 目标位置可通行就正常前进；被挡住时沿方向最多找 {@link #MAX_PENETRATION} 格，
     * 找到空位就穿过去，否则原地不动。
     */
    private static Vec3d move(World world, Vec3d from, Vec3d delta) {
        Vec3d to = from.add(delta);
        if (passable(world, to)) {
            return to;
        }
        Vec3d unit = delta.normalize();
        for (double d = STEP; d <= MAX_PENETRATION; d += STEP) {
            Vec3d candidate = to.add(unit.multiply(d));
            if (passable(world, candidate)) {
                return candidate;
            }
        }
        return from;
    }

    /** 可通行 = 该位置的方块不阻挡移动（空气、草、水等都能穿过）。 */
    public static boolean passable(World world, Vec3d point) {
        return !world.getBlockState(BlockPos.ofFloored(point)).blocksMovement();
    }

    private static boolean pressed(KeyBinding binding) {
        return binding.isPressed();
    }
}
