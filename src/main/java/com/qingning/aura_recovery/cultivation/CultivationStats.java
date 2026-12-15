package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * 把"修为值 + 境界"映射成玩家属性（体质提升）。
 *
 * <p>平衡规则（对应需求）：
 * <ol>
 *   <li>炼体阶段：修为越高，肉体越强，各项<b>封顶</b>（不会到无敌）；</li>
 *   <li>炼气阶段：修为继续提供体质加成，但<b>体质类加成最多只有炼体所提供加成的 50%</b>
 *       （{@link CultivationProgression#QI_BODY_BONUS_RATIO}），并且随层数从 0 涨到 50%；</li>
 *   <li>炼气/筑基的其余收益走"非体质"通道（灵气上限、护体吸收等）。</li>
 * </ol>
 */
public final class CultivationStats {

    private CultivationStats() {
    }

    // ---- 炼体满修（修为 = 炼气门槛）时的体质加成上限 ----
    private static final double MAX_ARMOR = 10.0;
    private static final double MAX_ARMOR_TOUGHNESS = 8.0;
    private static final double MAX_HEALTH_BONUS = 20.0;          // 10 颗心
    private static final double MAX_ATTACK_BONUS = 6.0;
    private static final double MAX_KNOCKBACK_RESISTANCE = 0.25;  // 站得更稳
    private static final double MAX_SAFE_FALL_DISTANCE = 6.0;     // 抗坠落
    private static final double MAX_FALL_DAMAGE_REDUCTION = 0.40; // 坠落伤害最多减 40%
    private static final double MAX_MOVEMENT_SPEED_BONUS = 0.02;  // 相对 0.1 基础值是 +20%
    private static final double MAX_ABSORPTION = 4.0;             // 护体真气（吸收上限）

    private static final Identifier ARMOR_ID = id("body_armor");
    private static final Identifier ARMOR_TOUGHNESS_ID = id("body_armor_toughness");
    private static final Identifier MAX_HEALTH_ID = id("body_max_health");
    private static final Identifier ATTACK_ID = id("body_attack_damage");
    private static final Identifier KNOCKBACK_ID = id("body_knockback_resistance");
    private static final Identifier SAFE_FALL_ID = id("body_safe_fall_distance");
    private static final Identifier FALL_DAMAGE_ID = id("body_fall_damage_multiplier");
    private static final Identifier SPEED_ID = id("body_movement_speed");
    private static final Identifier ABSORPTION_ID = id("qi_max_absorption");

    // ---- 神识：筑基起步，视角与感知范围随境界扩大（有上限，避免变成"千里眼"）----
    /** 神识属性加成达到满值所需的 shenShiRange（元婴的 64）。 */
    private static final double SHEN_SHI_FULL_RANGE = 64.0;
    private static final double MAX_CAMERA_DISTANCE_BONUS = 6.0;      // 第三人称相机拉远
    private static final double MAX_BLOCK_RANGE_BONUS = 3.0;          // 方块交互距离
    private static final double MAX_ENTITY_RANGE_BONUS = 2.0;         // 实体交互距离
    private static final Identifier CAMERA_ID = id("shenshi_camera");
    private static final Identifier BLOCK_RANGE_ID = id("shenshi_block_range");
    private static final Identifier ENTITY_RANGE_ID = id("shenshi_entity_range");

    private static Identifier id(String path) {
        return Identifier.of(Aura_Recovery.MOD_ID, "cultivation/" + path);
    }

    /** 读取当前修为值。 */
    public static double realmOf(PlayerEntity player) {
        EntityAttributeInstance instance = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        return instance == null ? 0.0 : instance.getBaseValue();
    }

    /** 按当前境界与修为刷新玩家的属性加成。 */
    public static void apply(ServerPlayerEntity player) {
        double realm = realmOf(player);
        CultivationStage stage = CultivationData.stage(player);

        // 体质加成只由【体魄】决定（与修为/灵气分开）；满值 = BODY_FULL_PHYSIQUE
        double bodyProgress = CultivationProgression.physiqueProgress(CultivationData.physique(player));

        // 炼气及以上的额外体魄加成：按小境比例递增（前期 42% → 圆满 100%）
        double qiBodyRatio = 0.0;
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            SubRealm sub = CultivationData.subRealm(player);
            qiBodyRatio = CultivationProgression.QI_BODY_BONUS_RATIO * sub.qiCapacityRatio();
        }
        double totalRatio = bodyProgress + bodyProgress * qiBodyRatio;

        double basicBodyRes = CultivationData.mindTechniqueResonance(player, CultivationTechniques.BASIC_BODY_TEMPERING);

        set(player, EntityAttributes.ARMOR, ARMOR_ID, MAX_ARMOR * totalRatio);
        set(player, EntityAttributes.ARMOR_TOUGHNESS, ARMOR_TOUGHNESS_ID, MAX_ARMOR_TOUGHNESS * totalRatio);
        set(player, EntityAttributes.MAX_HEALTH, MAX_HEALTH_ID, MAX_HEALTH_BONUS * totalRatio + 2.0 * basicBodyRes);
        set(player, EntityAttributes.ATTACK_DAMAGE, ATTACK_ID, MAX_ATTACK_BONUS * totalRatio);
        set(player, EntityAttributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, MAX_KNOCKBACK_RESISTANCE * totalRatio + 0.08 * basicBodyRes);
        set(player, EntityAttributes.SAFE_FALL_DISTANCE, SAFE_FALL_ID, MAX_SAFE_FALL_DISTANCE * totalRatio);
        set(player, EntityAttributes.FALL_DAMAGE_MULTIPLIER, FALL_DAMAGE_ID, -MAX_FALL_DAMAGE_REDUCTION * totalRatio);
        set(player, EntityAttributes.MOVEMENT_SPEED, SPEED_ID, MAX_MOVEMENT_SPEED_BONUS * totalRatio);

        // 护体真气：炼气开始才有，属于"非体质"收益
        set(player, EntityAttributes.MAX_ABSORPTION, ABSORPTION_ID, MAX_ABSORPTION * qiBodyRatio);

        // ---- 神识（筑基起）：视角外扩 + 交互距离变远，随境界增长到上限 ----
        double shenShi = Math.min(1.0, stage.shenShiRange() / SHEN_SHI_FULL_RANGE);
        set(player, EntityAttributes.CAMERA_DISTANCE, CAMERA_ID, MAX_CAMERA_DISTANCE_BONUS * shenShi);
        set(player, EntityAttributes.BLOCK_INTERACTION_RANGE, BLOCK_RANGE_ID, MAX_BLOCK_RANGE_BONUS * shenShi);
        set(player, EntityAttributes.ENTITY_INTERACTION_RANGE, ENTITY_RANGE_ID, MAX_ENTITY_RANGE_BONUS * shenShi);
    }

    private static void set(ServerPlayerEntity player, RegistryEntry<EntityAttribute> attribute, Identifier id, double value) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance == null) {
            return;
        }
        EntityAttributeModifier existing = instance.getModifier(id);
        if (value == 0.0) {
            if (existing != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (existing != null && Math.abs(existing.value() - value) < 1e-6) {
            return;
        }
        if (existing != null) {
            instance.removeModifier(id);
        }
        instance.addPersistentModifier(new EntityAttributeModifier(id, value, EntityAttributeModifier.Operation.ADD_VALUE));
    }
}
