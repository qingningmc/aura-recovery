package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.artifact.ArtisanManager;
import com.qingning.aura_recovery.block.entity.custom.TabletopOrnamentBlockEntity;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.TabletopOrnamentItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.talisman.TalismanManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 同桌面四象限多摆件承载方块（支持每格四角独立 8 向朝向旋转！）：
 * <ul>
 *   <li>放置时该象限自动面向放置玩家（45° 步进精度）；</li>
 *   <li>潜行空手右键对应象限：原地顺时针旋转该角位摆件 45°；</li>
 *   <li>左键轻敲对应象限：仅单独收回该角位的 1 件摆件，绝不误拆同桌其余摆件；</li>
 *   <li>普通右键：触发【笔砚】画符、【刻刀架】造物、【小香炉】点香/熄香、【茶盏】品茗回春、【书卷】展卷清音！</li>
 * </ul>
 */
public class TabletopOrnamentBlock extends BlockWithEntity {

    public static final MapCodec<TabletopOrnamentBlock> CODEC = createCodec(TabletopOrnamentBlock::new);

    public static final EnumProperty<TabletopOrnamentType> NW = EnumProperty.of("nw", TabletopOrnamentType.class);
    public static final EnumProperty<TabletopOrnamentType> NE = EnumProperty.of("ne", TabletopOrnamentType.class);
    public static final EnumProperty<TabletopOrnamentType> SW = EnumProperty.of("sw", TabletopOrnamentType.class);
    public static final EnumProperty<TabletopOrnamentType> SE = EnumProperty.of("se", TabletopOrnamentType.class);

    private static final VoxelShape QUAD_NW = Block.createCuboidShape(0.8, 0.0, 0.8, 7.6, 6.0, 7.6);
    private static final VoxelShape QUAD_NE = Block.createCuboidShape(8.4, 0.0, 0.8, 15.2, 6.0, 7.6);
    private static final VoxelShape QUAD_SW = Block.createCuboidShape(0.8, 0.0, 8.4, 7.6, 6.0, 15.2);
    private static final VoxelShape QUAD_SE = Block.createCuboidShape(8.4, 0.0, 8.4, 15.2, 6.0, 15.2);
    private static final VoxelShape FALLBACK_SHAPE = Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 6.0, 15.0);

    @SuppressWarnings("unchecked")
    public static final EnumProperty<TabletopOrnamentType>[] QUADRANTS = new EnumProperty[]{NW, NE, SW, SE};

    public static final double[][] QUAD_CENTERS = {
            {0.25, 0.25}, // NW
            {0.75, 0.25}, // NE
            {0.25, 0.75}, // SW
            {0.75, 0.75}  // SE
    };

    public TabletopOrnamentBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(NW, TabletopOrnamentType.NONE)
                .with(NE, TabletopOrnamentType.NONE)
                .with(SW, TabletopOrnamentType.NONE)
                .with(SE, TabletopOrnamentType.NONE));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TabletopOrnamentBlockEntity(pos, state);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NW, NE, SW, SE);
    }

    /** 将玩家的水平视角量化为 0..7（每步 45°），使摆件正面（+Z 面）自然朝向玩家。 */
    public static int quantizeFacingRotation(@Nullable PlayerEntity player) {
        if (player == null) {
            return 0;
        }
        return Math.floorMod(Math.round((180.0F - player.getYaw()) / 45.0F), 8);
    }

    /** 将指定类型的摆件安放入目标象限，并同步写入面向放置者的初始朝向角。 */
    public static void placeIntoQuadrant(World world, BlockPos pos, BlockState baseState,
                                         int quadrant, @Nullable PlayerEntity player, TabletopOrnamentType type) {
        world.setBlockState(pos, baseState.with(QUADRANTS[quadrant], type), Block.NOTIFY_ALL);
        if (world.getBlockEntity(pos) instanceof TabletopOrnamentBlockEntity be) {
            be.setRotation(quadrant, quantizeFacingRotation(player));
            if (type == TabletopOrnamentType.DESK_INCENSE) {
                be.setQuadrantLit(quadrant, true);
            }
        }
    }

    public static boolean hasOrnament(BlockState state, TabletopOrnamentType target) {
        for (EnumProperty<TabletopOrnamentType> prop : QUADRANTS) {
            if (state.get(prop) == target) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAllEmpty(BlockState state) {
        for (EnumProperty<TabletopOrnamentType> prop : QUADRANTS) {
            if (state.get(prop) != TabletopOrnamentType.NONE) {
                return false;
            }
        }
        return true;
    }

    public static Item itemFor(TabletopOrnamentType type) {
        return switch (type) {
            case BRUSH_INKSTONE -> ModItems.BRUSH_INKSTONE;
            case CARVING_KIT -> ModItems.CARVING_KIT;
            case DESK_INCENSE -> ModItems.DESK_INCENSE;
            case TEA_CUP -> ModItems.TEA_CUP;
            case SCROLL_STACK -> ModItems.SCROLL_STACK;
            case NONE -> Items.AIR;
        };
    }

    public static int hitQuadrantIndex(BlockPos pos, Vec3d hitPos) {
        double lx = Math.clamp(hitPos.x - pos.getX(), 0.0, 1.0);
        double lz = Math.clamp(hitPos.z - pos.getZ(), 0.0, 1.0);
        boolean east = lx >= 0.5;
        boolean south = lz >= 0.5;
        return (south ? 2 : 0) + (east ? 1 : 0);
    }

    public static int findNearestEmptyQuadrant(BlockState state, BlockPos pos, Vec3d hitPos) {
        int direct = hitQuadrantIndex(pos, hitPos);
        if (state.get(QUADRANTS[direct]) == TabletopOrnamentType.NONE) {
            return direct;
        }
        double lx = Math.clamp(hitPos.x - pos.getX(), 0.0, 1.0);
        double lz = Math.clamp(hitPos.z - pos.getZ(), 0.0, 1.0);
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            if (state.get(QUADRANTS[i]) == TabletopOrnamentType.NONE) {
                double dx = lx - QUAD_CENTERS[i][0];
                double dz = lz - QUAD_CENTERS[i][1];
                double d = dx * dx + dz * dz;
                if (d < bestDist) {
                    bestDist = d;
                    best = i;
                }
            }
        }
        return best;
    }

    public static int findNearestOccupiedQuadrant(BlockState state, BlockPos pos, Vec3d hitPos) {
        int direct = hitQuadrantIndex(pos, hitPos);
        if (state.get(QUADRANTS[direct]) != TabletopOrnamentType.NONE) {
            return direct;
        }
        double lx = Math.clamp(hitPos.x - pos.getX(), 0.0, 1.0);
        double lz = Math.clamp(hitPos.z - pos.getZ(), 0.0, 1.0);
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            if (state.get(QUADRANTS[i]) != TabletopOrnamentType.NONE) {
                double dx = lx - QUAD_CENTERS[i][0];
                double dz = lz - QUAD_CENTERS[i][1];
                double d = dx * dx + dz * dz;
                if (d < bestDist) {
                    bestDist = d;
                    best = i;
                }
            }
        }
        return best;
    }

    /** 供玩家左键轻敲某角位时单独取回该象限的 1 件摆件，保护同桌其余摆件。 */
    public static boolean tryPopSingleQuadrant(World world, BlockPos pos, BlockState state,
                                               PlayerEntity player, Vec3d hitPos) {
        int qIdx = findNearestOccupiedQuadrant(state, pos, hitPos);
        if (qIdx < 0) {
            return false;
        }
        if (!world.isClient()) {
            TabletopOrnamentType target = state.get(QUADRANTS[qIdx]);
            Item dropItem = itemFor(target);
            if (dropItem != Items.AIR && !player.isCreative()) {
                ItemStack drop = new ItemStack(dropItem, 1);
                if (!player.getInventory().insertStack(drop)) {
                    ItemScatterer.spawn(world,
                            pos.getX() + QUAD_CENTERS[qIdx][0],
                            pos.getY() + 0.25,
                            pos.getZ() + QUAD_CENTERS[qIdx][1],
                            drop);
                }
            }
            BlockState next = state.with(QUADRANTS[qIdx], TabletopOrnamentType.NONE);
            if (isAllEmpty(next)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
            } else {
                world.setBlockState(pos, next, Block.NOTIFY_ALL);
                if (world.getBlockEntity(pos) instanceof TabletopOrnamentBlockEntity be) {
                    be.setRotation(qIdx, 0);
                }
            }
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.75F, 1.2F);
        }
        return true;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = VoxelShapes.empty();
        if (state.get(NW) != TabletopOrnamentType.NONE) shape = VoxelShapes.union(shape, QUAD_NW);
        if (state.get(NE) != TabletopOrnamentType.NONE) shape = VoxelShapes.union(shape, QUAD_NE);
        if (state.get(SW) != TabletopOrnamentType.NONE) shape = VoxelShapes.union(shape, QUAD_SW);
        if (state.get(SE) != TabletopOrnamentType.NONE) shape = VoxelShapes.union(shape, QUAD_SE);
        return shape.isEmpty() ? FALLBACK_SHAPE : shape;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos below = pos.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction == Direction.DOWN && !state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof TabletopOrnamentItem ornamentItem) {
            int emptyIdx = findNearestEmptyQuadrant(state, pos, hit.getPos());
            if (emptyIdx >= 0) {
                if (!world.isClient()) {
                    placeIntoQuadrant(world, pos, state, emptyIdx, player, ornamentItem.ornamentType());
                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    world.playSound(null, pos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 0.85F, 1.25F);
                }
                return ActionResult.SUCCESS;
            }
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        int qIdx = findNearestOccupiedQuadrant(state, pos, hit.getPos());
        if (qIdx < 0) {
            return ActionResult.PASS;
        }
        TabletopOrnamentType target = state.get(QUADRANTS[qIdx]);

        // 潜行空手右键：单独顺时针旋转该角位摆件 45°！
        if (player.isSneaking() && player.getMainHandStack().isEmpty()) {
            if (!world.isClient() && world.getBlockEntity(pos) instanceof TabletopOrnamentBlockEntity be) {
                int step = be.rotateQuadrant(qIdx);
                world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_ROTATE_ITEM, SoundCategory.BLOCKS, 0.65F, 1.15F);
                player.sendMessage(Text.translatable("ornament.aura_recovery.rotated", step * 45)
                        .withColor(0xFFD6E6E0), true);
            }
            return ActionResult.SUCCESS;
        }

        // 普通右键：触发对应摆件的功能或雅趣交互
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer && world instanceof ServerWorld sw) {
            double qx = pos.getX() + QUAD_CENTERS[qIdx][0];
            double qz = pos.getZ() + QUAD_CENTERS[qIdx][1];
            switch (target) {
                case BRUSH_INKSTONE -> TalismanManager.tryOpenDrawing(serverPlayer, true);
                case CARVING_KIT -> ArtisanManager.openDesk(serverPlayer);
                case DESK_INCENSE -> {
                    if (world.getBlockEntity(pos) instanceof TabletopOrnamentBlockEntity be) {
                        boolean lit = be.toggleQuadrantLit(qIdx);
                        sw.playSound(null, pos,
                                lit ? SoundEvents.ITEM_FLINTANDSTEEL_USE : SoundEvents.BLOCK_FIRE_EXTINGUISH,
                                SoundCategory.BLOCKS, 0.55F, 1.3F);
                        if (lit) {
                            sw.spawnParticles(new SpiritAuraParticleEffect(0xEED89E),
                                    qx, pos.getY() + 0.35, qz, 6, 0.08, 0.1, 0.08, 0.01);
                        }
                        serverPlayer.sendMessage(Text.translatable(lit
                                ? "ornament.aura_recovery.incense_lit"
                                : "ornament.aura_recovery.incense_unlit").withColor(0xFFEBD9A8), true);
                    }
                }
                case TEA_CUP -> {
                    ItemStack teaToken = new ItemStack(ModItems.TEA_CUP);
                    if (!serverPlayer.getItemCooldownManager().isCoolingDown(teaToken)) {
                        serverPlayer.getItemCooldownManager().set(teaToken, 80);
                        serverPlayer.heal(1.0F);
                        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 0, false, false, true));
                        int prevSat = com.qingning.aura_recovery.cultivation.CultivationData.pillSaturation(serverPlayer);
                        if (prevSat > 0) {
                            com.qingning.aura_recovery.cultivation.CultivationData.addPillSaturation(serverPlayer, -22);
                        }
                        sw.spawnParticles(ParticleTypes.CLOUD, qx, pos.getY() + 0.28, qz, 4, 0.06, 0.06, 0.06, 0.01);
                        sw.playSound(null, pos, SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.7F, 1.2F);
                        serverPlayer.sendMessage(Text.translatable(prevSat > 0
                                ? "ornament.aura_recovery.tea_sip_digest"
                                : "ornament.aura_recovery.tea_sip").withColor(0xFFA8E8BE), true);
                    }
                }
                case SCROLL_STACK -> {
                    sw.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 0.85F, 1.05F);
                    sw.spawnParticles(ParticleTypes.ENCHANT, qx, pos.getY() + 0.32, qz, 5, 0.15, 0.12, 0.15, 0.05);
                    serverPlayer.sendMessage(Text.translatable("ornament.aura_recovery.scroll_read").withColor(0xFFEAE2C8), true);
                }
                case NONE -> {
                }
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        TabletopOrnamentBlockEntity be = world.getBlockEntity(pos) instanceof TabletopOrnamentBlockEntity t ? t : null;
        for (int q = 0; q < 4; q++) {
            TabletopOrnamentType type = state.get(QUADRANTS[q]);
            double cx = pos.getX() + QUAD_CENTERS[q][0];
            double cz = pos.getZ() + QUAD_CENTERS[q][1];
            if (type == TabletopOrnamentType.DESK_INCENSE && (be == null || be.isQuadrantLit(q))) {
                if (random.nextInt(3) == 0) {
                    world.addParticleClient(ParticleTypes.SMOKE,
                            cx + (random.nextDouble() - 0.5) * 0.04,
                            pos.getY() + 0.36,
                            cz + (random.nextDouble() - 0.5) * 0.04,
                            0.0, 0.015, 0.0);
                }
                if (random.nextInt(12) == 0) {
                    world.addParticleClient(new SpiritAuraParticleEffect(0xEED89E),
                            cx, pos.getY() + 0.38, cz, 0.0, 0.018, 0.0);
                }
            } else if (type == TabletopOrnamentType.TEA_CUP && random.nextInt(9) == 0) {
                world.addParticleClient(ParticleTypes.CLOUD,
                        cx + (random.nextDouble() - 0.5) * 0.03,
                        pos.getY() + 0.22,
                        cz + (random.nextDouble() - 0.5) * 0.03,
                        0.0, 0.01, 0.0);
            }
        }
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootWorldContext.Builder builder) {
        List<ItemStack> drops = new ArrayList<>();
        for (EnumProperty<TabletopOrnamentType> prop : QUADRANTS) {
            Item item = itemFor(state.get(prop));
            if (item != Items.AIR) {
                drops.add(new ItemStack(item, 1));
            }
        }
        return drops;
    }
}
