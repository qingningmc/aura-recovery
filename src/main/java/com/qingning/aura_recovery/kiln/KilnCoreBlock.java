package com.qingning.aura_recovery.kiln;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 宋式瓷窑成窑后的中央渲染核心方块（位于 3×3×3 窑膛正中心 `(cx, baseY+1, cz)`）：
 * <ul>
 *   <li>使用合法范围 `[-16..32]` 的单个 Blockbench 兼容整体模型，完整渲染整座 3×3×3 拱顶馒头瓷窑与烟囱；</li>
 *   <li>无独立物品形态，成窑时自动生成、破窑时自动清除。</li>
 * </ul>
 */
public class KilnCoreBlock extends Block {

    public static final MapCodec<KilnCoreBlock> CODEC = createCodec(KilnCoreBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape CORE_SHAPE = Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public KilnCoreBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(LIT, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return CORE_SHAPE;
    }

    @Override
    protected int getOpacity(BlockState state) {
        return 0;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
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
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        BlockPos controllerPos = pos.down().offset(state.get(FACING));
        BlockState controllerState = world.getBlockState(controllerPos);
        if (controllerState.getBlock() instanceof CeramicKilnBlock kilnBlock) {
            return kilnBlock.openKilnFromPart(controllerState, world, controllerPos, player);
        }
        return ActionResult.PASS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            BlockPos controllerPos = pos.down().offset(state.get(FACING));
            CeramicKilnBlock.unformKiln(world, controllerPos, pos);
        }
        return super.onBreak(world, pos, state, player);
    }
}
