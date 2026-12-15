package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.QuenchingPoolBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.SpiritSmelterBlockEntity;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * 通用玄石灵池（可无缝拼接的多方块玄石容器）：
 * <ul>
 *   <li>相邻灵池自动打通内壁，拼合成任意大小的连通池，液量以毫桶（0..1000 mB）精准均分，液面绝对齐平；</li>
 *   <li>注入清水/灵泉 → 化作「淬灵池」，可投灵石灵泉化，并支持 Q 键丢入或右键浸入赤热灵胚淬火定型；</li>
 *   <li>注入熔岩并置于 3×3×3 地火熔灵大阵顶部 → 化作「熔灵池」，直接 Q 键丢入主材金属与灵石即可熔炼赤热灵胚！</li>
 * </ul>
 */
public class QuenchingPoolBlock extends BlockWithEntity {

    public static final MapCodec<QuenchingPoolBlock> CODEC = createCodec(QuenchingPoolBlock::new);

    public static final BooleanProperty NORTH = Properties.NORTH;
    public static final BooleanProperty SOUTH = Properties.SOUTH;
    public static final BooleanProperty EAST = Properties.EAST;
    public static final BooleanProperty WEST = Properties.WEST;
    public static final IntProperty WATER_LEVEL = IntProperty.of("water_level", 0, 3);
    public static final IntProperty FLUID_TYPE = IntProperty.of("fluid_type", 0, 2);

    public static final int MAX_WATER_LEVEL = 3;
    private static final int MAX_POOL_SCAN = 64;

    private static final VoxelShape BOTTOM_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final VoxelShape WALL_NORTH = Block.createCuboidShape(0.0, 2.0, 0.0, 16.0, 13.0, 2.0);
    private static final VoxelShape WALL_SOUTH = Block.createCuboidShape(0.0, 2.0, 14.0, 16.0, 13.0, 16.0);
    private static final VoxelShape WALL_WEST = Block.createCuboidShape(0.0, 2.0, 0.0, 2.0, 13.0, 16.0);
    private static final VoxelShape WALL_EAST = Block.createCuboidShape(14.0, 2.0, 0.0, 16.0, 13.0, 16.0);
    private static final VoxelShape[] SHAPE_CACHE = buildShapeCache();

    public QuenchingPoolBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(NORTH, false)
                .with(SOUTH, false)
                .with(EAST, false)
                .with(WEST, false)
                .with(WATER_LEVEL, 0)
                .with(FLUID_TYPE, QuenchingPoolBlockEntity.FLUID_EMPTY));
    }

    private static VoxelShape[] buildShapeCache() {
        VoxelShape[] cache = new VoxelShape[16];
        for (int mask = 0; mask < 16; mask++) {
            VoxelShape s = BOTTOM_SHAPE;
            if ((mask & 1) == 0) s = VoxelShapes.union(s, WALL_NORTH);
            if ((mask & 2) == 0) s = VoxelShapes.union(s, WALL_SOUTH);
            if ((mask & 4) == 0) s = VoxelShapes.union(s, WALL_EAST);
            if ((mask & 8) == 0) s = VoxelShapes.union(s, WALL_WEST);
            cache[mask] = s;
        }
        return cache;
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, WATER_LEVEL, FLUID_TYPE);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new QuenchingPoolBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() ? null : validateTicker(type, ModBlockEntities.QUENCHING_POOL, QuenchingPoolBlockEntity::tickServer);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        WorldView world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        return this.getDefaultState()
                .with(NORTH, world.getBlockState(pos.north()).isOf(this))
                .with(SOUTH, world.getBlockState(pos.south()).isOf(this))
                .with(EAST, world.getBlockState(pos.east()).isOf(this))
                .with(WEST, world.getBlockState(pos.west()).isOf(this));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        return switch (direction) {
            case NORTH -> state.with(NORTH, neighborState.isOf(this));
            case SOUTH -> state.with(SOUTH, neighborState.isOf(this));
            case EAST -> state.with(EAST, neighborState.isOf(this));
            case WEST -> state.with(WEST, neighborState.isOf(this));
            default -> state;
        };
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int mask = (state.get(NORTH) ? 1 : 0)
                | (state.get(SOUTH) ? 2 : 0)
                | (state.get(EAST) ? 4 : 0)
                | (state.get(WEST) ? 8 : 0);
        return SHAPE_CACHE[mask];
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        int fluid = state.get(FLUID_TYPE);
        int level = state.get(WATER_LEVEL);
        if (fluid == QuenchingPoolBlockEntity.FLUID_EMPTY || level <= 0) {
            return;
        }
        double y = pos.getY() + (level == 1 ? 0.34 : (level == 2 ? 0.54 : 0.74));
        if (fluid == QuenchingPoolBlockEntity.FLUID_LAVA) {
            if (random.nextInt(5) == 0) {
                world.addParticleClient(ParticleTypes.SMOKE,
                        pos.getX() + 0.15 + random.nextDouble() * 0.70, y,
                        pos.getZ() + 0.15 + random.nextDouble() * 0.70,
                        0.0, 0.02, 0.0);
            }
            if (random.nextInt(14) == 0) {
                world.addParticleClient(ParticleTypes.LAVA,
                        pos.getX() + 0.2 + random.nextDouble() * 0.6, y,
                        pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                        0.0, 0.0, 0.0);
            }
            return;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof QuenchingPoolBlockEntity pool && pool.getSpiritPower() > 0 && random.nextInt(4) == 0) {
            world.addParticleClient(
                    new SpiritAuraParticleEffect(pool.getWaterTint()),
                    pos.getX() + 0.15 + random.nextDouble() * 0.70,
                    y,
                    pos.getZ() + 0.15 + random.nextDouble() * 0.70,
                    0.0, 0.025, 0.0
            );
        }
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient() && world instanceof ServerWorld sw) {
            equalizeConnectedPool(sw, pos);
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        // 0. 炼器灵锤：尝试敲击成阵（3×3×3 多方块炼器炉）
        if (stack.isOf(ModItems.REFINING_HAMMER)) {
            if (!world.isClient()) {
                SpiritSmelterBlock.tryFormNearbyMultiblock(world, pos, player);
            }
            return ActionResult.SUCCESS;
        }

        // 1. 水桶倒水（仅空池或水池允许，整池毫桶精准均分）
        if (stack.isOf(Items.WATER_BUCKET)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                List<BlockPos> pool = collectConnectedPool(sw, pos);
                int curFluid = poolFluidType(sw, pool);
                if (curFluid == QuenchingPoolBlockEntity.FLUID_LAVA) {
                    if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable("artifact.aura_recovery.pool_fluid_conflict"), true);
                    }
                    return ActionResult.SUCCESS;
                }
                int added = addFluidToPoolMb(sw, pool, QuenchingPoolBlockEntity.FLUID_WATER, QuenchingPoolBlockEntity.MAX_WATER_MB);
                if (added <= 0) {
                    return ActionResult.PASS;
                }
                if (!player.isCreative()) {
                    player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.BUCKET)));
                }
                sw.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.9F, 1.0F);
                sw.spawnParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 14, 0.3, 0.1, 0.3, 0.05);
            }
            return ActionResult.SUCCESS;
        }

        // 2. 岩浆桶倒岩浆（仅空池或岩浆池允许，整池毫桶精准均分）
        if (stack.isOf(Items.LAVA_BUCKET)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                List<BlockPos> pool = collectConnectedPool(sw, pos);
                int curFluid = poolFluidType(sw, pool);
                if (curFluid == QuenchingPoolBlockEntity.FLUID_WATER) {
                    if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable("artifact.aura_recovery.pool_fluid_conflict"), true);
                    }
                    return ActionResult.SUCCESS;
                }
                int added = addFluidToPoolMb(sw, pool, QuenchingPoolBlockEntity.FLUID_LAVA, QuenchingPoolBlockEntity.MAX_WATER_MB);
                if (added <= 0) {
                    return ActionResult.PASS;
                }
                if (!player.isCreative()) {
                    player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.BUCKET)));
                }
                sw.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY_LAVA, SoundCategory.BLOCKS, 0.9F, 1.0F);
                sw.spawnParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 10, 0.3, 0.1, 0.3, 0.04);
            }
            return ActionResult.SUCCESS;
        }

        // 3. 空桶舀取（整池总液量 >= 1 桶即可平顺舀出对应液体）
        if (stack.isOf(Items.BUCKET)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                List<BlockPos> pool = collectConnectedPool(sw, pos);
                int curFluid = poolFluidType(sw, pool);
                int total = totalFluidMb(sw, pool);
                if (curFluid == QuenchingPoolBlockEntity.FLUID_EMPTY || total < QuenchingPoolBlockEntity.MAX_WATER_MB) {
                    return ActionResult.PASS;
                }
                consumeFluidFromPoolMb(sw, pool, QuenchingPoolBlockEntity.MAX_WATER_MB);
                ItemStack filled = curFluid == QuenchingPoolBlockEntity.FLUID_LAVA
                        ? new ItemStack(Items.LAVA_BUCKET)
                        : new ItemStack(Items.WATER_BUCKET);
                if (!player.isCreative()) {
                    player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, filled));
                }
                sw.playSound(null, pos,
                        curFluid == QuenchingPoolBlockEntity.FLUID_LAVA ? SoundEvents.ITEM_BUCKET_FILL_LAVA : SoundEvents.ITEM_BUCKET_FILL,
                        SoundCategory.BLOCKS, 0.9F, 1.0F);
            }
            return ActionResult.SUCCESS;
        }

        // 4. 灵石：水池→灵泉化；岩浆池→向下方成阵熔灵炉投入灵核
        if (stack.isOf(ModItems.SPIRIT_STONE)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                int fluid = state.get(FLUID_TYPE);
                if (fluid == QuenchingPoolBlockEntity.FLUID_EMPTY) {
                    if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable("artifact.aura_recovery.quench_need_water"), true);
                    }
                    return ActionResult.SUCCESS;
                }
                SpiritStoneData stone = SpiritStoneItem.getData(stack);
                if (fluid == QuenchingPoolBlockEntity.FLUID_WATER) {
                    infuseConnectedPool(sw, pos, stone);
                    if (!player.isCreative()) stack.decrement(1);
                    if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable("artifact.aura_recovery.quench_infused"), true);
                    }
                } else if (fluid == QuenchingPoolBlockEntity.FLUID_LAVA) {
                    SpiritSmelterBlockEntity core = SpiritSmelterBlock.findFormedCoreForPool(sw, pos);
                    if (core == null) {
                        if (player instanceof ServerPlayerEntity sp) {
                            sp.sendMessage(Text.translatable("artifact.aura_recovery.pool_need_multiblock"), true);
                        }
                        return ActionResult.SUCCESS;
                    }
                    if (core.loadCore(stone)) {
                        if (!player.isCreative()) stack.decrement(1);
                        sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.8F, 1.3F);
                        sw.spawnParticles(new SpiritAuraParticleEffect(stone.blendColor() & 0xFFFFFF),
                                pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 18, 0.3, 0.15, 0.3, 0.04);
                        if (player instanceof ServerPlayerEntity sp) {
                            sp.sendMessage(Text.translatable(core.isSmeltingBlank()
                                    ? "artifact.aura_recovery.smelter_started"
                                    : "artifact.aura_recovery.smelter_need_material"), true);
                        }
                    } else if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable("artifact.aura_recovery.smelter_core_full"), true);
                    }
                }
            }
            return ActionResult.SUCCESS;
        }

        // 5. 金属主材右键投入岩浆池（同样支持直接 Q 丢入！）
        int matTier = SpiritSmelterBlockEntity.materialTierOf(stack);
        if (matTier > 0 && state.get(FLUID_TYPE) == QuenchingPoolBlockEntity.FLUID_LAVA) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                SpiritSmelterBlockEntity core = SpiritSmelterBlock.findFormedCoreForPool(sw, pos);
                if (core == null) {
                    if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable("artifact.aura_recovery.pool_need_multiblock"), true);
                    }
                    return ActionResult.SUCCESS;
                }
                if (core.loadMaterial(matTier)) {
                    if (!player.isCreative()) stack.decrement(1);
                    sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.65F, 1.25F);
                    sw.spawnParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 10, 0.25, 0.15, 0.25, 0.03);
                    if (player instanceof ServerPlayerEntity sp) {
                        sp.sendMessage(Text.translatable(core.isSmeltingBlank()
                                ? "artifact.aura_recovery.smelter_started"
                                : "artifact.aura_recovery.smelter_need_core"), true);
                    }
                } else if (player instanceof ServerPlayerEntity sp) {
                    sp.sendMessage(Text.translatable("artifact.aura_recovery.smelter_material_full"), true);
                }
            }
            return ActionResult.SUCCESS;
        }

        // 6. 手持赤热灵胚：水池→淬火定型；岩浆池→回炉复热与百炼折叠！
        if (stack.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            if (!world.isClient() && world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
                if (state.get(FLUID_TYPE) == QuenchingPoolBlockEntity.FLUID_LAVA && state.get(WATER_LEVEL) > 0) {
                    HotBlankData cur = HotSpiritBlankItem.getData(stack);
                    HotBlankData reheated = cur.reheatAndFold();
                    stack.set(com.qingning.aura_recovery.alchemy.ModDataComponents.HOT_BLANK_DATA, reheated);
                    sw.spawnParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.78, pos.getZ() + 0.5, 16, 0.25, 0.15, 0.25, 0.03);
                    sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.65F, 1.35F);
                    sp.sendMessage(Text.translatable("artifact.aura_recovery.blank_reheated",
                            reheated.folds(), reheated.purity()), true);
                    return ActionResult.SUCCESS;
                }
                if (state.get(FLUID_TYPE) != QuenchingPoolBlockEntity.FLUID_WATER || state.get(WATER_LEVEL) <= 0) {
                    sp.sendMessage(Text.translatable("artifact.aura_recovery.quench_need_water"), true);
                    return ActionResult.SUCCESS;
                }
                HotBlankData blank = HotSpiritBlankItem.getData(stack);
                if (blank.isMalformed()) {
                    ItemStack scrap = performFailedQuench(sw, pos);
                    if (!sp.isCreative()) stack.decrement(1);
                    if (!sp.getInventory().insertStack(scrap)) sp.dropItem(scrap, false);
                    sp.sendMessage(Text.translatable("artifact.aura_recovery.quench_failed_shatter").withColor(0xFFE06658), true);
                    return ActionResult.SUCCESS;
                }
                if (!blank.isReadyToQuench()) {
                    sp.sendMessage(Text.translatable("artifact.aura_recovery.quench_not_forged",
                            blank.hits(), HotBlankData.REQUIRED_HITS), true);
                    return ActionResult.SUCCESS;
                }
                ItemStack sword = performQuench(sw, pos, blank, CultivationData.stage(sp), sp.isCreative());
                ItemStack swordSnapshot = sword.copy();
                if (!sp.isCreative()) {
                    stack.decrement(1);
                }
                if (!sp.getInventory().insertStack(sword)) {
                    sp.dropItem(sword, false);
                }
                sp.sendMessage(Text.translatable("artifact.aura_recovery.quenched_success", swordSnapshot.getName())
                        .withColor(FlyingSwordItem.getData(swordSnapshot).grade().color()), true);
                com.qingning.aura_recovery.artifact.ArtisanManager.promptArtifactNaming(sp, swordSnapshot, FlyingSwordItem.getData(swordSnapshot));
            }
            return ActionResult.SUCCESS;
        }

        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    /**
     * 处理玩家直接 Q 丢入岩浆池中的「赤热灵胚」，触发「回炉复热 + 百炼折叠」并弹出池面！
     */
    public static boolean tryReheatBlankInLava(ServerWorld sw, BlockPos pos, ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getStack();
        HotBlankData cur = HotSpiritBlankItem.getData(stack);
        if (cur.temperature() >= 95) {
            return false;
        }
        HotBlankData reheated = cur.reheatAndFold();
        stack.set(com.qingning.aura_recovery.alchemy.ModDataComponents.HOT_BLANK_DATA, reheated);
        itemEntity.setStack(stack);
        itemEntity.setVelocity((sw.random.nextDouble() - 0.5) * 0.08, 0.34, (sw.random.nextDouble() - 0.5) * 0.08);
        itemEntity.setPickupDelay(10);
        sw.spawnParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.78, pos.getZ() + 0.5, 16, 0.25, 0.15, 0.25, 0.03);
        sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.65F, 1.35F);
        if (itemEntity.getOwner() instanceof ServerPlayerEntity sp) {
            sp.sendMessage(Text.translatable("artifact.aura_recovery.blank_reheated",
                    reheated.folds(), reheated.purity()), true);
        }
        return true;
    }

    /**
     * 处理玩家直接 Q 丢入岩浆池中的主材金属或灵石。
     */
    public static boolean tryFeedLavaPoolItem(ServerWorld sw, BlockPos pos, ItemEntity itemEntity) {
        SpiritSmelterBlockEntity core = SpiritSmelterBlock.findFormedCoreForPool(sw, pos);
        ServerPlayerEntity owner = itemEntity.getOwner() instanceof ServerPlayerEntity sp ? sp : null;
        if (core == null) {
            if (owner != null) {
                owner.sendMessage(Text.translatable("artifact.aura_recovery.pool_need_multiblock"), true);
            }
            itemEntity.setVelocity((sw.random.nextDouble() - 0.5) * 0.14, 0.30, (sw.random.nextDouble() - 0.5) * 0.14);
            itemEntity.setPickupDelay(15);
            return true;
        }

        ItemStack stack = itemEntity.getStack();
        int matTier = SpiritSmelterBlockEntity.materialTierOf(stack);
        if (matTier > 0) {
            if (core.loadMaterial(matTier)) {
                stack.decrement(1);
                if (stack.isEmpty()) itemEntity.discard();
                else itemEntity.setStack(stack);
                sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.7F, 1.25F);
                sw.spawnParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 12, 0.28, 0.15, 0.28, 0.04);
                if (owner != null) {
                    owner.sendMessage(Text.translatable(core.isSmeltingBlank()
                            ? "artifact.aura_recovery.smelter_started"
                            : "artifact.aura_recovery.smelter_need_core"), true);
                }
            } else {
                itemEntity.setVelocity((sw.random.nextDouble() - 0.5) * 0.12, 0.26, (sw.random.nextDouble() - 0.5) * 0.12);
                itemEntity.setPickupDelay(15);
            }
            return true;
        }

        if (stack.isOf(ModItems.SPIRIT_STONE)) {
            SpiritStoneData stone = SpiritStoneItem.getData(stack);
            if (core.loadCore(stone)) {
                stack.decrement(1);
                if (stack.isEmpty()) itemEntity.discard();
                else itemEntity.setStack(stack);
                sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.85F, 1.3F);
                sw.spawnParticles(new SpiritAuraParticleEffect(stone.blendColor() & 0xFFFFFF),
                        pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 18, 0.3, 0.18, 0.3, 0.04);
                if (owner != null) {
                    owner.sendMessage(Text.translatable(core.isSmeltingBlank()
                            ? "artifact.aura_recovery.smelter_started"
                            : "artifact.aura_recovery.smelter_need_material"), true);
                }
            } else {
                itemEntity.setVelocity((sw.random.nextDouble() - 0.5) * 0.12, 0.26, (sw.random.nextDouble() - 0.5) * 0.12);
                itemEntity.setPickupDelay(15);
            }
            return true;
        }
        return false;
    }

    public static boolean tryQuenchDroppedBlank(ServerWorld sw, BlockPos pos, BlockState state, ItemEntity itemEntity) {
        if (state.get(FLUID_TYPE) != QuenchingPoolBlockEntity.FLUID_WATER || state.get(WATER_LEVEL) <= 0) {
            return false;
        }
        ItemStack stack = itemEntity.getStack();
        HotBlankData blank = HotSpiritBlankItem.getData(stack);
        Entity owner = itemEntity.getOwner();
        ServerPlayerEntity ownerPlayer = owner instanceof ServerPlayerEntity sp ? sp : null;

        if (blank.isMalformed()) {
            ItemStack scrap = performFailedQuench(sw, pos);
            stack.decrement(1);
            if (stack.isEmpty()) itemEntity.discard();
            else itemEntity.setStack(stack);
            ItemEntity scrapDrop = new ItemEntity(sw, pos.getX() + 0.5, pos.getY() + 0.78, pos.getZ() + 0.5, scrap);
            scrapDrop.setVelocity((sw.random.nextDouble() - 0.5) * 0.1, 0.28, (sw.random.nextDouble() - 0.5) * 0.1);
            scrapDrop.setPickupDelay(10);
            sw.spawnEntity(scrapDrop);
            if (ownerPlayer != null) {
                ownerPlayer.sendMessage(Text.translatable("artifact.aura_recovery.quench_failed_shatter").withColor(0xFFE06658), true);
            }
            return true;
        }

        if (!blank.isReadyToQuench()) {
            if (ownerPlayer != null) {
                ownerPlayer.sendMessage(Text.translatable("artifact.aura_recovery.quench_not_forged",
                        blank.hits(), HotBlankData.REQUIRED_HITS), true);
            }
            itemEntity.setVelocity((sw.random.nextDouble() - 0.5) * 0.12, 0.28, (sw.random.nextDouble() - 0.5) * 0.12);
            itemEntity.setPickupDelay(15);
            return true;
        }

        CultivationStage stage = ownerPlayer != null ? CultivationData.stage(ownerPlayer) : CultivationStage.QI_REFINING;
        boolean creative = ownerPlayer != null && ownerPlayer.isCreative();
        ItemStack sword = performQuench(sw, pos, blank, stage, creative);

        stack.decrement(1);
        if (stack.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setStack(stack);
        }

        ItemEntity result = new ItemEntity(sw, pos.getX() + 0.5, pos.getY() + 0.78, pos.getZ() + 0.5, sword);
        result.setVelocity((sw.random.nextDouble() - 0.5) * 0.08, 0.34, (sw.random.nextDouble() - 0.5) * 0.08);
        result.setPickupDelay(10);
        sw.spawnEntity(result);

        if (ownerPlayer != null) {
            ownerPlayer.sendMessage(Text.translatable("artifact.aura_recovery.quenched_success", sword.getName())
                    .withColor(FlyingSwordItem.getData(sword).grade().color()), true);
            com.qingning.aura_recovery.artifact.ArtisanManager.promptArtifactNaming(ownerPlayer, sword, FlyingSwordItem.getData(sword));
        }
        return true;
    }

    public static boolean tryInfuseDroppedSpiritStone(ServerWorld sw, BlockPos pos, ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getStack();
        SpiritStoneData stone = SpiritStoneItem.getData(stack);
        infuseConnectedPool(sw, pos, stone);
        stack.decrement(1);
        if (stack.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setStack(stack);
        }
        if (itemEntity.getOwner() instanceof ServerPlayerEntity sp) {
            sp.sendMessage(Text.translatable("artifact.aura_recovery.quench_infused"), true);
        }
        return true;
    }

    private static ItemStack performFailedQuench(ServerWorld sw, BlockPos pos) {
        List<BlockPos> poolBlocks = collectConnectedPool(sw, pos);
        consumeFluidFromPoolMb(sw, poolBlocks, 200);
        sw.spawnParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 18, 0.3, 0.2, 0.3, 0.03);
        sw.playSound(null, pos, SoundEvents.BLOCK_ANVIL_BREAK, SoundCategory.BLOCKS, 0.75F, 0.8F);
        sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.7F, 0.7F);
        return new ItemStack(Items.IRON_NUGGET, 3);
    }

    private static ItemStack performQuench(ServerWorld sw, BlockPos pos, HotBlankData blank,
                                           CultivationStage stage, boolean creative) {
        int spiritBonus = 0;
        BlockEntity be = sw.getBlockEntity(pos);
        if (be instanceof QuenchingPoolBlockEntity pool && pool.getSpiritPower() > 0) {
            spiritBonus = Math.min(12, 4 + pool.getSpiritPower() / 12);
        }

        int boostedPurity = Math.min(100, blank.purity() + spiritBonus);
        HotBlankData boostedBlank = new HotBlankData(
                blank.materialTier(), blank.stoneGrade(), blank.elementId(), boostedPurity, blank.hits(),
                blank.tipShape(), blank.bodyShape(), blank.hiltShape(), blank.widthBias(),
                blank.temperature(), blank.folds());
        PillGrade finalGrade = boostedBlank.resolveFinalGrade(stage, creative);
        ArtifactData data = new ArtifactData(finalGrade, boostedBlank.elementId(), boostedPurity, boostedBlank.materialTier(), "", "", 0);
        ForgingWeaponType matched = ForgingWeaponType.matchExact(boostedBlank);
        ItemStack sword = FlyingSwordItem.createStack(matched != null ? matched : ForgingWeaponType.FLYING_SWORD, data);

        List<BlockPos> poolBlocks = collectConnectedPool(sw, pos);
        consumeFluidFromPoolMb(sw, poolBlocks, 334);
        if (spiritBonus > 0) {
            for (BlockPos bp : poolBlocks) {
                if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe) {
                    int nextPower = Math.max(0, qbe.getSpiritPower() - 30);
                    qbe.setSpiritInfusion(nextPower, qbe.getWaterTint());
                }
            }
        }

        sw.spawnParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 22, 0.35, 0.25, 0.35, 0.03);
        sw.spawnParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.72, pos.getZ() + 0.5, 16, 0.3, 0.1, 0.3, 0.06);
        sw.spawnParticles(new SpiritAuraParticleEffect(data.accentColor()),
                pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 28 + finalGrade.ordinal() * 6, 0.35, 0.35, 0.35, 0.05);
        sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.8F, 1.15F);
        sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.9F, 1.2F + finalGrade.ordinal() * 0.08F);
        if (finalGrade.ordinal() >= PillGrade.HEAVEN.ordinal()) {
            sw.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 0.5F, 1.35F);
        }
        return sword;
    }

    private static void infuseConnectedPool(ServerWorld sw, BlockPos origin, SpiritStoneData stone) {
        List<BlockPos> poolBlocks = collectConnectedPool(sw, origin);
        int stoneColor = stone.blendColor() & 0xFFFFFF;
        double sizeMult = stone.size().ordinal() == 0 ? 0.6 : (stone.size().ordinal() == 2 ? 1.85 : 1.0);
        double gradeMult = 1.0 + stone.grade().ordinal() * 0.45;
        int gain = Math.max(20, (int) Math.round(35 * sizeMult * gradeMult));

        for (BlockPos bp : poolBlocks) {
            if (sw.getBlockState(bp).get(FLUID_TYPE) != QuenchingPoolBlockEntity.FLUID_WATER) {
                continue;
            }
            if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe) {
                int blended = qbe.getSpiritPower() > 0 ? blendRgb(qbe.getWaterTint(), stoneColor, 0.55F)
                        : blendRgb(QuenchingPoolBlockEntity.DEFAULT_WATER_TINT, stoneColor, 0.65F);
                qbe.setSpiritInfusion(qbe.getSpiritPower() + gain, blended);
            }
        }
        sw.spawnParticles(new SpiritAuraParticleEffect(stoneColor),
                origin.getX() + 0.5, origin.getY() + 0.75, origin.getZ() + 0.5, 22, 0.4, 0.2, 0.4, 0.04);
        sw.playSound(null, origin, SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.BLOCKS, 0.85F, 1.35F);
    }

    public static List<BlockPos> collectConnectedPool(ServerWorld sw, BlockPos start) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && result.size() < MAX_POOL_SCAN) {
            BlockPos cur = queue.poll();
            if (!(sw.getBlockState(cur).getBlock() instanceof QuenchingPoolBlock)) {
                continue;
            }
            result.add(cur);
            for (Direction dir : Direction.Type.HORIZONTAL) {
                BlockPos next = cur.offset(dir);
                if (!visited.contains(next) && sw.getBlockState(next).getBlock() instanceof QuenchingPoolBlock) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return result;
    }

    public static int poolFluidType(ServerWorld sw, List<BlockPos> pool) {
        for (BlockPos bp : pool) {
            if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe) {
                int ft = qbe.getFluidType();
                if (ft != QuenchingPoolBlockEntity.FLUID_EMPTY) {
                    return ft;
                }
            }
        }
        return QuenchingPoolBlockEntity.FLUID_EMPTY;
    }

    public static int totalFluidMb(ServerWorld sw, List<BlockPos> pool) {
        int sum = 0;
        for (BlockPos bp : pool) {
            if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe) {
                sum += qbe.getWaterMb();
            }
        }
        return sum;
    }

    public static int totalLavaMb(ServerWorld sw, List<BlockPos> pool) {
        return poolFluidType(sw, pool) == QuenchingPoolBlockEntity.FLUID_LAVA ? totalFluidMb(sw, pool) : 0;
    }

    public static void consumeFluidFromPoolMb(ServerWorld sw, List<BlockPos> pool, int deltaMb) {
        int fluid = poolFluidType(sw, pool);
        if (fluid == QuenchingPoolBlockEntity.FLUID_EMPTY) {
            return;
        }
        int cur = totalFluidMb(sw, pool);
        setTotalFluidEvenlyMb(sw, pool, fluid, Math.max(0, cur - deltaMb));
    }

    private static void equalizeConnectedPool(ServerWorld sw, BlockPos origin) {
        List<BlockPos> pool = collectConnectedPool(sw, origin);
        if (pool.size() <= 1) {
            return;
        }
        int fluid = poolFluidType(sw, pool);
        int totalMb = totalFluidMb(sw, pool);
        if (fluid == QuenchingPoolBlockEntity.FLUID_EMPTY || totalMb <= 0) {
            return;
        }
        int maxSpirit = 0;
        int spiritTint = fluid == QuenchingPoolBlockEntity.FLUID_LAVA
                ? QuenchingPoolBlockEntity.DEFAULT_LAVA_TINT
                : QuenchingPoolBlockEntity.DEFAULT_WATER_TINT;
        for (BlockPos bp : pool) {
            if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe && qbe.getSpiritPower() > maxSpirit) {
                maxSpirit = qbe.getSpiritPower();
                spiritTint = qbe.getWaterTint();
            }
        }
        setTotalFluidEvenlyMb(sw, pool, fluid, totalMb);
        if (maxSpirit > 0) {
            for (BlockPos bp : pool) {
                if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe && qbe.getSpiritPower() < maxSpirit) {
                    qbe.setSpiritInfusion(maxSpirit, spiritTint);
                }
            }
        }
    }

    private static int addFluidToPoolMb(ServerWorld sw, List<BlockPos> pool, int fluidType, int deltaMb) {
        int maxCap = pool.size() * QuenchingPoolBlockEntity.MAX_WATER_MB;
        int cur = totalFluidMb(sw, pool);
        int toAdd = Math.min(deltaMb, maxCap - cur);
        if (toAdd <= 0) {
            return 0;
        }
        setTotalFluidEvenlyMb(sw, pool, fluidType, cur + toAdd);
        return toAdd;
    }

    private static void setTotalFluidEvenlyMb(ServerWorld sw, List<BlockPos> pool, int fluidType, int newTotalMb) {
        if (pool.isEmpty()) {
            return;
        }
        int base = newTotalMb / pool.size();
        int rem = newTotalMb % pool.size();
        for (int i = 0; i < pool.size(); i++) {
            BlockPos bp = pool.get(i);
            int targetMb = Math.clamp(base + (i < rem ? 1 : 0), 0, QuenchingPoolBlockEntity.MAX_WATER_MB);
            int targetFluid = targetMb <= 0 ? QuenchingPoolBlockEntity.FLUID_EMPTY : fluidType;
            if (sw.getBlockEntity(bp) instanceof QuenchingPoolBlockEntity qbe) {
                qbe.setFluid(targetFluid, targetMb);
            }
            int discreteLevel = targetMb <= 0 ? 0
                    : (targetMb >= QuenchingPoolBlockEntity.MAX_WATER_MB ? 3
                    : Math.max(1, (int) Math.ceil(targetMb * 3.0 / QuenchingPoolBlockEntity.MAX_WATER_MB)));
            BlockState old = sw.getBlockState(bp);
            if (old.get(WATER_LEVEL) != discreteLevel || old.get(FLUID_TYPE) != targetFluid) {
                sw.setBlockState(bp, old.with(WATER_LEVEL, discreteLevel).with(FLUID_TYPE, targetFluid), Block.NOTIFY_ALL);
            }
        }
    }

    private static int blendRgb(int c1, int c2, float t) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }
}
