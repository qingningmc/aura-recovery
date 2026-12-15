package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import org.jspecify.annotations.Nullable;

/**
 * 中式古建通用四向瓦构件方块（斜瓦 / 正脊瓦 / 飞檐翘角 / 鸱吻脊兽）：
 * 支持按玩家朝向自动旋转摆放，并根据 {@code shapeKind} 提供贴合轮廓的碰撞箱。
 */
public class RoofOrnamentBlock extends HorizontalFacingBlock {

    public static final MapCodec<RoofOrnamentBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("shape_kind").orElse("ridge").forGetter(b -> b.shapeKind),
            createSettingsCodec()
    ).apply(instance, RoofOrnamentBlock::new));

    private static final VoxelShape SHAPE_SLOPED = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);
    private static final VoxelShape SHAPE_RIDGE = Block.createCuboidShape(2.0, 0.0, 0.0, 14.0, 10.0, 16.0);
    private static final VoxelShape SHAPE_RIDGE_EW = Block.createCuboidShape(0.0, 0.0, 2.0, 16.0, 10.0, 14.0);
    private static final VoxelShape SHAPE_EAVE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 12.0, 16.0);
    private static final VoxelShape SHAPE_FINIAL = Block.createCuboidShape(3.0, 0.0, 3.0, 13.0, 15.0, 13.0);

    private final String shapeKind;

    public RoofOrnamentBlock(String shapeKind, Settings settings) {
        super(settings);
        this.shapeKind = shapeKind;
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (this.shapeKind) {
            case "sloped" -> SHAPE_SLOPED;
            case "eave" -> SHAPE_EAVE;
            case "finial" -> SHAPE_FINIAL;
            default -> {
                Direction dir = state.get(FACING);
                yield (dir == Direction.EAST || dir == Direction.WEST) ? SHAPE_RIDGE_EW : SHAPE_RIDGE;
            }
        };
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }
}
