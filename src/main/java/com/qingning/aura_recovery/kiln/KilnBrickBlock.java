package com.qingning.aura_recovery.kiln;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 耐火窑砖：
 * <ul>
 *   <li>未成窑时为古朴宋式耐火砖方块，可自由堆砌；</li>
 *   <li>组成 3×3×3 宋式瓷窑后切换为 {@code formed=true}：自身隐去砖块网格、改由中央 {@link KilnCoreBlock} 统一渲染整座 3×3×3 窑体模型，
 *       同时按所在部位保持精准的圆拱/门眉/底座碰撞箱，右键任意部位均可打开瓷窑界面！</li>
 * </ul>
 */
public class KilnBrickBlock extends Block {

    public static final MapCodec<KilnBrickBlock> CODEC = createCodec(KilnBrickBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.of("formed");
    public static final EnumProperty<KilnPartShape> PART_SHAPE = EnumProperty.of("part_shape", KilnPartShape.class);

    public KilnBrickBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FORMED, false)
                .with(PART_SHAPE, KilnPartShape.FULL));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FORMED, PART_SHAPE);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (!state.get(FORMED)) {
            return VoxelShapes.fullCube();
        }
        return state.get(PART_SHAPE).shape();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getOutlineShape(state, world, pos, context);
    }

    @Override
    protected int getOpacity(BlockState state) {
        return state.get(FORMED) ? 0 : 15;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return state.get(FORMED);
    }

    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return state.get(FORMED) ? 1.0F : super.getAmbientOcclusionLightLevel(state, world, pos);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!state.get(FORMED)) {
            return ActionResult.PASS;
        }
        BlockPos controllerPos = CeramicKilnBlock.findNearbyController(world, pos);
        if (controllerPos != null) {
            BlockState controllerState = world.getBlockState(controllerPos);
            if (controllerState.getBlock() instanceof CeramicKilnBlock kilnBlock) {
                return kilnBlock.openKilnFromPart(controllerState, world, controllerPos, player);
            }
        }
        return ActionResult.PASS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && state.get(FORMED)) {
            BlockPos controllerPos = CeramicKilnBlock.findNearbyController(world, pos);
            if (controllerPos != null) {
                CeramicKilnBlock.unformKiln(world, controllerPos, pos);
            }
        }
        return super.onBreak(world, pos, state, player);
    }
}
