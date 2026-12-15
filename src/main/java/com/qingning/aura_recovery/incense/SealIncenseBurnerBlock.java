package com.qingning.aura_recovery.incense;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 宣德篆香炉（打香篆专属矮腹宽口双耳炉）：
 * <ul>
 *   <li>宽阔平整的 10×10 银白香灰盘，专为 9×9 无缝立体香篆打造；</li>
 *   <li>手持「篆香」右键置入，再次右键点燃/暂熄；</li>
 *   <li>手持「香篆压印模」右键空炉也可直接进入打香篆界面。</li>
 * </ul>
 */
public class SealIncenseBurnerBlock extends BlockWithEntity {

    public static final MapCodec<SealIncenseBurnerBlock> CODEC = createCodec(SealIncenseBurnerBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape SHAPE = Block.createCuboidShape(1.5, 0.0, 1.5, 14.5, 9.5, 14.5);

    public SealIncenseBurnerBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(LIT, false));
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
        builder.add(FACING, LIT);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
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
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SealIncenseBurnerBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, ModBlockEntities.SEAL_INCENSE_BURNER,
                world.isClient() ? SealIncenseBurnerBlockEntity::clientTick : SealIncenseBurnerBlockEntity::serverTick);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.isOf(ModItems.INCENSE_SEAL_MOLD)) {
            if (world.isClient()) {
                IncenseClientBridge.openScreen();
            }
            return ActionResult.SUCCESS;
        }
        if (stack.isOf(ModItems.SEAL_INCENSE)) {
            if (!world.isClient() && world.getBlockEntity(pos) instanceof SealIncenseBurnerBlockEntity be) {
                if (be.hasSeal()) {
                    player.sendMessage(Text.literal("篆炉内已有香篆，待其燃尽后再置入新篆").withColor(0xFFD8B880), true);
                } else {
                    SealIncenseData data = SealIncenseItem.getData(stack);
                    be.insertSeal(data);
                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    world.playSound(null, pos, SoundEvents.BLOCK_SAND_PLACE, SoundCategory.BLOCKS, 0.7F, 1.2F);
                    player.sendMessage(Text.literal("已置入" + data.scent().displayName() + " · "
                            + data.pattern().displayName() + "篆香，再次右键即可点燃").withColor(0xFFE8D8B0), true);
                    if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                        com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(sp, "craft_incense_seal");
                    }
                }
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof SealIncenseBurnerBlockEntity be) {
            if (!be.hasSeal()) {
                player.sendMessage(Text.literal("炉中尚无香篆：请先用【香篆压印模】打制篆香并置入炉中").withColor(0xFFCBBBA0), true);
                return ActionResult.SUCCESS;
            }
            boolean nowBurning = be.toggleBurning();
            world.playSound(null, pos,
                    nowBurning ? SoundEvents.ITEM_FLINTANDSTEEL_USE : SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS, 0.55F, nowBurning ? 1.25F : 1.05F);
            player.sendMessage(Text.literal(nowBurning ? "篆香已点燃，火星沿纹缓燃……" : "已暂熄篆香")
                    .withColor(nowBurning ? 0xFFFFB86C : 0xFFB0B8C0), true);
        }
        return ActionResult.SUCCESS;
    }
}
