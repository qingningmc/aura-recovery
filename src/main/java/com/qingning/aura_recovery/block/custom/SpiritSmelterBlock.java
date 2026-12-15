package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.SpiritSmelterBlockEntity;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 熔灵炉（双重形态）：
 * <ol>
 *   <li>单摆形态：本模组专属的「真·修仙熔炉」，右键添燃料后可高速熔炼原矿与食材，亦可直接简易熔炼灵胚；</li>
 *   <li>多方块成阵形态：置入 3×3×3「玄石炉砖 + 铁栅栏 + 2×2 玄石灵池」火膛核心，以「炼器灵锤」敲击成阵！
 *       顶部 2×2 岩浆池负责 Q 键投料熔炼，炉芯添燃料烘烤可大幅提速并提升灵胚纯度！</li>
 * </ol>
 */
public class SpiritSmelterBlock extends BlockWithEntity {

    public static final MapCodec<SpiritSmelterBlock> CODEC = createCodec(SpiritSmelterBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    public record MultiblockMatch(List<BlockPos> bricks, List<BlockPos> pools) {
    }

    public SpiritSmelterBlock(Settings settings) {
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
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritSmelterBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() ? null : validateTicker(type, ModBlockEntities.SPIRIT_SMELTER,
                (w, p, s, be) -> be.tick(w, p, s));
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        // 仅手持「炼器灵锤」时敲击校验/成阵；其余情况全部直接打开标准熔炉 HUD 界面！
        if (stack.isOf(ModItems.REFINING_HAMMER)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                tryFormMultiblock(sw, pos, player);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof SpiritSmelterBlockEntity smelter) {
            player.openHandledScreen(smelter);
        }
        return ActionResult.SUCCESS;
    }

    /**
     * 校验以 {@code corePos} 为前排炉口（第 1 层前中）的 3×3×3「炉灶式」多方块炼器炉结构
     * （自动适配 4 朝向 × 左右镜像共 8 种摆法）：
     * <ul>
     *   <li>第 1 层（与炉芯同高）：8 块玄石炉砖 + 前中熔灵炉芯；</li>
     *   <li>第 2 层（腰高熔池）：后/左 L 形 5 块玄石炉砖 + 前右 2×2 玄石灵池；</li>
     *   <li>第 3 层（背后护墙）：后/左 L 形 5 块玄石炉砖，前右 2×2 敞开便于直接平视投料！</li>
     * </ul>
     */
    public static @Nullable MultiblockMatch matchMultiblock(World world, BlockPos corePos) {
        if (!world.getBlockState(corePos).isOf(ModBlocks.SPIRIT_SMELTER)) {
            return null;
        }
        for (Direction front : Direction.Type.HORIZONTAL) {
            Direction rightBase = front.rotateYClockwise();
            for (int mirror : new int[]{1, -1}) {
                MultiblockMatch match = checkOrientation(world, corePos, front, rightBase, mirror);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static @Nullable MultiblockMatch checkOrientation(World world, BlockPos corePos,
                                                              Direction front, Direction rightBase, int mirror) {
        // corePos 位于第 1 层前排中央 (lx=0, ly=0, lz=1)，反推 3×3 底座中心 centerPos = (0, 0, 0)
        BlockPos centerPos = offsetLocal(corePos, front, rightBase, 0, 0, -1);
        List<BlockPos> bricks = new ArrayList<>(18);
        List<BlockPos> pools = new ArrayList<>(4);

        for (int ly = 0; ly <= 2; ly++) {
            for (int lx = -1; lx <= 1; lx++) {
                for (int lz = -1; lz <= 1; lz++) {
                    BlockPos p = offsetLocal(centerPos, front, rightBase, lx * mirror, ly, lz);
                    BlockState bs = world.getBlockState(p);
                    if (ly == 0) {
                        if (lx == 0 && lz == 1) {
                            if (!bs.isOf(ModBlocks.SPIRIT_SMELTER)) return null;
                        } else {
                            if (!bs.isOf(ModBlocks.SPIRIT_FURNACE_BRICKS)) return null;
                            bricks.add(p);
                        }
                    } else if (ly == 1) {
                        if (lz == -1 || lx == -1) {
                            if (!bs.isOf(ModBlocks.SPIRIT_FURNACE_BRICKS)) return null;
                            bricks.add(p);
                        } else {
                            if (!bs.isOf(ModBlocks.QUENCHING_POOL)) return null;
                            pools.add(p);
                        }
                    } else {
                        if (lz == -1 || lx == -1) {
                            if (!bs.isOf(ModBlocks.SPIRIT_FURNACE_BRICKS)) return null;
                            bricks.add(p);
                        }
                    }
                }
            }
        }
        return new MultiblockMatch(bricks, pools);
    }

    private static BlockPos offsetLocal(BlockPos origin, Direction front, Direction right, int lx, int ly, int lz) {
        int dx = right.getOffsetX() * lx + front.getOffsetX() * lz;
        int dz = right.getOffsetZ() * lx + front.getOffsetZ() * lz;
        return origin.add(dx, ly, dz);
    }

    public static void tryFormNearbyMultiblock(World world, BlockPos clickedPos, PlayerEntity player) {
        if (!(world instanceof ServerWorld sw)) {
            return;
        }
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos candidate = clickedPos.add(dx, dy, dz);
                    if (sw.getBlockState(candidate).isOf(ModBlocks.SPIRIT_SMELTER)) {
                        tryFormMultiblock(sw, candidate, player);
                        return;
                    }
                }
            }
        }
        player.sendMessage(Text.translatable("artifact.aura_recovery.multiblock_no_core"), true);
    }

    public static boolean tryFormMultiblock(ServerWorld sw, BlockPos corePos, @Nullable PlayerEntity player) {
        MultiblockMatch match = matchMultiblock(sw, corePos);
        if (match == null) {
            if (player != null) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.multiblock_incomplete"), true);
            }
            return false;
        }
        for (BlockPos brickPos : match.bricks()) {
            BlockState bs = sw.getBlockState(brickPos);
            if (bs.isOf(ModBlocks.SPIRIT_FURNACE_BRICKS) && !bs.get(SpiritFurnaceBricksBlock.FORMED)) {
                sw.setBlockState(brickPos, bs.with(SpiritFurnaceBricksBlock.FORMED, true), Block.NOTIFY_ALL);
            }
        }
        if (sw.getBlockEntity(corePos) instanceof SpiritSmelterBlockEntity smelter) {
            smelter.setFormed(true);
        }
        sw.playSound(null, corePos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 0.9F, 0.85F);
        sw.playSound(null, corePos, SoundEvents.ENTITY_BLAZE_AMBIENT, SoundCategory.BLOCKS, 0.7F, 0.9F);
        sw.spawnParticles(ParticleTypes.FLAME, corePos.getX() + 0.5, corePos.getY() + 1.5, corePos.getZ() + 0.5,
                36, 0.8, 0.4, 0.8, 0.04);
        sw.spawnParticles(new SpiritAuraParticleEffect(0xFF8C2A),
                corePos.getX() + 0.5, corePos.getY() + 1.2, corePos.getZ() + 0.5, 30, 0.9, 0.5, 0.9, 0.05);
        if (player != null) {
            player.sendMessage(Text.translatable("artifact.aura_recovery.multiblock_formed"), true);
            if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(sp, "seek_refinery_multiblock");
            }
        }
        return true;
    }

    public static void clearNearbyFormedBricks(ServerWorld sw, BlockPos corePos) {
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = corePos.add(dx, dy, dz);
                    BlockState bs = sw.getBlockState(p);
                    if (bs.isOf(ModBlocks.SPIRIT_FURNACE_BRICKS) && bs.get(SpiritFurnaceBricksBlock.FORMED)) {
                        sw.setBlockState(p, bs.with(SpiritFurnaceBricksBlock.FORMED, false), Block.NOTIFY_ALL);
                    }
                }
            }
        }
    }

    public static @Nullable SpiritSmelterBlockEntity findFormedCoreForPool(ServerWorld sw, BlockPos poolPos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos candidate = poolPos.add(dx, -1, dz);
                if (sw.getBlockEntity(candidate) instanceof SpiritSmelterBlockEntity smelter && smelter.isFormed()) {
                    return smelter;
                }
            }
        }
        return null;
    }
}
