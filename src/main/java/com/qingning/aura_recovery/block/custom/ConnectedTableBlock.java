package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

/**
 * 多形态智能拼接古风【木案】：
 * <ul>
 *   <li>桌面齐平于标准 1 格高度（Y = 14..16），上方摆放任何器物、古琴或四象限桌面摆件均严丝合缝无悬空；</li>
 *   <li>四边束腰雕花牙板（NORTH/EAST/SOUTH/WEST）仅在最外侧边缘生成；</li>
 *   <li>四脚榫卯案腿（LEG_NW/NE/SW/SE）采用 {@code (!adj1 && !adj2) || (adj1 && adj2 && !diag)} 判定，
 *       完美兼容 1×1 方几、1×N 长案、2×2 大方桌、L 形转角案、T 形与十字异形拼接，中间绝无多余桌腿！</li>
 * </ul>
 */
public class ConnectedTableBlock extends Block {

    public static final MapCodec<ConnectedTableBlock> CODEC = createCodec(ConnectedTableBlock::new);

    public static final BooleanProperty NORTH = Properties.NORTH;
    public static final BooleanProperty EAST = Properties.EAST;
    public static final BooleanProperty SOUTH = Properties.SOUTH;
    public static final BooleanProperty WEST = Properties.WEST;

    public static final BooleanProperty LEG_NW = BooleanProperty.of("leg_nw");
    public static final BooleanProperty LEG_NE = BooleanProperty.of("leg_ne");
    public static final BooleanProperty LEG_SW = BooleanProperty.of("leg_sw");
    public static final BooleanProperty LEG_SE = BooleanProperty.of("leg_se");

    private static final VoxelShape TOP_SHAPE = Block.createCuboidShape(0.0, 14.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_LEG_NW = Block.createCuboidShape(0.5, 0.0, 0.5, 3.0, 14.0, 3.0);
    private static final VoxelShape SHAPE_LEG_NE = Block.createCuboidShape(13.0, 0.0, 0.5, 15.5, 14.0, 3.0);
    private static final VoxelShape SHAPE_LEG_SW = Block.createCuboidShape(0.5, 0.0, 13.0, 3.0, 14.0, 15.5);
    private static final VoxelShape SHAPE_LEG_SE = Block.createCuboidShape(13.0, 0.0, 13.0, 15.5, 14.0, 15.5);
    private static final VoxelShape[] SHAPES = new VoxelShape[16];

    static {
        for (int mask = 0; mask < 16; mask++) {
            VoxelShape s = TOP_SHAPE;
            if ((mask & 1) != 0) s = VoxelShapes.union(s, SHAPE_LEG_NW);
            if ((mask & 2) != 0) s = VoxelShapes.union(s, SHAPE_LEG_NE);
            if ((mask & 4) != 0) s = VoxelShapes.union(s, SHAPE_LEG_SW);
            if ((mask & 8) != 0) s = VoxelShapes.union(s, SHAPE_LEG_SE);
            SHAPES[mask] = s;
        }
    }

    public ConnectedTableBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(NORTH, false)
                .with(EAST, false)
                .with(SOUTH, false)
                .with(WEST, false)
                .with(LEG_NW, true)
                .with(LEG_NE, true)
                .with(LEG_SW, true)
                .with(LEG_SE, true));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, LEG_NW, LEG_NE, LEG_SW, LEG_SE);
    }

    private BlockState computeConnections(WorldView world, BlockPos pos) {
        boolean n = world.getBlockState(pos.north()).isOf(this);
        boolean e = world.getBlockState(pos.east()).isOf(this);
        boolean s = world.getBlockState(pos.south()).isOf(this);
        boolean w = world.getBlockState(pos.west()).isOf(this);

        boolean nw = world.getBlockState(pos.north().west()).isOf(this);
        boolean ne = world.getBlockState(pos.north().east()).isOf(this);
        boolean sw = world.getBlockState(pos.south().west()).isOf(this);
        boolean se = world.getBlockState(pos.south().east()).isOf(this);

        boolean legNw = (!n && !w) || (n && w && !nw);
        boolean legNe = (!n && !e) || (n && e && !ne);
        boolean legSw = (!s && !w) || (s && w && !sw);
        boolean legSe = (!s && !e) || (s && e && !se);

        return getDefaultState()
                .with(NORTH, n)
                .with(EAST, e)
                .with(SOUTH, s)
                .with(WEST, w)
                .with(LEG_NW, legNw)
                .with(LEG_NE, legNe)
                .with(LEG_SW, legSw)
                .with(LEG_SE, legSe);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return computeConnections(ctx.getWorld(), ctx.getBlockPos());
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction.getAxis().isHorizontal()) {
            return computeConnections(world, pos);
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int mask = (state.get(LEG_NW) ? 1 : 0)
                | (state.get(LEG_NE) ? 2 : 0)
                | (state.get(LEG_SW) ? 4 : 0)
                | (state.get(LEG_SE) ? 8 : 0);
        return SHAPES[mask];
    }
}
