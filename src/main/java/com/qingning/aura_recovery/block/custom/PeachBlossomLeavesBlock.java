package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.ParticleUtil;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.World;

/**
 * 桃花树叶：在普通树叶（{@link LeavesBlock}，含腐烂/含水/粒子等全部行为）之上，
 * 用 age 表示四个可见阶段：
 * <pre>
 *   0 待放   1 盛开   2 结果   3 成熟
 * </pre>
 *
 * <p><b>生长节奏照原版农作物（小麦/胡萝卜）的机制来：</b>
 * <ol>
 *   <li>光照等级低于 {@link #MIN_LIGHT_LEVEL} 不生长（和作物一样，黑暗里不长）；</li>
 *   <li>每个随机刻只有 1/{@link #GROW_CHANCE} 的概率前进一个阶段。</li>
 * </ol>
 * 默认 randomTickSpeed 下树叶平均约 68 秒被随机刻一次，所以 1/16 大约是
 * 每阶段平均 18 分钟；待放 → 成熟要推进 3 次，平均约 55 分钟。
 * 注意这是平均值，没有硬性最短周期（运气好会明显更早）。想整体加速/减速就调 {@link #GROW_CHANCE}。
 *
 * <p>另外带一个生成时写入的布尔数据 {@link #FRUITFUL}：只有它为 true 的树叶才会
 * 一路长到"结果/成熟"，其余树叶最多停在"盛开"——所以一棵树上只有一部分叶子会挂果。
 */
public class PeachBlossomLeavesBlock extends LeavesBlock {

    public static final MapCodec<PeachBlossomLeavesBlock> CODEC = createCodec(PeachBlossomLeavesBlock::new);

    public static final int BUDDING = 0;
    public static final int BLOOMING = 1;
    public static final int FRUITING = 2;
    public static final int RIPE = 3;

    /** age 上限 = 成熟阶段。 */
    public static final int MAX_AGE = RIPE;
    /** 成熟（可采摘）时的 age。 */
    public static final int RIPE_AGE = RIPE;
    /** 采摘后退回"盛开"的 age。 */
    public static final int BLOOMING_AGE = BLOOMING;
    /** 不会结果的树叶停下的 age（"盛开"）。 */
    public static final int BLOOMING_LAST_AGE = BLOOMING;

    public static final IntProperty AGE = IntProperty.of("age", 0, MAX_AGE);

    /**
     * 生成时写入的数据：只有 {@code fruitful = true} 的树叶会继续长到"结果/成熟"，
     * 其余树叶最多停在"盛开"。桃树生成时由 {@code WeightedBlockStateProvider} 按权重分配。
     * 默认值是 true —— 手动放置或用指令放置的树叶照常会结果，方便测试。
     */
    public static final BooleanProperty FRUITFUL = BooleanProperty.of("fruitful");

    /** 每个随机刻前进一个阶段的概率是 1/GROW_CHANCE（原版干耕地上的小麦是 1/26）。 */
    private static final int GROW_CHANCE = 16;

    /** 与原版作物同款机制：光照低于此值不生长。原版作物是 9，这里放宽到 4。 */
    private static final int MIN_LIGHT_LEVEL = 4;

    private static final float LEAF_PARTICLE_CHANCE = 0.01F;

    public PeachBlossomLeavesBlock(Settings settings) {
        super(LEAF_PARTICLE_CHANCE, settings);
        setDefaultState(getDefaultState().with(AGE, BUDDING).with(FRUITFUL, true));
    }

    /** 把 age 换算成 0..3 的可见阶段（age 与阶段一一对应，这里保留给代码中判断阶段用）。 */
    public static int stageOf(int age) {
        return Math.min(RIPE, age);
    }

    /** 这片树叶最多能长到的 age（不结果的树叶停在"盛开"末尾）。 */
    private static int maxAgeOf(BlockState state) {
        return state.get(FRUITFUL) ? RIPE_AGE : BLOOMING_LAST_AGE;
    }

    @Override
    public MapCodec<? extends PeachBlossomLeavesBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(AGE, FRUITFUL);
    }

    /** 与樱花树叶同款：飘落的花瓣粒子，颜色取自方块颜色（这里就是树叶本身的颜色）。 */
    @Override
    protected void spawnLeafParticle(World world, BlockPos pos, Random random) {
        TintedParticleEffect effect = TintedParticleEffect.create(ParticleTypes.TINTED_LEAVES, world.getBlockColor(pos));
        ParticleUtil.spawnParticle(world, pos, random, effect);
    }

    /**
     * 原版 LeavesBlock 只在 {@code DISTANCE == 7 && !PERSISTENT}（快腐烂的树叶）时随机刻，
     * 树上正常树叶的 distance 是 1..6，不会随机刻 —— 那样阶段永远不会推进。
     * 这里让"还没长到头"的树叶也参与随机刻。
     * 注意：这个返回值会被 AbstractBlockState 缓存，必须是状态的纯函数。
     */
    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return super.hasRandomTicks(state) || state.get(AGE) < maxAgeOf(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 先走原版树叶逻辑（腐烂检测等）
        super.randomTick(state, world, pos, random);
        if (!world.getBlockState(pos).isOf(this)) {
            return;
        }

        int age = state.get(AGE);
        if (age >= maxAgeOf(state)) {
            return;
        }
        // 和作物一样：光照不足不生长。
        // 树叶会逐格削弱天空光，所以树冠内部更暗的叶子天然更晚结果。
        if (world.getBaseLightLevel(pos, 0) < MIN_LIGHT_LEVEL) {
            return;
        }
        // 每个随机刻只有 1/GROW_CHANCE 的概率前进一个阶段
        if (random.nextInt(GROW_CHANCE) != 0) {
            return;
        }

        BlockState next = state.with(AGE, age + 1);
        world.setBlockState(pos, next, Block.NOTIFY_LISTENERS);
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(next));
    }

    /** 成熟时右键：掉一个桃子，并退回"盛开"重新开始结果。 */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!state.get(FRUITFUL) || state.get(AGE) != RIPE_AGE) {
            return super.onUse(state, world, pos, player, hit);
        }
        if (world instanceof ServerWorld serverWorld) {
            Block.dropStack(world, pos, new ItemStack(ModItems.PEACH));
            serverWorld.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundCategory.BLOCKS, 1.0F, 0.8F + serverWorld.random.nextFloat() * 0.4F);
            BlockState harvested = state.with(AGE, BLOOMING_AGE);
            serverWorld.setBlockState(pos, harvested, Block.NOTIFY_LISTENERS);
            serverWorld.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, harvested));
        }
        return ActionResult.SUCCESS;
    }
}
