package com.qingning.aura_recovery.registry;

import net.minecraft.entity.attribute.ClampedEntityAttribute;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

public class AuraRecoveryAttributes {
    /**
     * 境界（修仙体系的"修为值"总进度）：0 = 凡人，越大越高。
     *
     * <p>取值范围必须放得下整条境界线：炼气十层 ≈ 673，筑基 600，大乘入口 120 万，
     * 所以上限给到 200 万。<b>如果卡在 100，除炼体外所有境界都到不了。</b>
     *
     * <p>炼体阶段的上限（= 炼气门槛的 133% = 133）不由这里限制，而是由
     * {@code CultivationProgression.clampRealmValue} 在写值时夹紧 —— 这样破境后同一属性还能继续涨。
     *
     * <p>翻译键用原版约定 {@code attribute.name.<...>}，必须与语言文件里的键一致。
     */
    public static final RegistryEntry<EntityAttribute> REALM = Registry.registerReference(
            Registries.ATTRIBUTE,
            Identifier.of("aura_recovery", "realm"),
            new ClampedEntityAttribute("attribute.name.aura_recovery.realm", 0.0, 0.0, 2_000_000.0)
                    .setTracked(true)
                    .setCategory(EntityAttribute.Category.NEUTRAL));

    public static void register() {
    }
}
