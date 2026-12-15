package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SubRealm;
import com.qingning.aura_recovery.cultivation.CultivationStats;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritRootGrade;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 通用灵石物品（同时向下兼容旧版五行单属性灵石）：
 * <ul>
 *   <li>三维度驱动：<b>大小规格（碎晶 / 灵石 / 棱灵石）× 品阶（凡→先天）× 五行元素量（可无属性、单属性或多属性混元）</b>；</li>
 *   <li>外观由元素量实时加权调色（layer0 tint）+ 品阶光晕（layer1）+ 规格造型共同呈现；</li>
 *   <li>长按右键可引导灵石浮至眼前旋转缩小，吸收倍率由大小、品阶与灵根契合度共同决定。</li>
 * </ul>
 */
public class SpiritStoneItem extends Item {

    /** 常规灵石的基础吸收时间（tick，40 = 2.0 秒）。 */
    public static final int USE_DURATION_TICKS = 40;

    /** 每颗常规凡品灵石的基础修为增量。 */
    public static final double REALM_GAIN = 10.0;

    /** 每颗常规凡品灵石的基础灵气增量。 */
    public static final double QI_GAIN = 25.0;

    private final @Nullable SpiritElement defaultElement;

    public SpiritStoneItem(Settings settings, @Nullable SpiritElement defaultElement) {
        super(settings);
        this.defaultElement = defaultElement;
    }

    public @Nullable SpiritElement element() {
        return this.defaultElement;
    }

    public int particleColor() {
        return this.defaultElement != null ? this.defaultElement.color() : SpiritStoneData.PURE_COLOR;
    }

    public static SpiritStoneData getData(ItemStack stack) {
        SpiritStoneData stored = stack.get(ModDataComponents.SPIRIT_STONE_DATA);
        if (stored != null) {
            return stored;
        }
        if (stack.getItem() instanceof SpiritStoneItem s && s.defaultElement != null) {
            return SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.MORTAL, s.defaultElement, 100);
        }
        return SpiritStoneData.PURE_DEFAULT;
    }

    /**
     * 构造一块带完整三维度数据、动态元素混色（tint 0）与规格品阶模型的通用灵石。
     */
    public static ItemStack createStack(SpiritStoneData data, int count) {
        ItemStack stack = new ItemStack(ModItems.SPIRIT_STONE, count);
        stack.set(ModDataComponents.SPIRIT_STONE_DATA, data);
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) data.grade().ordinal()),
                List.of(),
                List.of(data.modelVariantKey()),
                List.of(data.blendColor())
        ));
        return stack;
    }

    @Override
    public Text getName(ItemStack stack) {
        if (this.defaultElement != null && !stack.contains(ModDataComponents.SPIRIT_STONE_DATA)) {
            return super.getName(stack);
        }
        return Text.translatable(getData(stack).size().translationKey());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).grade().hasGlint() || super.hasGlint(stack);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        SpiritStoneData data = getData(stack);
        textConsumer.accept(Text.translatable(
                "tooltip.aura_recovery.spirit_stone.size_grade",
                Text.translatable(data.size().translationKey()),
                fmt(data.size().multiplier()),
                Text.translatable(data.grade().translationKey()),
                fmt(data.grade().potencyMultiplier())
        ).withColor(data.grade().color()));

        if (data.isPure()) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_stone.pure_desc")
                    .withColor(0xFFC8F0EA));
        } else {
            MutableText line = Text.translatable("tooltip.aura_recovery.spirit_stone.elements_prefix")
                    .withColor(0xFFB5C4C8);
            boolean first = true;
            for (SpiritElement el : SpiritElement.values()) {
                int amt = data.amountOf(el);
                if (amt > 0) {
                    if (!first) {
                        line.append(Text.literal(" · ").withColor(0xFF7B8A90));
                    }
                    line.append(Text.literal(el.glyph() + " " + amt).withColor(0xFF000000 | el.color()));
                    first = false;
                }
            }
            textConsumer.accept(line);
        }
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return getData(stack).size().useDurationTicks();
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        // 交由 HeldItemRendererMixin 绘制专属“浮至中央 -> 旋转缩小 -> 吸入体内”动画
        return UseAction.NONE;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (isAtStageCapAndFullQi(user)) {
            if (!world.isClient()) {
                user.sendMessage(Text.translatable("cultivation.spirit_stone.full"), true);
            }
            return ActionResult.FAIL;
        }
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        SpiritStoneData data = getData(stack);
        int maxTicks = Math.max(1, data.size().useDurationTicks());
        int elapsed = maxTicks - remainingUseTicks;
        float progress = MathHelper.clamp((float) elapsed / (float) maxTicks, 0.0F, 1.0F);

        if (world.isClient()) {
            spawnChannelParticles(world, user, progress, data.blendColor());
        } else if (elapsed > 0 && elapsed % 8 == 0) {
            float pitch = 0.85F + progress * 0.75F;
            world.playSound(null, user.getX(), user.getY() + 1.2, user.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.45F, pitch);
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!(user instanceof ServerPlayerEntity player)) {
            return stack;
        }

        SpiritStoneData data = getData(stack);
        CultivationStage stage = CultivationData.stage(player);
        int roots = CultivationData.ensureSpiritRoots(player);
        SpiritRootGrade rootGrade = CultivationData.spiritRootGrade(player);

        double resonance = data.resonanceMultiplier(roots, rootGrade);
        boolean matched = resonance > 1.05;
        double stoneTotalMult = data.totalAbsorptionMultiplier(roots, rootGrade);
        double rootEffMult = rootGrade.efficiencyMultiplier();
        double qiRootMult = SpiritElement.stoneQiRootMultiplier(roots);

        SubRealm subRealm = CultivationData.subRealm(player);
        double beforeRealm = CultivationStats.realmOf(player);
        double afterRealm = CultivationProgression.clampRealmValue(stage, subRealm, beforeRealm + REALM_GAIN * stoneTotalMult * rootEffMult);
        double gainedRealm = Math.max(0.0, afterRealm - beforeRealm);

        EntityAttributeInstance realmAttr = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmAttr != null && gainedRealm > 0.0) {
            realmAttr.setBaseValue(afterRealm);
        }

        double gainedQi = 0.0;
        if (stage != CultivationStage.MORTAL) {
            double maxQi = CultivationProgression.maxQi(stage, subRealm, roots);
            double beforeQi = CultivationData.qi(player);
            double qiAmount = QI_GAIN * stoneTotalMult * rootEffMult * qiRootMult;
            double afterQi = Math.min(maxQi, beforeQi + qiAmount);
            gainedQi = Math.max(0.0, afterQi - beforeQi);
            if (gainedQi > 0.0) {
                CultivationData.setQi(player, afterQi);
            }
        }

        if (gainedRealm <= 0.0 && gainedQi <= 0.0) {
            player.sendMessage(Text.translatable("cultivation.spirit_stone.full"), true);
            return stack;
        }

        CultivationStats.apply(player);
        stack.decrementUnlessCreative(1, player);
        WorldAuraManager.addWorldDensity(player.getEntityWorld().getServer(), 0.005 * data.size().multiplier());

        ServerWorld serverWorld = player.getEntityWorld();
        serverWorld.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.7F, matched ? 1.55F : 1.35F);
        serverWorld.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, matched ? 1.85F : 1.65F);

        SpiritAuraParticleEffect effect = new SpiritAuraParticleEffect(data.blendColor());
        Vec3d center = player.getEyePos().add(0.0, -0.35, 0.0);
        int burstCount = (matched ? 24 : 16) + data.grade().ordinal() * 4;
        for (int i = 0; i < burstCount; i++) {
            double angle = (MathHelper.TAU / burstCount) * i;
            double radius = 0.45 + world.random.nextDouble() * 0.25;
            double px = center.x + Math.cos(angle) * radius;
            double py = center.y + (world.random.nextDouble() - 0.5) * 0.6;
            double pz = center.z + Math.sin(angle) * radius;
            serverWorld.spawnParticles(effect, px, py, pz, 1, 0.06, 0.08, 0.06, 0.02);
        }

        if (gainedQi > 0.0) {
            String key = matched ? "cultivation.spirit_stone.absorbed_matched_with_qi" : "cultivation.spirit_stone.absorbed_with_qi";
            player.sendMessage(Text.translatable(key, fmt(gainedRealm), fmt(gainedQi)), true);
        } else {
            String key = matched ? "cultivation.spirit_stone.absorbed_matched" : "cultivation.spirit_stone.absorbed";
            player.sendMessage(Text.translatable(key, fmt(gainedRealm)), true);
        }
        return stack;
    }

    private void spawnChannelParticles(World world, LivingEntity user, float progress, int color) {
        Vec3d eye = user.getEyePos();
        Vec3d look = user.getRotationVec(1.0F).normalize();
        double dist = MathHelper.lerp(progress * progress, 0.90, 0.35);
        Vec3d stonePos = eye.add(look.multiply(dist)).add(0.0, -0.10 - progress * 0.12, 0.0);

        Vec3d upRef = Math.abs(look.y) > 0.95 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
        Vec3d right = look.crossProduct(upRef).normalize();
        Vec3d up = right.crossProduct(look).normalize();

        SpiritAuraParticleEffect effect = new SpiritAuraParticleEffect(color);
        Vec3d absorbTarget = eye.add(0.0, -0.28, 0.0);

        int count = progress > 0.6F ? 3 : 2;
        for (int i = 0; i < count; i++) {
            double angle = world.random.nextDouble() * MathHelper.TAU;
            double orbitRadius = MathHelper.lerp(progress, 0.34, 0.14) * (0.7 + world.random.nextDouble() * 0.5);
            Vec3d offset = right.multiply(Math.cos(angle) * orbitRadius)
                    .add(up.multiply(Math.sin(angle) * orbitRadius));
            Vec3d spawnPos = stonePos.add(offset);

            Vec3d tangent = right.multiply(-Math.sin(angle)).add(up.multiply(Math.cos(angle))).multiply(0.025);
            Vec3d toPlayer = absorbTarget.subtract(spawnPos).normalize().multiply(0.055 + progress * 0.055);
            Vec3d vel = tangent.add(toPlayer);

            world.addParticleClient(effect, spawnPos.x, spawnPos.y, spawnPos.z, vel.x, vel.y, vel.z);
        }
    }

    private static boolean isAtStageCapAndFullQi(PlayerEntity player) {
        CultivationStage stage = CultivationData.stage(player);
        SubRealm subRealm = CultivationData.subRealm(player);
        double realm = CultivationStats.realmOf(player);
        if (realm < CultivationProgression.subRealmCap(stage, subRealm) - 1e-6) {
            return false;
        }
        if (stage == CultivationStage.MORTAL) {
            return true;
        }
        return CultivationData.qi(player) >= CultivationProgression.maxQi(stage, subRealm, CultivationData.spiritRoots(player)) - 1e-6;
    }

    private static String fmt(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
