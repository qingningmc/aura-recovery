package com.qingning.aura_recovery.tea;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 案头摆放的 3D【点茶盏】方块：
 * <ul>
 *   <li>根据建盏釉色（乌金 / 兔毫 / 曜变）呈现对应 3D 建盏建模；</li>
 *   <li>通过 {@link com.qingning.aura_recovery.tea.client.PlacedTeaBowlBlockEntityRenderer} 在雪沫茶面上实时绘制玩家亲笔手绘的 16×16 茶百戏；</li>
 *   <li>普通右键完整拾回（保留茶画），潜行右键可直接伏案品茗并返还空建盏。</li>
 * </ul>
 */
public class PlacedTeaBowlBlock extends BlockWithEntity {

    public static final MapCodec<PlacedTeaBowlBlock> CODEC = createCodec(PlacedTeaBowlBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalFacingBlock.FACING;
    public static final EnumProperty<TeaBowlStyle> STYLE = EnumProperty.of("style", TeaBowlStyle.class);

    private static final VoxelShape SHAPE = Block.createCuboidShape(4.0, 0.0, 4.0, 12.0, 5.5, 12.0);

    public PlacedTeaBowlBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(STYLE, TeaBowlStyle.BLACK));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, STYLE);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PlacedTeaBowlBlockEntity(pos, state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(pos) instanceof PlacedTeaBowlBlockEntity be)) {
            return ActionResult.PASS;
        }
        WhiskedTeaData data = be.getTeaData();
        if (player.isSneaking() && world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
            // 潜行右键：伏案品茗并返还空建盏
            WhiskedTeaBowlItem.applyTeaDrinkEffects(sw, sp, data);
            world.removeBlock(pos, false);
            if (!player.isCreative()) {
                ItemStack empty = new ItemStack(data.bowlStyle().emptyBowlItem());
                if (!player.getInventory().insertStack(empty)) {
                    player.dropItem(empty, false);
                }
            }
            return ActionResult.SUCCESS;
        }

        // 普通右键：完整拾回点茶盏（保留自由手绘茶百戏）
        ItemStack stack = WhiskedTeaBowlItem.createStack(data);
        world.removeBlock(pos, false);
        world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.55F, 1.25F);
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && !player.isCreative()
                && world.getBlockEntity(pos) instanceof PlacedTeaBowlBlockEntity be) {
            ItemStack drop = WhiskedTeaBowlItem.createStack(be.getTeaData());
            world.spawnEntity(new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, drop));
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        // 氤氲热茶轻烟
        if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.14;
            double y = pos.getY() + 0.34;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.14;
            world.addParticleClient(ParticleTypes.SMOKE, x, y, z, 0.0, 0.014, 0.0);
        }
        if (state.get(STYLE) == TeaBowlStyle.YOBEN && random.nextInt(14) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            double y = pos.getY() + 0.32;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            world.addParticleClient(ParticleTypes.END_ROD, x, y, z, 0.0, 0.008, 0.0);
        }
    }
}
