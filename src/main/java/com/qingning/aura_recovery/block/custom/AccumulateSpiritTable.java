package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.AccumulateSpiritTableEntity;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.stream.Stream;

public class AccumulateSpiritTable extends BlockWithEntity implements BlockEntityProvider {

    public static final MapCodec<AccumulateSpiritTable> CODEC = createCodec(AccumulateSpiritTable::new);

  public static final VoxelShape SHAPE = Stream.of(
          Block.createCuboidShape(1, 0, 0, 2, 9, 16),
          Block.createCuboidShape(14, 0, 0, 15, 9, 16),
          Block.createCuboidShape(14.9, 0, 2, 15.4, 9, 14),
          Block.createCuboidShape(0.5000000000000003, 0, 2, 1, 9, 14),
          Block.createCuboidShape(0, 0, 1, 16, 9, 2),
          Block.createCuboidShape(2, 0, 0.5, 14, 9, 1),
          Block.createCuboidShape(2, 0, 15, 14, 9, 15.5),
          Block.createCuboidShape(0, 0, 14, 16, 9, 15),
          Block.createCuboidShape(2, 0, 2, 14, 7, 4),
          Block.createCuboidShape(2, 0, 4, 4, 7, 12),
          Block.createCuboidShape(12, 0, 4, 14, 7, 12),
          Block.createCuboidShape(4, 0, 4, 6, 5, 12),
          Block.createCuboidShape(6, 0, 10, 10, 5, 12),
          Block.createCuboidShape(6, 0, 6, 10, 2, 10),
          Block.createCuboidShape(6, 0, 4, 10, 5, 6),
          Block.createCuboidShape(10, 0, 4, 12, 5, 12),
          Block.createCuboidShape(2, 0, 12, 14, 7, 14)
  ).reduce((v1, v2) -> VoxelShapes.combineAndSimplify(v1, v2, BooleanBiFunction.OR)).get();



    public AccumulateSpiritTable(Settings settings) {
        super(settings);
    }

    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {

        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new AccumulateSpiritTableEntity(pos, state);
    }


    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        // 注意：这里拿不到方块实体。1.21.6+ 的调用顺序是
        // WorldChunk#setBlockState -> BlockEntity#onBlockReplaced(散落内容物) -> removeBlockEntity -> onStateReplaced，
        // 所以 world.getBlockEntity(pos) 此刻恒为 null。内容物由 BlockEntity#onBlockReplaced 的默认实现
        // （本实体实现了 Inventory）负责散落，这里只做原版的比较器更新，与原版箱子/木桶一致。
        ItemScatterer.onStateReplaced(state, world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()){
            NamedScreenHandlerFactory screenHandlerFactory = (AccumulateSpiritTableEntity) world.getBlockEntity(pos);
            if (screenHandlerFactory != null) {
                player.openHandledScreen(screenHandlerFactory);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, ModBlockEntities.ACCUMULATE_SPIRIT_TABLE,(
                (world1, pos, state1, blockEntity) -> blockEntity.tick(world1, pos, state1)));
    }



}
