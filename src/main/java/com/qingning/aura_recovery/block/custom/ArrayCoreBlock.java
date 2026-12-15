package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.ArrayCoreBlockEntity;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 阵眼阵盘方块：
 * <ul>
 *   <li>手持五行灵石右键可往阵眼充能（每颗 +600 灵能）；</li>
 *   <li>空手或手持灵笔右键可「点睛起阵 / 收阵」。</li>
 * </ul>
 */
public class ArrayCoreBlock extends BlockWithEntity {

    public static final MapCodec<ArrayCoreBlock> CODEC = createCodec(ArrayCoreBlock::new);
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 5.0, 14.0);

    public ArrayCoreBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(LIT, false));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ArrayCoreBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() ? null : validateTicker(type, ModBlockEntities.ARRAY_CORE,
                (w, p, s, be) -> be.tick(w, p, s));
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof SpiritStoneItem) {
            if (!world.isClient() && world.getBlockEntity(pos) instanceof ArrayCoreBlockEntity core) {
                var data = SpiritStoneItem.getData(stack);
                int charge = Math.max(200, Math.round(ArrayCoreBlockEntity.ENERGY_PER_STONE
                        * data.size().multiplier() * data.grade().potencyMultiplier()));
                if (core.addEnergy(charge)) {
                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.7F, 1.3F);
                    player.sendMessage(Text.translatable("formation.aura_recovery.energy_added",
                            core.getEnergy(), ArrayCoreBlockEntity.MAX_ENERGY), true);
                } else {
                    player.sendMessage(Text.translatable("formation.aura_recovery.energy_full"), true);
                }
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp
                && world.getBlockEntity(pos) instanceof ArrayCoreBlockEntity core) {
            core.toggleActivation(sw, sp);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && world instanceof ServerWorld sw && world.getBlockEntity(pos) instanceof ArrayCoreBlockEntity core) {
            core.deactivate(sw, false);
        }
        return super.onBreak(world, pos, state, player);
    }
}
