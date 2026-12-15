package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.network.SpawnVfxPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * 服务端一行代码触发 3D 仙侠特效的广播辅助工具。
 * 自动向同维度 {@value #DEFAULT_RANGE} 格内的所有玩家下发 {@link SpawnVfxPayload}。
 */
public final class VfxBroadcast {

    private static final double DEFAULT_RANGE = 72.0;

    private VfxBroadcast() {
    }

    public static void sendNear(ServerWorld world, double x, double y, double z, SpawnVfxPayload payload) {
        double maxSq = DEFAULT_RANGE * DEFAULT_RANGE;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(x, y, z) <= maxSq) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }

    /** 1a. 双螺旋盘旋上升流光绸带（风系借风扩散气旋等定点火柱/气旋）。extra=股数(1~3)。 */
    public static void ribbonHelix(ServerWorld world, double x, double y, double z,
                                   float radius, float height, int color, int durationTicks, int strands) {
        sendNear(world, x, y, z, new SpawnVfxPayload(
                SpawnVfxPayload.KIND_RIBBON_HELIX,
                x, y, z,
                radius, height, 0.0,
                color & 0xFFFFFF, radius, Math.max(6, durationTicks), -1, Math.clamp(strands, 1, 4)));
    }

    /** 1a-follow. 实体单例跟随空灵游丝（打坐周身游走细气缕，客户端按 entityId 严格去重续期）。 */
    public static void ribbonHelixFollow(ServerWorld world, Entity target,
                                         float radius, float height, int color, int durationTicks, int strands) {
        sendNear(world, target.getX(), target.getY(), target.getZ(), new SpawnVfxPayload(
                SpawnVfxPayload.KIND_RIBBON_HELIX,
                target.getX(), target.getY(), target.getZ(),
                radius, height, 0.0,
                color & 0xFFFFFF, radius, Math.max(8, durationTicks), target.getId(), Math.clamp(strands, 1, 2)));
    }

    /** 1b. 实体移动跟随流光绸带（御剑飞行流光带 / 枪突刺尾迹 / 身法残影）。 */
    public static void entityRibbon(ServerWorld world, Entity target, int color, float width, int durationTicks, int yOffsetMillis) {
        sendNear(world, target.getX(), target.getY(), target.getZ(), new SpawnVfxPayload(
                SpawnVfxPayload.KIND_RIBBON_ENTITY_TRAIL,
                target.getX(), target.getY(), target.getZ(),
                0.0, 0.0, 0.0,
                color & 0xFFFFFF, width, Math.max(8, durationTicks), target.getId(), yOffsetMillis));
    }

    /** 2. 分叉真雷电弧（渡劫天雷、劫云蓄力、感电闪电链、雷火超载）。extra=分叉数量(1..3)。 */
    public static void lightningArc(ServerWorld world, Vec3d start, Vec3d end,
                                    int color, float thickness, int durationTicks, int branches) {
        double mx = (start.x + end.x) * 0.5;
        double my = (start.y + end.y) * 0.5;
        double mz = (start.z + end.z) * 0.5;
        sendNear(world, mx, my, mz, new SpawnVfxPayload(
                SpawnVfxPayload.KIND_LIGHTNING_ARC,
                start.x, start.y, start.z,
                end.x, end.y, end.z,
                color & 0xFFFFFF, thickness, Math.max(4, durationTicks), -1, Math.clamp(branches, 0, 4)));
    }

    /** 3. 受击涟漪护体灵罩（仅在来袭方向半径 0.95 格处呈现球冠护盾光斑）。 */
    public static void rippleShield(ServerWorld world, Entity defender, Vec3d incomingDir,
                                    int color, float radius, int durationTicks) {
        Vec3d dir = incomingDir.lengthSquared() < 1e-6 ? defender.getRotationVector() : incomingDir.normalize();
        sendNear(world, defender.getX(), defender.getY() + defender.getHeight() * 0.55, defender.getZ(),
                new SpawnVfxPayload(
                        SpawnVfxPayload.KIND_RIPPLE_SHIELD,
                        defender.getX(), defender.getY() + defender.getHeight() * 0.55, defender.getZ(),
                        dir.x, dir.y, dir.z,
                        color & 0xFFFFFF, radius, Math.max(6, durationTicks), defender.getId(), 0));
    }

    /** 4a. 贴地旋转太极八卦莲台道纹环（打坐座下 / 破境法阵）。 */
    public static void groundBaguaRing(ServerWorld world, double x, double y, double z,
                                       int color, float radius, int durationTicks, int followEntityId) {
        sendNear(world, x, y, z, new SpawnVfxPayload(
                SpawnVfxPayload.KIND_GROUND_BAGUA_RING,
                x, y, z,
                0.0, 0.0, 0.0,
                color & 0xFFFFFF, radius, Math.max(8, durationTicks), followEntityId, 0));
    }

    /** 4b. 贴水扩散水墨涟漪环（踏水无痕疾行脚步波纹）。 */
    public static void waterRipple(ServerWorld world, double x, double y, double z,
                                   int color, float maxRadius, int durationTicks) {
        sendNear(world, x, y, z, new SpawnVfxPayload(
                SpawnVfxPayload.KIND_GROUND_WATER_RIPPLE,
                x, y, z,
                0.0, 0.0, 0.0,
                color & 0xFFFFFF, maxRadius, Math.max(8, durationTicks), -1, 0));
    }

    /** 5. 立体法术造物（冰锥 / 破土岩晶刺 / 半透明分化飞剑虚影），从 start 飞向或刺向 end。 */
    public static void spellConstruct(ServerWorld world, int constructType, Vec3d start, Vec3d end,
                                      int color, float scale, int durationTicks) {
        sendNear(world, start.x, start.y, start.z, new SpawnVfxPayload(
                SpawnVfxPayload.KIND_SPELL_CONSTRUCT,
                start.x, start.y, start.z,
                end.x, end.y, end.z,
                color & 0xFFFFFF, scale, Math.max(6, durationTicks), -1, constructType));
    }

    /**
     * 6. 近战贴身帧级挥斩弧光（{@code BladeSweepVfx}）：
     * 紧贴玩家中心与挥砍平面（yaw / pitch / roll）实时插值扫掠，彻底告别慢速悬浮纸片！
     */
    public static void bladeSweep(ServerWorld world, Entity wielder, byte style,
                                  float yawDeg, float pitchDeg, float rollDeg,
                                  float radius, int comboStage, float sweepSign,
                                  int color, float chordScale, int durationTicks) {
        sendNear(world, wielder.getX(), wielder.getY() + 1.0, wielder.getZ(), new SpawnVfxPayload(
                SpawnVfxPayload.KIND_BLADE_SWEEP,
                yawDeg, pitchDeg, rollDeg,
                radius, comboStage, sweepSign,
                color & 0xFFFFFF, chordScale, Math.max(5, durationTicks), wielder.getId(), style));
    }
}
