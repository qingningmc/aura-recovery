package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem;
import com.qingning.aura_recovery.planting.HerbAge;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 修仙野生与灵田培育灵草方块：
 * <ul>
 *   <li>种在【蕴灵沃土】上时支持药渣追肥、查看年份；</li>
 *   <li>对十年份及以上灵草【潜行右键】可直接温和采收对应年份灵草并保留幼苗（也支持左键敲碎掉落年份灵草）！</li>
 * </ul>
 */
public class SpiritHerbBlock extends PlantBlock {

    public static final MapCodec<SpiritHerbBlock> CODEC = createCodec(SpiritHerbBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 13.0, 14.0);

    public SpiritHerbBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends PlantBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return super.canPlantOnTop(floor, world, pos)
                || floor.isOf(ModBlocks.SPIRIT_SOIL)
                || floor.isOf(Blocks.SNOW_BLOCK)
                || floor.isOf(Blocks.POWDER_SNOW)
                || floor.isOf(Blocks.NETHERRACK)
                || floor.isOf(Blocks.SOUL_SOIL)
                || floor.isIn(BlockTags.TERRACOTTA)
                || floor.isIn(BlockTags.SAND);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        BlockPos belowPos = pos.down();
        BlockState below = world.getBlockState(belowPos);
        if (below.isOf(ModBlocks.SPIRIT_SOIL)) {
            // 潜行空手右键十年份以上灵草：留根采收（收获年份灵草，灵苗回到凡株继续生长！）
            if (player.isSneaking() && stack.isEmpty()) {
                HerbAge age = SpiritSoilBlock.ageFromNurture(below.get(SpiritSoilBlock.NURTURE));
                if (age != HerbAge.WILD) {
                    if (!world.isClient()) {
                        ItemStack drop = SpiritHerbBlockItem.createAgedStack(this.asItem(), 1, age);
                        if (!player.getInventory().insertStack(drop)) {
                            ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                        }
                        world.setBlockState(belowPos, below.with(SpiritSoilBlock.NURTURE, 0), Block.NOTIFY_ALL);
                        world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 0.9F, 1.15F);
                    }
                    return ActionResult.SUCCESS;
                }
            }
            if (SpiritSoilBlock.tryFertilizeOrInspect(world, belowPos, below, player, hand)) {
                return ActionResult.SUCCESS;
            }
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && world instanceof ServerWorld sw) {
            BlockPos belowPos = pos.down();
            BlockState below = sw.getBlockState(belowPos);
            if (below.isOf(ModBlocks.SPIRIT_SOIL)) {
                HerbAge age = SpiritSoilBlock.ageFromNurture(below.get(SpiritSoilBlock.NURTURE));
                sw.setBlockState(belowPos, below.with(SpiritSoilBlock.NURTURE, 0), Block.NOTIFY_ALL);
                if (age != HerbAge.WILD && !player.isCreative()) {
                    ItemStack agedDrop = SpiritHerbBlockItem.createAgedStack(this.asItem(), 1, age);
                    ItemScatterer.spawn(sw, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, agedDrop);
                    // 直接替换为空气以防普通战利品表再额外掉一株凡株
                    sw.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                    return state;
                }
            }
        }
        return super.onBreak(world, pos, state, player);
    }
}
