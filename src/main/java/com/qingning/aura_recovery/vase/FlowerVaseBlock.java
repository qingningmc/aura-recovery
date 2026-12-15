package com.qingning.aura_recovery.vase;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 雅室插花器皿方块（青瓷胆瓶 / 金缮梅瓶 / 玉节竹花筒）：
 * <ul>
 *   <li>右键开启独立正面特写镜头 + 右侧宣纸卷轴背包插花界面；</li>
 *   <li>支持三才花位（主枝 / 客枝 / 衬花）与高低、倾角、朝向自由微调；</li>
 *   <li>插有夜光莲、幽灯菇等发光花草时，花瓶会散发柔和清辉照亮案头。</li>
 * </ul>
 */
public class FlowerVaseBlock extends BlockWithEntity {

    public static final MapCodec<FlowerVaseBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            createSettingsCodec(),
            FlowerVaseStyle.CODEC.fieldOf("style").forGetter(FlowerVaseBlock::style)
    ).apply(instance, FlowerVaseBlock::new));

    public static final EnumProperty<Direction> FACING = HorizontalFacingBlock.FACING;
    public static final BooleanProperty LIT = BooleanProperty.of("lit");

    private static final VoxelShape SHAPE_CELADON = Block.createCuboidShape(4.0, 0.0, 4.0, 12.0, 11.0, 12.0);
    private static final VoxelShape SHAPE_KINTSUGI = Block.createCuboidShape(4.0, 0.0, 4.0, 12.0, 12.0, 12.0);
    private static final VoxelShape SHAPE_BAMBOO = Block.createCuboidShape(4.5, 0.0, 4.5, 11.5, 10.5, 11.5);

    private final FlowerVaseStyle style;

    public FlowerVaseBlock(Settings settings, FlowerVaseStyle style) {
        super(settings);
        this.style = style;
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(LIT, false));
    }

    public FlowerVaseStyle style() {
        return this.style;
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (this.style) {
            case CELADON -> SHAPE_CELADON;
            case KINTSUGI -> SHAPE_KINTSUGI;
            case BAMBOO -> SHAPE_BAMBOO;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getOutlineShape(state, world, pos, context);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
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
        return new FlowerVaseBlockEntity(pos, state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof FlowerVaseBlockEntity be) {
            player.openHandledScreen(be);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof FlowerVaseBlockEntity be) {
            ItemScatterer.spawn(world, pos, be);
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(LIT) && random.nextInt(5) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.35;
            double y = pos.getY() + this.style.mouthY() + 0.25 + random.nextDouble() * 0.25;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.35;
            world.addParticleClient(ParticleTypes.END_ROD, x, y, z, 0.0, 0.008, 0.0);
        }
    }
}
