package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.custom.ArrayCoreBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.ArrayInkBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 灵墨阵纹薄层方块：
 * <ul>
 *   <li>由灵笔在任意完整方块表面直接落墨生成，内部承载 16×16 子像素画布；</li>
 *   <li>手持五行灵石右键可将灵石镶嵌为「阵脚节点」，潜行右键或破坏方块时归还灵石；</li>
 *   <li>若处于运转阵法中而被破坏，会立刻通知关联阵眼破阵。</li>
 * </ul>
 */
public class ArrayInkBlock extends BlockWithEntity {

    public static final MapCodec<ArrayInkBlock> CODEC = createCodec(ArrayInkBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public ArrayInkBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ArrayInkBlockEntity(pos, state);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof SpiritStoneItem) {
            if (!world.isClient() && world.getBlockEntity(pos) instanceof ArrayInkBlockEntity ink) {
                SpiritElement el = SpiritStoneItem.getData(stack).dominantElement();
                if (el == null) {
                    el = SpiritElement.WOOD;
                }
                SpiritElement prev = ink.getNodeElement();
                if (prev != null) {
                    ItemStack prevStack = ArrayInkBlockEntity.spiritStoneStackFor(prev);
                    if (!prevStack.isEmpty() && !player.isCreative()) {
                        ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, prevStack);
                    }
                }
                ink.setNodeElement(el);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, SoundCategory.BLOCKS, 0.7F, 1.3F);
                player.sendMessage(Text.translatable("formation.aura_recovery.node_placed",
                        Text.translatable(el.translationKey())), true);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player.isSneaking() && !world.isClient() && world.getBlockEntity(pos) instanceof ArrayInkBlockEntity ink) {
            SpiritElement prev = ink.getNodeElement();
            if (prev != null) {
                ItemStack prevStack = ArrayInkBlockEntity.spiritStoneStackFor(prev);
                ink.setNodeElement(null);
                if (!prevStack.isEmpty() && !player.isCreative()) {
                    ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, prevStack);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, SoundCategory.BLOCKS, 0.65F, 1.2F);
                return ActionResult.SUCCESS;
            }
        }
        return ActionResult.PASS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof ArrayInkBlockEntity ink) {
            SpiritElement node = ink.getNodeElement();
            if (node != null && !player.isCreative()) {
                ItemStack drop = ArrayInkBlockEntity.spiritStoneStackFor(node);
                if (!drop.isEmpty()) {
                    ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, drop);
                }
            }
            BlockPos corePos = ink.getLinkedCorePos();
            if (corePos != null && world.getBlockEntity(corePos) instanceof ArrayCoreBlockEntity core) {
                core.onInkBroken(world, pos);
            }
        }
        return super.onBreak(world, pos, state, player);
    }
}
