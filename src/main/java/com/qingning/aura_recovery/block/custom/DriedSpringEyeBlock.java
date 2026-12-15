package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 枯脉「涸泉眼」（可多次注水逐圈扩张润泽范围）：
 * <ul>
 *   <li>初始干涸（water_level = 0）；可反复倒入水桶（+1）或投入灵石（+2）蓄水扩脉；</li>
 *   <li>随着范围向外延伸，每扩展一圈需要消耗更多清水：
 *       1 桶→半径 2（5×5）、再 2 桶(累计3)→半径 4（9×9）、再 3 桶(累计6)→半径 6（13×13）、
 *       再 4 桶(累计10)→半径 9（19×19）、再 5 桶(累计15)→半径 12（25×25 圆满绿洲）！</li>
 *   <li>支持高低起伏坡地（dy = -2..2）同化，满阶还会偶发萌生青草与野花。</li>
 * </ul>
 */
public class DriedSpringEyeBlock extends Block {

    public static final int MAX_LEVEL = 15;
    public static final IntProperty WATER_LEVEL = IntProperty.of("water_level", 0, MAX_LEVEL);

    private static final int[] TIER_THRESHOLDS = {0, 1, 3, 6, 10, 15};
    private static final int[] TIER_RADII = {0, 2, 4, 6, 9, 12};

    public DriedSpringEyeBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(WATER_LEVEL, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WATER_LEVEL);
    }

    public static int tierForLevel(int level) {
        int tier = 0;
        for (int i = 1; i < TIER_THRESHOLDS.length; i++) {
            if (level >= TIER_THRESHOLDS[i]) {
                tier = i;
            }
        }
        return tier;
    }

    public static int radiusForLevel(int level) {
        return TIER_RADII[tierForLevel(level)];
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(WATER_LEVEL) > 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int level = state.get(WATER_LEVEL);
        int radius = radiusForLevel(level);
        if (radius <= 0) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            BlockPos target = pos.add(
                    random.nextBetween(-radius, radius),
                    random.nextBetween(-2, 2),
                    random.nextBetween(-radius, radius));
            if (target.getSquaredDistance(pos) > (double) radius * radius + 4.0) {
                continue;
            }
            revitalizeSingleBlock(world, target, level >= 6 && random.nextFloat() < 0.14F, random);
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        boolean isWater = stack.isOf(Items.WATER_BUCKET);
        boolean isStone = stack.isOf(ModItems.SPIRIT_STONE);
        if (!isWater && !isStone) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        int curLevel = state.get(WATER_LEVEL);
        if (curLevel >= MAX_LEVEL) {
            if (!world.isClient()) {
                player.sendMessage(Text.literal("✦ 涸泉已臻圆满，方圆 25×25 皆成青翠绿洲！"), true);
            }
            return ActionResult.SUCCESS;
        }

        if (!world.isClient()) {
            int add = isStone ? 2 : 1;
            int nextLevel = Math.min(MAX_LEVEL, curLevel + add);
            int oldTier = tierForLevel(curLevel);
            int newTier = tierForLevel(nextLevel);

            world.setBlockState(pos, state.with(WATER_LEVEL, nextLevel), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.95F, 1.10F + newTier * 0.06F);

            if (!player.getAbilities().creativeMode) {
                if (isWater) {
                    player.setStackInHand(hand, new ItemStack(Items.BUCKET));
                } else {
                    stack.decrement(1);
                }
            }

            ServerWorld sw = (ServerWorld) world;
            sw.spawnParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                    14, 0.35, 0.2, 0.35, 0.08);

            if (newTier > oldTier) {
                int r = TIER_RADII[newTier];
                revitalizeDisk(sw, pos, r, newTier >= 3, sw.getRandom());
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.0F, 1.05F + newTier * 0.08F);
                int diam = r * 2 + 1;
                if (nextLevel >= MAX_LEVEL) {
                    player.sendMessage(Text.literal("✦ 涸泉重焕圆满！润泽范围扩至 " + diam + "×" + diam + " 青翠绿洲！"), true);
                } else {
                    int needNext = TIER_THRESHOLDS[newTier + 1] - nextLevel;
                    player.sendMessage(Text.literal("✦ 泉脉外延！润泽范围扩至 " + diam + "×" + diam
                            + "（再注 " + needNext + " 桶水可继续扩张）"), true);
                }
            } else {
                int needNext = TIER_THRESHOLDS[newTier + 1] - nextLevel;
                int prevThresh = TIER_THRESHOLDS[newTier];
                int stepTotal = TIER_THRESHOLDS[newTier + 1] - prevThresh;
                int stepDone = nextLevel - prevThresh;
                player.sendMessage(Text.literal("泉眼蓄水中（" + stepDone + "/" + stepTotal
                        + "），再注 " + needNext + " 桶水即可向外扩张！"), true);
            }
        }
        return ActionResult.SUCCESS;
    }

    private static void revitalizeDisk(ServerWorld world, BlockPos center, int radius, boolean allowFoliage, Random random) {
        int rSq = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos t = center.add(dx, dy, dz);
                    if (revitalizeSingleBlock(world, t, allowFoliage && random.nextFloat() < 0.08F, random)) {
                        break;
                    }
                }
            }
        }
    }

    private static boolean revitalizeSingleBlock(ServerWorld world, BlockPos target, boolean sproutPlant, Random random) {
        BlockState ts = world.getBlockState(target);
        if ((ts.isOf(ModBlocks.CRACKED_DROUGHT_SOIL) || ts.isOf(Blocks.COARSE_DIRT) || ts.isOf(Blocks.DIRT))
                && world.isAir(target.up())) {
            world.setBlockState(target, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
            if (sproutPlant) {
                BlockState plant = random.nextFloat() < 0.25F
                        ? (random.nextBoolean() ? Blocks.DANDELION.getDefaultState() : Blocks.CORNFLOWER.getDefaultState())
                        : Blocks.SHORT_GRASS.getDefaultState();
                world.setBlockState(target.up(), plant, Block.NOTIFY_ALL);
            }
            if (random.nextFloat() < 0.22F) {
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        target.getX() + 0.5, target.getY() + 1.1, target.getZ() + 0.5,
                        2, 0.2, 0.1, 0.2, 0.02);
            }
            return true;
        }
        return false;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        int level = state.get(WATER_LEVEL);
        if (level > 0 && random.nextInt(Math.max(2, 7 - level / 3)) == 0) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double y = pos.getY() + 1.05;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            world.addParticleClient(new SpiritAuraParticleEffect(0x52D8E6), x, y, z, 0.0, 0.022 + level * 0.001, 0.0);
        }
    }
}
