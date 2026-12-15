package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.BrewingJarBlock;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.item.custom.SpiritWineGourdItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.planting.HerbAge;
import com.qingning.aura_recovery.planting.SpiritWineData;
import com.qingning.aura_recovery.planting.SpiritWineType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * 灵酿酒坛方块实体：
 * <ul>
 *   <li>注水 + 投入 1~3 份主辅料（灵桃 / 六大灵草 / 灵石引子）后，空手右键封坛发酵；</li>
 *   <li>约 35 秒发酵成新酒（8 口容量），继续封存（阴凉地窖或聚灵阵内加速）可陈酿提升品阶；</li>
 *   <li>成酒后空手揭封开坛，可用【灵酒葫芦】一键灌装或直接豪饮！</li>
 * </ul>
 */
public class BrewingJarBlockEntity extends BlockEntity {

    public static final int FERMENT_TICKS_REQUIRED = 700; // 约 35 秒成新酿
    public static final int AGING_STEP_TICKS = 900;       // 继续封坛陈酿升阶

    private boolean hasWater = false;
    private int ingredientCount = 0;
    private int qualityScore = 0;
    private SpiritWineType wineType = SpiritWineType.PEACH_BLOSSOM;
    private PillGrade wineGrade = PillGrade.MORTAL;
    private boolean fermented = false;
    private int sipsRemaining = 0;
    private int progressTicks = 0;

    public BrewingJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BREWING_JAR, pos, state);
    }

    public boolean tryInteractWithItem(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        if (stack.isEmpty() || !(this.world instanceof ServerWorld sw)) {
            return false;
        }
        BlockState state = getCachedState();
        boolean sealed = state.get(BrewingJarBlock.SEALED);

        // 1. 灵酒葫芦灌酒（已成酒时，哪怕封着坛也能直接拍开泥封灌酒！）
        if (stack.getItem() instanceof SpiritWineGourdItem) {
            if (!this.fermented || this.sipsRemaining <= 0) {
                player.sendMessage(Text.translatable("planting.aura_recovery.jar_not_ready"), true);
                return true;
            }
            SpiritWineData cur = SpiritWineGourdItem.getData(stack);
            if (!cur.isEmpty() && (cur.wineType() != this.wineType || cur.grade() != this.wineGrade)) {
                player.sendMessage(Text.translatable("planting.aura_recovery.gourd_mismatch"), true);
                return true;
            }
            int space = SpiritWineData.MAX_SIPS - cur.sips();
            if (space <= 0) {
                player.sendMessage(Text.translatable("planting.aura_recovery.gourd_full"), true);
                return true;
            }
            if (sealed) {
                setSealed(sw, false);
            }
            int transfer = Math.min(space, this.sipsRemaining);
            SpiritWineGourdItem.setData(stack, new SpiritWineData(this.wineType, this.wineGrade, cur.sips() + transfer));
            this.sipsRemaining -= transfer;
            if (this.sipsRemaining <= 0) {
                resetEmpty();
            }
            markDirty();
            sw.playSound(null, this.pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.9F, 1.15F);
            sw.spawnParticles(new SpiritAuraParticleEffect(this.wineType.rgb()),
                    this.pos.getX() + 0.5, this.pos.getY() + 0.95, this.pos.getZ() + 0.5, 16, 0.25, 0.2, 0.25, 0.03);
            player.sendMessage(Text.translatable("planting.aura_recovery.gourd_filled",
                    Text.translatable(this.wineGrade.translationKey()),
                    Text.translatable(this.wineType.translationKey()),
                    cur.sips() + transfer).withColor(this.wineType.color()), true);
            return true;
        }

        if (sealed) {
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_sealed_hint"), true);
            return true;
        }
        if (this.fermented && this.sipsRemaining > 0) {
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_use_gourd"), true);
            return true;
        }

        // 2. 水桶注水
        if (stack.isOf(Items.WATER_BUCKET)) {
            if (this.hasWater) {
                player.sendMessage(Text.translatable("planting.aura_recovery.jar_water_already"), true);
                return true;
            }
            this.hasWater = true;
            if (!player.isCreative()) {
                player.setStackInHand(hand, new ItemStack(Items.BUCKET));
            }
            markDirty();
            sw.playSound(null, this.pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.85F, 1.15F);
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_water_ok"), true);
            return true;
        }

        // 3. 投入酿酒主辅料（最多 3 份）
        if (!this.hasWater) {
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_need_water"), true);
            return true;
        }
        if (this.ingredientCount >= 3) {
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_ingredients_full"), true);
            return true;
        }

        SpiritWineType candidateType = null;
        int addScore = 0;

        if (stack.isOf(ModItems.PEACH)) {
            candidateType = SpiritWineType.PEACH_BLOSSOM;
            addScore = 2;
        } else if (stack.getItem() instanceof SpiritHerbBlockItem herbItem) {
            HerbAge age = SpiritHerbBlockItem.getAge(stack);
            addScore = 2 + age.alchemyScoreBonus() * 2;
            Block b = herbItem.getBlock();
            if (age.ordinal() >= HerbAge.HUNDRED_YEAR.ordinal()) {
                candidateType = SpiritWineType.IMMORTAL_NECTAR;
            } else if (b == ModBlocks.CLEAR_HEART_ORCHID || b == ModBlocks.SPIRIT_GATHERING_GRASS) {
                candidateType = SpiritWineType.AZURE_SWORD;
            } else if (b == ModBlocks.CRIMSON_LINGZHI || b == ModBlocks.BLOOD_CLOT_HERB) {
                candidateType = SpiritWineType.BLAZING_TIGER;
            } else {
                candidateType = SpiritWineType.CLEAR_HEART;
            }
        } else if (stack.getItem() instanceof SpiritStoneItem) {
            int stoneGrade = SpiritStoneItem.getData(stack).grade().ordinal();
            addScore = 2 + stoneGrade;
        } else if (stack.isOf(Items.WHEAT) || stack.isOf(Items.SWEET_BERRIES) || stack.isOf(Items.GLOW_BERRIES)) {
            addScore = 1;
            if (this.ingredientCount == 0) {
                candidateType = SpiritWineType.PEACH_BLOSSOM;
            }
        } else {
            return false;
        }

        if (candidateType != null && (this.ingredientCount == 0 || candidateType == SpiritWineType.IMMORTAL_NECTAR)) {
            this.wineType = candidateType;
        }
        this.ingredientCount++;
        this.qualityScore += addScore;
        if (!player.isCreative()) {
            stack.decrement(1);
        }
        markDirty();

        sw.playSound(null, this.pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.65F, 1.3F);
        sw.spawnParticles(new SpiritAuraParticleEffect(this.wineType.rgb()),
                this.pos.getX() + 0.5, this.pos.getY() + 0.9, this.pos.getZ() + 0.5, 10, 0.18, 0.12, 0.18, 0.02);
        player.sendMessage(Text.translatable("planting.aura_recovery.jar_added_ingredient",
                this.ingredientCount, Text.translatable(this.wineType.translationKey())), true);
        return true;
    }

    public void handleEmptyHand(ServerPlayerEntity player) {
        if (!(this.world instanceof ServerWorld sw)) {
            return;
        }
        BlockState state = getCachedState();
        boolean sealed = state.get(BrewingJarBlock.SEALED);

        // 1. 敞口且已投料 -> 盖上红绸封泥起酿！
        if (!sealed && !this.fermented) {
            if (!this.hasWater || this.ingredientCount <= 0) {
                player.sendMessage(Text.translatable("planting.aura_recovery.jar_empty_hint"), true);
                return;
            }
            this.progressTicks = 0;
            setSealed(sw, true);
            sw.playSound(null, this.pos, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), SoundCategory.BLOCKS, 0.9F, 0.95F);
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_sealed_start",
                    Text.translatable(this.wineType.translationKey())), true);
            return;
        }

        // 2. 封坛状态：若未成酒则汇报发酵进度；若已成酒则拍开泥封开坛！
        if (sealed) {
            if (!this.fermented) {
                int pct = Math.min(99, (this.progressTicks * 100) / FERMENT_TICKS_REQUIRED);
                player.sendMessage(Text.translatable("planting.aura_recovery.jar_fermenting",
                        Text.translatable(this.wineType.translationKey()), pct), true);
                return;
            }
            setSealed(sw, false);
            sw.playSound(null, this.pos, SoundEvents.BLOCK_BARREL_OPEN, SoundCategory.BLOCKS, 0.95F, 1.15F);
            sw.spawnParticles(new SpiritAuraParticleEffect(this.wineType.rgb()),
                    this.pos.getX() + 0.5, this.pos.getY() + 1.0, this.pos.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.04);
            player.sendMessage(Text.translatable("planting.aura_recovery.jar_unsealed_ready",
                    Text.translatable(this.wineGrade.translationKey()),
                    Text.translatable(this.wineType.translationKey()),
                    this.sipsRemaining).withColor(this.wineType.color()), true);
            return;
        }

        // 3. 已开坛且有酒：空手直接捧坛豪饮一口！
        if (this.fermented && this.sipsRemaining > 0) {
            SpiritWineGourdItem.applyWineEffect(sw, player, this.wineType, this.wineGrade);
            this.sipsRemaining--;
            sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.9F, 1.0F);
            if (this.sipsRemaining <= 0) {
                resetEmpty();
                player.sendMessage(Text.translatable("planting.aura_recovery.jar_drank_last"), true);
            } else {
                player.sendMessage(Text.translatable("planting.aura_recovery.jar_drank_sip", this.sipsRemaining), true);
            }
            markDirty();
        }
    }

    /** 聚灵阵每秒脉冲加速发酵与陈酿升品。 */
    public void pulseFromFormation(ServerWorld sw, float mult) {
        if (!getCachedState().get(BrewingJarBlock.SEALED)) {
            return;
        }
        advanceSealedTicks(sw, Math.round(25 * mult));
    }

    public static void tick(World world, BlockPos pos, BlockState state, BrewingJarBlockEntity jar) {
        if (!(world instanceof ServerWorld sw) || !state.get(BrewingJarBlock.SEALED)) {
            return;
        }
        // 地窖阴凉避光环境（天空光 <= 6）发酵与陈酿更快
        int step = sw.getLightLevel(LightType.SKY, pos.up()) <= 6 ? 2 : 1;
        jar.advanceSealedTicks(sw, step);

        if (jar.fermented && sw.getTime() % 30 == 0) {
            sw.spawnParticles(new SpiritAuraParticleEffect(jar.wineType.rgb()),
                    pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 2, 0.16, 0.12, 0.16, 0.01);
        }
    }

    private void advanceSealedTicks(ServerWorld sw, int ticks) {
        this.progressTicks += ticks;
        if (!this.fermented && this.progressTicks >= FERMENT_TICKS_REQUIRED) {
            this.fermented = true;
            this.sipsRemaining = SpiritWineData.MAX_SIPS;
            this.progressTicks = 0;
            this.wineGrade = PillGrade.fromScore(Math.max(1, this.qualityScore / 2));
            markDirty();
            sw.playSound(null, this.pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.7F, 1.2F);
        } else if (this.fermented && this.progressTicks >= AGING_STEP_TICKS) {
            this.progressTicks = 0;
            int maxOrdinal = Math.min(PillGrade.INNATE.ordinal(), 1 + this.qualityScore / 3);
            if (this.wineGrade.ordinal() < maxOrdinal) {
                this.wineGrade = PillGrade.values()[this.wineGrade.ordinal() + 1];
                markDirty();
                sw.playSound(null, this.pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.65F, 1.4F);
            }
        }
    }

    private void setSealed(ServerWorld sw, boolean sealed) {
        BlockState st = getCachedState();
        if (st.getBlock() instanceof BrewingJarBlock && st.get(BrewingJarBlock.SEALED) != sealed) {
            sw.setBlockState(this.pos, st.with(BrewingJarBlock.SEALED, sealed), Block.NOTIFY_ALL);
        }
    }

    private void resetEmpty() {
        this.hasWater = false;
        this.ingredientCount = 0;
        this.qualityScore = 0;
        this.fermented = false;
        this.sipsRemaining = 0;
        this.progressTicks = 0;
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putBoolean("HasWater", this.hasWater);
        view.putInt("IngredientCount", this.ingredientCount);
        view.putInt("QualityScore", this.qualityScore);
        view.putString("WineType", this.wineType.id());
        view.putInt("WineGrade", this.wineGrade.ordinal());
        view.putBoolean("Fermented", this.fermented);
        view.putInt("Sips", this.sipsRemaining);
        view.putInt("Progress", this.progressTicks);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.hasWater = view.getBoolean("HasWater", false);
        this.ingredientCount = view.getInt("IngredientCount", 0);
        this.qualityScore = view.getInt("QualityScore", 0);
        this.wineType = SpiritWineType.byId(view.getString("WineType", SpiritWineType.PEACH_BLOSSOM.id()));
        PillGrade[] grades = PillGrade.values();
        this.wineGrade = grades[Math.clamp(view.getInt("WineGrade", 0), 0, grades.length - 1)];
        this.fermented = view.getBoolean("Fermented", false);
        this.sipsRemaining = Math.clamp(view.getInt("Sips", 0), 0, SpiritWineData.MAX_SIPS);
        this.progressTicks = view.getInt("Progress", 0);
    }
}
