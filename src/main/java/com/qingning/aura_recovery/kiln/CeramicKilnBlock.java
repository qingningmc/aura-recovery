package com.qingning.aura_recovery.kiln;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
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
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 宋式 3×3×3 馒头瓷窑主控方块（瓷窑窑门）：
 * <ul>
 *   <li>搭建方式：底层 3×3（正前中为本方块，其余 8 格为耐火窑砖）；中层 3×3（外圈 8 格耐火窑砖，中心留空作窑膛）；
 *       顶层 3×3（外圈 8 格耐火窑砖，中心留空作烟道）；</li>
 *   <li>右键成型：全窑 24 块耐火窑砖自动切换为贴合轮廓碰撞箱，中心生成 {@link KilnCoreBlock} 渲染整座 3×3×3 宋式瓷窑模型！</li>
 *   <li>成型后右键任意窑体部位均可打开宋韵瓷窑烧制界面；破坏任意部位则无损解体。</li>
 * </ul>
 */
public class CeramicKilnBlock extends BlockWithEntity {

    public static final MapCodec<CeramicKilnBlock> CODEC = createCodec(CeramicKilnBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;
    public static final BooleanProperty FORMED = BooleanProperty.of("formed");

    private static final VoxelShape FORMED_DOOR_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    private static final ThreadLocal<Boolean> UNFORMING = ThreadLocal.withInitial(() -> false);

    public CeramicKilnBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(LIT, false)
                .with(FORMED, false));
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
        builder.add(FACING, LIT, FORMED);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(FORMED) ? FORMED_DOOR_SHAPE : VoxelShapes.fullCube();
    }

    @Override
    protected int getOpacity(BlockState state) {
        return state.get(FORMED) ? 0 : 15;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return state.get(FORMED);
    }

    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return state.get(FORMED) ? 1.0F : super.getAmbientOcclusionLightLevel(state, world, pos);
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
                .with(LIT, false)
                .with(FORMED, false);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CeramicKilnBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) {
            return null;
        }
        return validateTicker(type, ModBlockEntities.CERAMIC_KILN, CeramicKilnBlockEntity::serverTick);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        return openKilnFromPart(state, world, pos, player);
    }

    public ActionResult openKilnFromPart(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!state.get(FORMED)) {
            String err = tryFormKiln(world, pos, state);
            if (err != null) {
                player.sendMessage(Text.literal(err).withColor(0xFFE6A868), true);
                return ActionResult.SUCCESS;
            }
            world.playSound(null, pos, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 1.0F, 0.75F);
            world.playSound(null, pos, SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS, 0.7F, 1.1F);
            if (world instanceof ServerWorld sw) {
                BlockPos center = pos.offset(state.get(FACING).getOpposite());
                sw.spawnParticles(ParticleTypes.FLAME, center.getX() + 0.5, center.getY() + 3.1, center.getZ() + 0.5, 16, 0.35, 0.25, 0.35, 0.02);
                sw.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.getX() + 0.5, center.getY() + 3.2, center.getZ() + 0.5, 10, 0.2, 0.3, 0.2, 0.02);
            }
            player.sendMessage(Text.literal("✦ 古窑已成窑！再次右键窑体即可开窑烧瓷").withColor(0xFFF2D488), true);
            if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(sp, "craft_kiln_build");
            }
            return ActionResult.SUCCESS;
        }

        if (world.getBlockEntity(pos) instanceof CeramicKilnBlockEntity be) {
            player.openHandledScreen(be);
        }
        return ActionResult.SUCCESS;
    }

    /**
     * 校验 3×3×3 窑体并在合法时一键成窑。返回 null 表示成窑成功，否则返回中文指引提示。
     */
    private @Nullable String tryFormKiln(World world, BlockPos doorPos, BlockState doorState) {
        Direction facing = doorState.get(FACING);
        BlockPos centerBottom = doorPos.offset(facing.getOpposite());

        int missingL0 = 0, missingL1 = 0, missingL2 = 0;
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = centerBottom.add(dx, dy, dz);
                    if (p.equals(doorPos)) {
                        continue;
                    }
                    // 中层中心（窑膛）与顶层中心（烟道）需留空
                    if (dx == 0 && dz == 0 && (dy == 1 || dy == 2)) {
                        BlockState s = world.getBlockState(p);
                        if (!s.isAir() && !s.isOf(ModBlocks.KILN_CORE)) {
                            return dy == 1
                                    ? "窑膛中心（第 2 层正中）需留空 1 格以便置坯烧窑"
                                    : "窑顶正中（第 3 层正中）需留空 1 格作为排烟口";
                        }
                        continue;
                    }
                    BlockState s = world.getBlockState(p);
                    if (!s.isOf(ModBlocks.KILN_BRICK) || s.get(KilnBrickBlock.FORMED)) {
                        if (dy == 0) missingL0++;
                        else if (dy == 1) missingL1++;
                        else missingL2++;
                    }
                }
            }
        }

        if (missingL0 > 0 || missingL1 > 0 || missingL2 > 0) {
            return String.format("瓷窑未合围：第1层缺%d块、第2层缺%d块、第3层缺%d块「耐火窑砖」", missingL0, missingL1, missingL2);
        }

        // 成窑：为 24 块耐火窑砖赋予精准部位碰撞箱并隐去单体网格
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = centerBottom.add(dx, dy, dz);
                    if (p.equals(doorPos) || (dx == 0 && dz == 0 && (dy == 1 || dy == 2))) {
                        continue;
                    }
                    KilnPartShape partShape = computePartShape(p, doorPos, dx, dy, dz);
                    world.setBlockState(p, ModBlocks.KILN_BRICK.getDefaultState()
                            .with(KilnBrickBlock.FORMED, true)
                            .with(KilnBrickBlock.PART_SHAPE, partShape), Block.NOTIFY_ALL);
                }
            }
        }

        // 在 3×3×3 正中心放置整体模型渲染核心
        BlockPos corePos = centerBottom.up();
        world.setBlockState(corePos, ModBlocks.KILN_CORE.getDefaultState()
                .with(KilnCoreBlock.FACING, facing)
                .with(KilnCoreBlock.LIT, false), Block.NOTIFY_ALL);

        // 主控窑门切换为成窑态
        world.setBlockState(doorPos, doorState.with(FORMED, true).with(LIT, false), Block.NOTIFY_ALL);
        return null;
    }

    private static KilnPartShape computePartShape(BlockPos p, BlockPos doorPos, int dx, int dy, int dz) {
        if (dy == 1 && p.equals(doorPos.up())) {
            return KilnPartShape.DOOR_ARCH;
        }
        if (dy == 2) {
            boolean isCorner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
            return isCorner ? KilnPartShape.DOME_CORNER : KilnPartShape.DOME_EDGE;
        }
        return KilnPartShape.FULL;
    }

    /**
     * 解体 3×3×3 瓷窑，还原所有窑砖与窑门，并移除中心渲染核心。
     */
    public static void unformKiln(World world, BlockPos controllerPos, @Nullable BlockPos brokenPos) {
        if (UNFORMING.get()) {
            return;
        }
        BlockState controllerState = world.getBlockState(controllerPos);
        if (!controllerState.isOf(ModBlocks.CERAMIC_KILN)) {
            return;
        }
        UNFORMING.set(true);
        try {
            Direction facing = controllerState.get(FACING);
            BlockPos centerBottom = controllerPos.offset(facing.getOpposite());

            for (int dy = 0; dy <= 2; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = centerBottom.add(dx, dy, dz);
                        if (p.equals(brokenPos)) {
                            continue;
                        }
                        BlockState s = world.getBlockState(p);
                        if (s.isOf(ModBlocks.KILN_BRICK) && s.get(KilnBrickBlock.FORMED)) {
                            world.setBlockState(p, ModBlocks.KILN_BRICK.getDefaultState()
                                    .with(KilnBrickBlock.FORMED, false)
                                    .with(KilnBrickBlock.PART_SHAPE, KilnPartShape.FULL), Block.NOTIFY_ALL);
                        } else if (s.isOf(ModBlocks.KILN_CORE)) {
                            world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                        }
                    }
                }
            }

            if (!controllerPos.equals(brokenPos) && world.getBlockState(controllerPos).isOf(ModBlocks.CERAMIC_KILN)) {
                world.setBlockState(controllerPos, controllerState.with(FORMED, false).with(LIT, false), Block.NOTIFY_ALL);
            }
        } finally {
            UNFORMING.set(false);
        }
    }

    /**
     * 从任意成窑的耐火窑砖反查所属的主控瓷窑窑门坐标。
     */
    public static @Nullable BlockPos findNearbyController(World world, BlockPos partPos) {
        for (int dy = -2; dy <= 0; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos candidate = partPos.add(dx, dy, dz);
                    BlockState s = world.getBlockState(candidate);
                    if (s.isOf(ModBlocks.CERAMIC_KILN) && s.get(FORMED)) {
                        Direction facing = s.get(FACING);
                        BlockPos centerBottom = candidate.offset(facing.getOpposite());
                        int rx = partPos.getX() - centerBottom.getX();
                        int ry = partPos.getY() - centerBottom.getY();
                        int rz = partPos.getZ() - centerBottom.getZ();
                        if (Math.abs(rx) <= 1 && Math.abs(rz) <= 1 && ry >= 0 && ry <= 2) {
                            return candidate;
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            if (world.getBlockEntity(pos) instanceof CeramicKilnBlockEntity be) {
                ItemScatterer.spawn(world, pos, be);
            }
            if (state.get(FORMED)) {
                unformKiln(world, pos, pos);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(FORMED) || !state.get(LIT)) {
            return;
        }
        Direction facing = state.get(FACING);
        // 窑门前暖红火星与火光
        double fx = pos.getX() + 0.5 + facing.getOffsetX() * 0.52 + (random.nextDouble() - 0.5) * 0.25;
        double fy = pos.getY() + 0.28 + random.nextDouble() * 0.35;
        double fz = pos.getZ() + 0.5 + facing.getOffsetZ() * 0.52 + (random.nextDouble() - 0.5) * 0.25;
        world.addParticleClient(ParticleTypes.FLAME, fx, fy, fz, 0.0, 0.012, 0.0);
        if (random.nextInt(3) == 0) {
            world.addParticleClient(ParticleTypes.SMOKE, fx, fy + 0.1, fz, 0.0, 0.02, 0.0);
        }

        // 窑顶烟囱袅袅青白烟柱
        BlockPos center = pos.offset(facing.getOpposite());
        double sx = center.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
        double sy = center.getY() + 3.05;
        double sz = center.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
        world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, sx, sy, sz, 0.0, 0.055, 0.0);
        if (random.nextInt(5) == 0) {
            world.addParticleClient(ParticleTypes.LAVA, sx, sy - 0.1, sz, 0.0, 0.02, 0.0);
        }
    }
}
