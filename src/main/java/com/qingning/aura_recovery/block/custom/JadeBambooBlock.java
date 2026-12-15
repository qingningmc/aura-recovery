package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.BambooLeaves;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.tick.ScheduledTickView;

/**
 * 幽篁玉节竹：
 * 比原版竹子更粗壮温润的独立竹类植物（8×8px 玉竹节）。
 * <ul>
 *   <li>自然长到顶端的竹节为 {@code natural_top = true}；</li>
 *   <li>若砍断上方竹节露出中段（{@code natural_top = false}），在露天雨天竹腔内部会自动蓄积「墨竹沥」
 *       （{@code has_sap = true}），手持玻璃瓶右键即可收取！</li>
 * </ul>
 */
public class JadeBambooBlock extends Block {

    public static final BooleanProperty NATURAL_TOP = BooleanProperty.of("natural_top");
    public static final BooleanProperty HAS_SAP = BooleanProperty.of("has_sap");
    public static final EnumProperty<BambooLeaves> LEAVES = Properties.BAMBOO_LEAVES;

    private static final VoxelShape SHAPE = createCuboidShape(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);

    public JadeBambooBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState()
                .with(NATURAL_TOP, false)
                .with(HAS_SAP, false)
                .with(LEAVES, BambooLeaves.NONE));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NATURAL_TOP, HAS_SAP, LEAVES);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        // 玩家手动种下时视为截断中段，也可等待自然向上抽节或接雨蓄沥
        return this.getDefaultState().with(NATURAL_TOP, false).with(HAS_SAP, false);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        return below.isOf(this) || below.isIn(BlockTags.DIRT) || below.isOf(Blocks.MOSS_BLOCK) || below.isOf(Blocks.SAND);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView,
                                                   BlockPos pos, Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, Random random) {
        if (direction == Direction.DOWN && !state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        // 上方若是另一节玉节竹，本节必定不是自然顶端且无法顶部蓄沥
        if (direction == Direction.UP && neighborState.isOf(this)) {
            return state.with(NATURAL_TOP, false).with(HAS_SAP, false);
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return !state.get(HAS_SAP);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(NATURAL_TOP)) {
            return;
        }
        // 截断竹节在露天雨天蓄积墨竹沥
        if (!state.get(HAS_SAP) && world.isRaining() && world.isAir(pos.up()) && world.isSkyVisible(pos.up())) {
            if (random.nextInt(3) == 0) {
                world.setBlockState(pos, state.with(HAS_SAP, true), Block.NOTIFY_LISTENERS);
            }
        }
    }

    @Override
    public void precipitationTick(BlockState state, World world, BlockPos pos, Biome.Precipitation precipitation) {
        if (!world.isClient() && precipitation == Biome.Precipitation.RAIN
                && !state.get(NATURAL_TOP) && !state.get(HAS_SAP)
                && world.isAir(pos.up()) && world.isSkyVisible(pos.up())) {
            if (world.getRandom().nextInt(4) == 0) {
                world.setBlockState(pos, state.with(HAS_SAP, true), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!state.get(HAS_SAP) || !stack.isOf(Items.GLASS_BOTTLE)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (!world.isClient()) {
            world.setBlockState(pos, state.with(HAS_SAP, false), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1.0F, 1.15F);
            if (!player.getAbilities().creativeMode) {
                stack.decrement(1);
            }
            ItemStack sap = new ItemStack(ModItems.INK_BAMBOO_SAP, 1);
            if (!player.getInventory().insertStack(sap)) {
                player.dropItem(sap, false);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(HAS_SAP) && random.nextInt(8) == 0) {
            double x = pos.getX() + 0.35 + random.nextDouble() * 0.3;
            double y = pos.getY() + 1.02;
            double z = pos.getZ() + 0.35 + random.nextDouble() * 0.3;
            world.addParticleClient(new SpiritAuraParticleEffect(0x2D7A68), x, y, z, 0.0, 0.018, 0.0);
        }
    }
}
