package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.compendium.CompendiumUnlockTracker;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 青崖残碑：散落于青崖剑冢与封脉古洞前的风化石碑，承载青崖古宗末法封脉的往事。
 * <ul>
 *   <li>variant 0：陆青崖封脉主碑（立于九锁封脉古洞前）；</li>
 *   <li>variant 1：青崖山门旧刻；</li>
 *   <li>variant 2：断剑冢铭文；</li>
 *   <li>variant 3：守脉弟子绝笔。</li>
 * </ul>
 */
public class AzureCliffSteleBlock extends HorizontalFacingBlock {

    public static final MapCodec<AzureCliffSteleBlock> CODEC = createCodec(AzureCliffSteleBlock::new);
    public static final IntProperty VARIANT = IntProperty.of("variant", 0, 3);
    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0, 0.0, 4.0, 14.0, 16.0, 12.0);

    public AzureCliffSteleBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.SOUTH)
                .with(VARIANT, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, VARIANT);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(VARIANT, 0);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity sp && world instanceof ServerWorld sw) {
            int variant = state.get(VARIANT);
            sp.sendMessage(Text.translatable("block.aura_recovery.azure_cliff_stele.header." + variant)
                    .withColor(0xFF9EE8D8), false);
            sp.sendMessage(Text.translatable("block.aura_recovery.azure_cliff_stele.body." + variant)
                    .withColor(0xFFDCE7EA), false);

            sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.6F, 0.85F);
            sw.spawnParticles(new SpiritAuraParticleEffect(SpiritElement.GOLD.color()),
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    10, 0.35, 0.4, 0.35, 0.01);

            com.qingning.aura_recovery.compendium.CompendiumData.unlockNode(sp, "azure_cliff_chronicle", false);
        }
        return ActionResult.SUCCESS;
    }
}
