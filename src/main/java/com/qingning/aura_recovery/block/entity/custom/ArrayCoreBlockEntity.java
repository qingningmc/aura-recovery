package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.ArrayCoreBlock;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.formation.FormationAnalyzer;
import com.qingning.aura_recovery.formation.FormationType;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 阵眼阵盘方块实体：
 * <ul>
 *   <li>仅在点击起阵时运行一次 {@link FormationAnalyzer#analyze}，运转期零拓扑扫描，保住 20 TPS；</li>
 *   <li>灵气消耗随阵域面积增长（面积越大越费灵石），有效平衡超大阵法；</li>
 *   <li>任一关联阵纹方块被破坏时立刻回调 {@link #onInkBroken} 破阵停转。</li>
 * </ul>
 */
public class ArrayCoreBlockEntity extends BlockEntity {

    public static final int MAX_ENERGY = 6000;
    public static final int ENERGY_PER_STONE = 600;

    private boolean active = false;
    private FormationType formationType = FormationType.QI_GATHERING;
    private PillGrade grade = PillGrade.MORTAL;
    private String dominantElementId = "";
    private int radius = 3;
    private int enclosedBlocks = 9;
    private int energy = 0;
    private int tickCounter = 0;
    private @Nullable BlockPos leakHintPos = null;
    private int leakHintTicks = 0;
    private final List<BlockPos> linkedInks = new ArrayList<>();

    public ArrayCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARRAY_CORE, pos, state);
    }

    public boolean isActive() {
        return this.active;
    }

    public int getEnergy() {
        return this.energy;
    }

    public boolean addEnergy(int amount) {
        if (this.energy >= MAX_ENERGY) {
            return false;
        }
        this.energy = Math.min(MAX_ENERGY, this.energy + amount);
        markDirty();
        return true;
    }

    public void toggleActivation(ServerWorld world, ServerPlayerEntity player) {
        if (this.active) {
            deactivate(world, true);
            player.sendMessage(Text.translatable("formation.aura_recovery.deactivated"), true);
            return;
        }

        if (this.energy <= 0 && !player.isCreative()) {
            player.sendMessage(Text.translatable("formation.aura_recovery.need_energy"), true);
            return;
        }
        if (player.isCreative() && this.energy < ENERGY_PER_STONE) {
            this.energy = MAX_ENERGY;
        }

        FormationAnalyzer.Result res = FormationAnalyzer.analyze(world, this.pos, player);
        if (!res.valid()) {
            BlockPos leak = res.leakPos() != null ? res.leakPos() : this.pos;
            this.leakHintPos = leak;
            this.leakHintTicks = 60; // 持续 3 秒竖起醒目赤红灵气外泄光柱！
            spawnLeakBeacon(world, leak);
            world.playSound(null, this.pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.7F, 0.85F);
            player.sendMessage(Text.translatable("formation.aura_recovery.unclosed"), true);
            return;
        }
        this.leakHintTicks = 0;
        this.leakHintPos = null;

        this.active = true;
        this.formationType = res.type();
        this.grade = res.grade();
        this.dominantElementId = res.dominantElement() == null ? "" : res.dominantElement().id();
        this.radius = res.radius();
        this.enclosedBlocks = res.enclosedBlocks();
        this.linkedInks.clear();
        this.linkedInks.addAll(res.inkPositions());

        int glowColor = this.formationType.colorWithElement(res.dominantElement());
        for (BlockPos inkPos : this.linkedInks) {
            if (world.getBlockEntity(inkPos) instanceof ArrayInkBlockEntity ink) {
                ink.setFormationState(true, glowColor, this.pos);
            }
        }

        setLitState(world, true);
        markDirty();

        world.spawnParticles(new SpiritAuraParticleEffect(glowColor & 0xFFFFFF),
                this.pos.getX() + 0.5, this.pos.getY() + 0.6, this.pos.getZ() + 0.5,
                28, 0.5, 0.4, 0.5, 0.05);
        world.playSound(null, this.pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.8F, 1.25F);
        com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(player, "seek_array_core");

        if (res.ignoredOutsideCount() > 0) {
            player.sendMessage(Text.translatable(
                    "formation.aura_recovery.activated_truncated",
                    Text.translatable(this.grade.translationKey()),
                    Text.translatable(this.formationType.translationKey()),
                    res.ignoredOutsideCount()
            ).withColor(this.grade.color()), true);
        } else {
            player.sendMessage(Text.translatable(
                    "formation.aura_recovery.activated",
                    Text.translatable(this.grade.translationKey()),
                    Text.translatable(this.formationType.translationKey()),
                    res.nodeCount()
            ).withColor(this.grade.color()), true);
        }
    }

    public void onInkBroken(World world, BlockPos brokenInkPos) {
        if (!this.active) {
            return;
        }
        if (world instanceof ServerWorld sw) {
            deactivate(sw, true);
            sw.spawnParticles(new SpiritAuraParticleEffect(0xFF4238),
                    brokenInkPos.getX() + 0.5, brokenInkPos.getY() + 0.3, brokenInkPos.getZ() + 0.5,
                    16, 0.3, 0.2, 0.3, 0.04);
        }
    }

    public void deactivate(ServerWorld world, boolean playSound) {
        boolean wasActive = this.active;
        this.active = false;
        if (this.linkedInks.isEmpty() && wasActive) {
            // 兜底重扫旧存档中未持久化 linkedInks 的关联阵墨
            int scanR = Math.max(this.radius + 2, 12);
            for (int dx = -scanR; dx <= scanR; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -scanR; dz <= scanR; dz++) {
                        BlockPos bp = this.pos.add(dx, dy, dz);
                        if (world.getBlockState(bp).isOf(ModBlocks.ARRAY_INK)
                                && world.getBlockEntity(bp) instanceof ArrayInkBlockEntity ink
                                && this.pos.equals(ink.getLinkedCorePos())) {
                            ink.setFormationState(false, ArrayInkBlockEntity.DEFAULT_INK_COLOR, null);
                        }
                    }
                }
            }
        } else {
            for (BlockPos inkPos : this.linkedInks) {
                if (world.getBlockEntity(inkPos) instanceof ArrayInkBlockEntity ink) {
                    ink.setFormationState(false, ArrayInkBlockEntity.DEFAULT_INK_COLOR, null);
                }
            }
        }
        this.linkedInks.clear();
        setLitState(world, false);
        markDirty();
        if (playSound) {
            world.playSound(null, this.pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 0.7F, 1.1F);
        }
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        super.onBlockReplaced(pos, oldState);
        if (this.world instanceof ServerWorld sw && (this.active || !this.linkedInks.isEmpty())) {
            deactivate(sw, false);
        }
    }

    private void setLitState(World world, boolean lit) {
        BlockState state = world.getBlockState(this.pos);
        if (state.getBlock() instanceof ArrayCoreBlock && state.get(ArrayCoreBlock.LIT) != lit) {
            world.setBlockState(this.pos, state.with(ArrayCoreBlock.LIT, lit), Block.NOTIFY_ALL);
        }
    }

    public void tick(World world, BlockPos pos, BlockState state) {
        if (world.isClient() || !(world instanceof ServerWorld sw)) {
            return;
        }
        if (this.leakHintTicks > 0 && this.leakHintPos != null) {
            if ((this.leakHintTicks % 4) == 0) {
                spawnLeakBeacon(sw, this.leakHintPos);
            }
            this.leakHintTicks--;
            if (this.leakHintTicks <= 0) {
                this.leakHintPos = null;
            }
        }
        if (!this.active) {
            return;
        }
        this.tickCounter++;
        if (this.tickCounter < 20) {
            return;
        }
        this.tickCounter = 0;

        // 面积越大消耗越高（自然平衡大阵与小阵）
        int upkeep = Math.max(1, this.enclosedBlocks / 14);
        this.energy = Math.max(0, this.energy - upkeep);
        if (this.energy <= 0) {
            deactivate(sw, true);
            return;
        }
        markDirty();

        applyFormationEffect(sw);
    }

    private void applyFormationEffect(ServerWorld sw) {
        float mult = this.grade.potencyMultiplier();
        SpiritElement el = parseElement(this.dominantElementId);
        int fxColor = this.formationType.colorWithElement(el) & 0xFFFFFF;

        Box area = new Box(
                this.pos.getX() - this.radius, this.pos.getY() - 2, this.pos.getZ() - this.radius,
                this.pos.getX() + this.radius + 1, this.pos.getY() + 5, this.pos.getZ() + this.radius + 1
        );

        // 阵眼轻柔灵气粒子
        sw.spawnParticles(new SpiritAuraParticleEffect(fxColor),
                this.pos.getX() + 0.5, this.pos.getY() + 0.55, this.pos.getZ() + 0.5,
                4, 0.3, 0.25, 0.3, 0.02);

        switch (this.formationType) {
            case QI_GATHERING -> {
                for (ServerPlayerEntity p : sw.getEntitiesByClass(ServerPlayerEntity.class, area, LivingEntity::isAlive)) {
                    CultivationStage stage = CultivationData.stage(p);
                    if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
                        double realmVal = p.getAttributeValue(AuraRecoveryAttributes.REALM);
                        int layer = CultivationProgression.qiLayer(realmVal);
                        double maxQi = CultivationProgression.maxQi(stage, layer, CultivationData.ensureSpiritRoots(p));
                        CultivationData.setQi(p, Math.min(maxQi, CultivationData.qi(p) + 4.0 * mult));
                    }
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 45, 0, true, false));
                }
                // 阵修 × 灵植/灵酿联动：聚灵阵自动滋养阵内【蕴灵沃土】冲破百年/千年瓶颈，并加速【灵酿酒坛】陈酿升品！
                int scanR = Math.min(8, this.radius);
                for (int dx = -scanR; dx <= scanR; dx++) {
                    for (int dy = -1; dy <= 2; dy++) {
                        for (int dz = -scanR; dz <= scanR; dz++) {
                            BlockPos bp = this.pos.add(dx, dy, dz);
                            BlockState bs = sw.getBlockState(bp);
                            if (bs.getBlock() instanceof com.qingning.aura_recovery.block.custom.SpiritSoilBlock) {
                                com.qingning.aura_recovery.block.custom.SpiritSoilBlock.pulseFromFormation(sw, bp, bs, mult);
                            } else if (bs.isOf(ModBlocks.BREWING_JAR) && sw.getBlockEntity(bp) instanceof BrewingJarBlockEntity jar) {
                                jar.pulseFromFormation(sw, mult);
                            }
                        }
                    }
                }
            }
            case PROTECTION -> {
                for (ServerPlayerEntity p : sw.getEntitiesByClass(ServerPlayerEntity.class, area, LivingEntity::isAlive)) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 50, this.grade.ordinal() >= 2 ? 1 : 0, true, false));
                    if (p.getAbsorptionAmount() < 2.0F * mult) {
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 60, Math.min(2, this.grade.ordinal() / 2), true, false));
                    }
                }
                Vec3d center = Vec3d.ofCenter(this.pos);
                for (HostileEntity mob : sw.getEntitiesByClass(HostileEntity.class, area, LivingEntity::isAlive)) {
                    Vec3d push = mob.getEntityPos().subtract(center);
                    double dist = Math.max(0.2, Math.hypot(push.x, push.z));
                    mob.addVelocity((push.x / dist) * 0.45, 0.12, (push.z / dist) * 0.45);
                }
            }
            case SLAYING -> {
                for (HostileEntity mob : sw.getEntitiesByClass(HostileEntity.class, area, LivingEntity::isAlive)) {
                    mob.damage(sw, sw.getDamageSources().magic(), 2.5F * mult);
                    if (el == SpiritElement.FIRE) {
                        mob.setOnFireFor(3);
                    }
                    sw.spawnParticles(new SpiritAuraParticleEffect(fxColor),
                            mob.getX(), mob.getY() + 1.0, mob.getZ(), 8, 0.35, 0.4, 0.35, 0.04);
                }
            }
            case TRAPPING -> {
                for (HostileEntity mob : sw.getEntitiesByClass(HostileEntity.class, area, LivingEntity::isAlive)) {
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 3, true, false));
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 50, 1, true, false));
                    sw.spawnParticles(new SpiritAuraParticleEffect(fxColor),
                            mob.getX(), mob.getY() + 0.5, mob.getZ(), 4, 0.25, 0.25, 0.25, 0.01);
                }
            }
        }
    }

    private static void spawnLeakBeacon(ServerWorld sw, BlockPos leak) {
        DustParticleEffect crimsonDust = new DustParticleEffect(0xFF1E1E, 1.8F);
        double x = leak.getX() + 0.5;
        double z = leak.getZ() + 0.5;
        for (int i = 0; i < 8; i++) {
            double y = leak.getY() + 0.15 + i * 0.28;
            sw.spawnParticles(crimsonDust, x, y, z, 3, 0.14, 0.06, 0.14, 0.0);
        }
        sw.spawnParticles(new SpiritAuraParticleEffect(0xFF2820), x, leak.getY() + 0.5, z, 10, 0.22, 0.45, 0.22, 0.03);
    }

    private static @Nullable SpiritElement parseElement(String id) {
        if (id == null || id.isEmpty()) return null;
        for (SpiritElement el : SpiritElement.values()) {
            if (el.id().equals(id)) return el;
        }
        return null;
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.active = view.getBoolean("Active", false);
        this.formationType = FormationType.byId(view.getString("FormationType", "qi_gathering"));
        int gOrd = view.getInt("Grade", 0);
        PillGrade[] grades = PillGrade.values();
        this.grade = grades[Math.clamp(gOrd, 0, grades.length - 1)];
        this.dominantElementId = view.getString("Element", "");
        this.radius = Math.max(2, view.getInt("Radius", 3));
        this.enclosedBlocks = Math.max(4, view.getInt("Area", 9));
        this.energy = Math.max(0, view.getInt("Energy", 0));
        this.linkedInks.clear();
        view.read("LinkedInks", BlockPos.CODEC.listOf()).ifPresent(this.linkedInks::addAll);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putBoolean("Active", this.active);
        view.putString("FormationType", this.formationType.id());
        view.putInt("Grade", this.grade.ordinal());
        view.putString("Element", this.dominantElementId);
        view.putInt("Radius", this.radius);
        view.putInt("Area", this.enclosedBlocks);
        view.putInt("Energy", this.energy);
        if (!this.linkedInks.isEmpty()) {
            view.put("LinkedInks", BlockPos.CODEC.listOf(), this.linkedInks);
        }
    }
}
