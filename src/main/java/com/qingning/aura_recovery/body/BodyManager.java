package com.qingning.aura_recovery.body;

import com.qingning.aura_recovery.block.custom.AntiqueScreenBlock;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 体修大道核心系统：
 * <ul>
 *   <li>空手重拳：体修加成严格作用于空手近战（不溢出到飞剑/法宝/远程技能），自带破甲与战意血气积累；</li>
 *   <li>开山拳：筋骨齐鸣境起，空手潜行右键挥出拳风震碎前方大片岩层与矿脉，肉身越强破坏范围越大；</li>
 *   <li>崩山震地击：空手蓄满 100 血气按 [G] 释放范围震地冲击波 + 金刚霸体；</li>
 *   <li>极端环境抗压淬体：深水、炎热岩浆旁、雷雨露天、极寒高巅历练持续淬炼肉身；</li>
 *   <li>肉身被动：水下闭气、低血气血沸腾、抗火抗岩浆、渡劫肉身硬扛。</li>
 * </ul>
 */
public final class BodyManager {

    private static final ThreadLocal<Boolean> IN_BODY_BONUS = ThreadLocal.withInitial(() -> false);
    private static final Map<UUID, Long> LAST_COMBAT_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_GRIT_XP_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_SURGE_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SHATTER_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private BodyManager() {
    }

    public static void clear() {
        LAST_COMBAT_TICK.clear();
        LAST_GRIT_XP_TICK.clear();
        LAST_SURGE_TICK.clear();
        SHATTER_COOLDOWN_UNTIL.clear();
    }

    public static void onPlayerDisconnect(UUID playerId) {
        LAST_COMBAT_TICK.remove(playerId);
        LAST_GRIT_XP_TICK.remove(playerId);
        LAST_SURGE_TICK.remove(playerId);
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTicks();
        if (now % 200L == 0L && !SHATTER_COOLDOWN_UNTIL.isEmpty()) {
            SHATTER_COOLDOWN_UNTIL.entrySet().removeIf(e -> now >= e.getValue());
        }
        if (now % 20 != 0) {
            return;
        }
        boolean doEnvCheck = (now % 40 == 0);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            // 1. 药浴余韵倒计时
            int afterglow = BodyData.bathAfterglowTicks(player);
            if (afterglow > 0) {
                BodyData.setBathAfterglowTicks(player, Math.max(0, afterglow - 20));
            }

            // 2. 血气脱战衰减（脱战 8 秒后每秒 -5）
            int bloodQi = BodyData.bloodQi(player);
            if (bloodQi > 0 && now - LAST_COMBAT_TICK.getOrDefault(player.getUuid(), 0L) > 160L) {
                BodyData.setBloodQi(player, Math.max(0, bloodQi - 5));
            }

            BodyRealm realm = BodyData.realm(player);
            // 3. 肉身被动效果
            if (realm.ordinal() >= BodyRealm.IRON_SKIN.ordinal() && player.isSubmergedInWater()) {
                int air = player.getAir();
                if (air < player.getMaxAir()) {
                    player.setAir(Math.min(player.getMaxAir(), air + 12));
                }
            }
            if (realm.ordinal() >= BodyRealm.INDESTRUCTIBLE.ordinal() && (player.isOnFire() || player.isInLava())) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 80, 0, true, false));
            }
            if (realm.ordinal() >= BodyRealm.MARROW_WASH.ordinal()
                    && player.getHealth() <= player.getMaxHealth() * 0.30F) {
                long lastSurge = LAST_SURGE_TICK.getOrDefault(player.getUuid(), -2000L);
                if (now - lastSurge >= 900L) { // 45 秒冷却
                    LAST_SURGE_TICK.put(player.getUuid(), now);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 120, 1));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120, 1));
                    ServerWorld sw = player.getEntityWorld();
                    sw.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.5, player.getZ(), 1, 0, 0, 0, 0);
                    sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.PLAYERS, 0.7F, 0.85F);
                    player.sendMessage(Text.translatable("body.aura_recovery.blood_surge").withColor(0xFFFF7A5A), true);
                }
            }

            // 4. 极端环境抗压淬体（每 2 秒检测一次）
            if (doEnvCheck && !player.isCreative()) {
                tickEnvironmentalTempering(player);
            }
        }
    }

    private static void tickEnvironmentalTempering(ServerPlayerEntity player) {
        ServerWorld sw = player.getEntityWorld();
        BlockPos pos = player.getBlockPos();
        boolean extreme = false;
        if (player.isSubmergedInWater()) {
            extreme = true;
        } else if (sw.isThundering() && sw.isSkyVisible(pos)) {
            extreme = true;
        } else if (player.getY() >= 135.0) {
            extreme = true;
        } else if (player.isOnFire() || isNearHeatSource(sw, pos)) {
            extreme = true;
        }

        if (!extreme) {
            return;
        }
        BodyRealm promoted = BodyData.addBodyXp(player, 2);
        CultivationData.setPhysique(player, CultivationData.physique(player) + (BodyData.hasBathAfterglow(player) ? 0.5 : 0.25));
        sw.spawnParticles(new SpiritAuraParticleEffect(0xFF9B58),
                player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.35, 0.45, 0.35, 0.02);
        if (promoted != null) {
            announceBreakthrough(player, promoted);
        }
    }

    private static boolean isNearHeatSource(ServerWorld sw, BlockPos origin) {
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz += 2) {
                    BlockState st = sw.getBlockState(origin.add(dx, dy, dz));
                    if (st.isOf(Blocks.LAVA) || st.isOf(Blocks.MAGMA_BLOCK) || st.isOf(Blocks.FIRE)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** 仅当玩家空手近战命中时触发体修重拳、破甲与血气积累。 */
    public static void onBareHandHit(ServerPlayerEntity player, LivingEntity target) {
        if (IN_BODY_BONUS.get() || target == player || !player.getMainHandStack().isEmpty()) {
            return;
        }
        ServerWorld sw = player.getEntityWorld();
        LAST_COMBAT_TICK.put(player.getUuid(), (long) sw.getServer().getTicks());

        int xpGain = target.getMaxHealth() >= 40.0F ? 10 : (target instanceof HostileEntity ? 4 : 2);
        BodyRealm promoted = BodyData.addBodyXp(player, xpGain);
        if (promoted != null) {
            announceBreakthrough(player, promoted);
        }

        int prevQi = BodyData.bloodQi(player);
        int nextQi = Math.min(100, prevQi + 15);
        BodyData.setBloodQi(player, nextQi);
        if (prevQi < 100 && nextQi == 100) {
            sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_IRON_GOLEM_HURT, SoundCategory.PLAYERS, 0.65F, 1.35F);
            player.sendMessage(Text.translatable("body.aura_recovery.blood_qi_full").withColor(0xFFFFA858), true);
        }

        BodyRealm realm = BodyData.realm(player);
        if (realm == BodyRealm.MORTAL) {
            return;
        }

        IN_BODY_BONUS.set(true);
        try {
            float fistBonus = realm.bareHandBonus();
            float armorPierce = target.getArmor() * 0.22F;
            target.damage(sw, sw.getDamageSources().playerAttack(player), fistBonus);
            if (armorPierce > 0.5F) {
                target.damage(sw, sw.getDamageSources().magic(), armorPierce);
            }
            target.takeKnockback(0.35 + realm.ordinal() * 0.1, player.getX() - target.getX(), player.getZ() - target.getZ());
            sw.spawnParticles(new SpiritAuraParticleEffect(realm.rgb()),
                    target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.3, 0.3, 0.3, 0.04);
        } finally {
            IN_BODY_BONUS.set(false);
        }
    }

    /** 承伤淬体：挨打也能积累少量血气与肉身淬炼度（2 秒内置冷却防刷）。 */
    public static void onPlayerDamaged(ServerPlayerEntity player, DamageSource source, float damageTaken) {
        if (damageTaken < 1.0F || player.isCreative()) {
            return;
        }
        ServerWorld sw = player.getEntityWorld();
        long now = sw.getServer().getTicks();
        LAST_COMBAT_TICK.put(player.getUuid(), now);

        int prev = BodyData.bloodQi(player);
        BodyData.setBloodQi(player, Math.min(100, prev + 10));

        long lastGrit = LAST_GRIT_XP_TICK.getOrDefault(player.getUuid(), -100L);
        if (now - lastGrit >= 40L) {
            LAST_GRIT_XP_TICK.put(player.getUuid(), now);
            BodyRealm promoted = BodyData.addBodyXp(player, 2);
            if (promoted != null) {
                announceBreakthrough(player, promoted);
            }
        }
    }

    /** 空手满血气按 [G] 释放「崩山震地击 + 金刚霸体」。 */
    public static boolean tryUnleashBloodQi(ServerPlayerEntity player) {
        if (!player.getMainHandStack().isEmpty()) {
            return false;
        }
        BodyRealm realm = BodyData.realm(player);
        int bloodQi = BodyData.bloodQi(player);
        if (bloodQi < 100 && !(player.isCreative() && realm != BodyRealm.MORTAL)) {
            return false;
        }

        BodyData.setBloodQi(player, 0);
        ServerWorld sw = player.getEntityWorld();
        double radius = 5.5 + realm.ordinal() * 0.4;
        float dmg = 10.0F + realm.ordinal() * 4.0F;

        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.2, player.getZ(), 1, 0, 0, 0, 0);
        for (int i = 0; i < 32; i++) {
            double a = (Math.PI * 2.0 * i) / 32.0;
            sw.spawnParticles(new SpiritAuraParticleEffect(realm.rgb()),
                    player.getX() + Math.cos(a) * radius * 0.75, player.getY() + 0.45, player.getZ() + Math.sin(a) * radius * 0.75,
                    2, 0.12, 0.2, 0.12, 0.04);
        }

        IN_BODY_BONUS.set(true);
        try {
            Box box = player.getBoundingBox().expand(radius, 3.0, radius);
            for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
                if (e.squaredDistanceTo(player) > radius * radius) {
                    continue;
                }
                e.damage(sw, sw.getDamageSources().playerAttack(player), dmg);
                e.takeKnockback(1.1, player.getX() - e.getX(), player.getZ() - e.getZ());
                e.addVelocity(0.0, 0.45, 0.0);
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
            }
        } finally {
            IN_BODY_BONUS.set(false);
        }

        // 金刚霸体护身
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 1));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 120, 1));
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.75F, 0.85F);
        player.sendMessage(Text.translatable("body.aura_recovery.quake_unleash").withColor(realm.color()), true);
        return true;
    }

    /**
     * 开山拳：空手潜行右键挥拳震碎前方方块（肉身越强破坏范围越大）。
     * 仅破坏非方块实体且硬度合法的普通方块，避免误毁容器或基岩。
     */
    public static boolean tryCastMountainShatterFist(ServerPlayerEntity player) {
        if (!player.getMainHandStack().isEmpty() || !player.isSneaking()) {
            return false;
        }
        BodyRealm realm = BodyData.realm(player);
        int tier = realm.shatterTier();
        if (tier <= 0) {
            return false;
        }

        ServerWorld sw = player.getEntityWorld();
        long now = sw.getServer().getTicks();
        long readyAt = SHATTER_COOLDOWN_UNTIL.getOrDefault(player.getUuid(), 0L);
        if (!player.isCreative() && now < readyAt) {
            return false;
        }

        // 按肉身档位决定拳风破坏尺寸（横向半宽、高度范围、纵深）
        int halfW = switch (tier) {
            case 1 -> 0;      // 1×2×2
            case 2, 3 -> 1;   // 3×3×2 / 3×3×4
            default -> 2;     // 5×5×5
        };
        int depth = switch (tier) {
            case 1, 2 -> 2;
            case 3 -> 4;
            default -> 5;
        };
        int minDy = tier == 1 ? 0 : (tier >= 4 ? -1 : -1);
        int maxDy = tier == 1 ? 1 : (tier >= 4 ? 3 : 1);

        Vec3d look = player.getRotationVec(1.0F).normalize();
        Direction facing = Direction.getFacing(look.x, look.y, look.z);
        BlockPos start = player.getBlockPos().up();

        // 计算与朝向垂直的两个正交轴
        Direction rightDir = (facing == Direction.UP || facing == Direction.DOWN)
                ? player.getHorizontalFacing().rotateYClockwise()
                : facing.rotateYClockwise();
        Direction upDir = (facing == Direction.UP || facing == Direction.DOWN)
                ? player.getHorizontalFacing()
                : Direction.UP;

        int broken = 0;
        for (int d = 1; d <= depth; d++) {
            for (int w = -halfW; w <= halfW; w++) {
                for (int h = minDy; h <= maxDy; h++) {
                    BlockPos bp = start.offset(facing, d).offset(rightDir, w).offset(upDir, h);
                    BlockState st = sw.getBlockState(bp);
                    if (st.isAir() || st.getHardness(sw, bp) < 0.0F || st.getHardness(sw, bp) > 50.0F) {
                        continue;
                    }
                    if (sw.getBlockEntity(bp) != null || st.hasBlockEntity() || isProtectedMultiBlock(st)) {
                        continue; // 保护箱子/炉子/浴桶/屏风/门床等方块实体与多方块结构，防止半拆残留
                    }
                    if (sw.breakBlock(bp, true, player)) {
                        broken++;
                    }
                }
            }
        }

        if (broken <= 0) {
            return false;
        }

        SHATTER_COOLDOWN_UNTIL.put(player.getUuid(), now + 45L);
        if (!player.isCreative()) {
            player.addExhaustion(1.8F);
        }

        Vec3d fxPos = player.getEyePos().add(look.multiply(2.0));
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, fxPos.x, fxPos.y, fxPos.z, 1, 0, 0, 0, 0);
        sw.spawnParticles(new SpiritAuraParticleEffect(realm.rgb()),
                fxPos.x, fxPos.y, fxPos.z, 18, 0.5, 0.5, 0.5, 0.06);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.65F, 1.1F);
        player.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);

        BodyRealm promoted = BodyData.addBodyXp(player, Math.min(8, 1 + broken / 4));
        if (promoted != null) {
            announceBreakthrough(player, promoted);
        }
        player.sendMessage(Text.translatable("body.aura_recovery.shatter_fist", broken).withColor(realm.color()), true);
        return true;
    }

    private static boolean isProtectedMultiBlock(BlockState st) {
        var block = st.getBlock();
        return block instanceof BlockWithEntity
                || block instanceof AntiqueScreenBlock
                || block instanceof DoorBlock
                || block instanceof BedBlock
                || st.contains(Properties.DOUBLE_BLOCK_HALF);
    }

    public static void announceBreakthrough(ServerPlayerEntity player, BodyRealm realm) {
        Text name = Text.translatable(realm.translationKey()).withColor(realm.color());
        com.qingning.aura_recovery.network.XianxiaBannerPayload.send(
                player,
                Text.translatable("body.aura_recovery.breakthrough.title", name),
                Text.translatable(realm.descKey()),
                realm.color(),
                80
        );
        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.95F, 1.15F);
        player.sendMessage(Text.translatable("body.aura_recovery.breakthrough.chat", name), false);
    }
}
