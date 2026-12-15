package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.ForgingAnvilBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import com.qingning.aura_recovery.item.custom.RefiningHammerItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.item.custom.TalismanItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.talisman.TalismanData;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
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
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 锻灵砧（炼器第二步 · 三段定位锻打塑形 + 会心一锻 + 铭纹赋灵）：
 * <ul>
 *   <li>放上「赤热灵胚」后，瞄准前端(锋)/中段(脊)/后端(柄)，右键轻敲收锋、潜行+右键重锤拓宽；</li>
 *   <li>击中发光金色灵纹热点触发「会心一锻」双倍纯度暴击，冷却后可丢回岩浆灵池回炉百炼折叠；</li>
 *   <li>同时保留飞剑符箓铭纹与原版剑类洗炼赋灵功能！</li>
 * </ul>
 */
public class ForgingAnvilBlock extends BlockWithEntity {

    public static final MapCodec<ForgingAnvilBlock> CODEC = createCodec(ForgingAnvilBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty HAS_ITEM = BooleanProperty.of("has_item");
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0, 0.0, 2.0, 16.0, 14.0, 14.0);
    private static final VoxelShape SHAPE_ROTATED = Block.createCuboidShape(2.0, 0.0, 0.0, 14.0, 14.0, 16.0);

    public ForgingAnvilBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(HAS_ITEM, false));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, HAS_ITEM);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction f = state.get(FACING);
        return (f == Direction.EAST || f == Direction.WEST) ? SHAPE_ROTATED : SHAPE;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(HAS_ITEM, false);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ForgingAnvilBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() ? null : validateTicker(type, ModBlockEntities.FORGING_ANVIL, ForgingAnvilBlockEntity::tickServer);
    }

    /**
     * 将点击坐标沿砧面长轴投影为三段区域：0 = 前端(锋)，1 = 中段(脊)，2 = 后端(柄)。
     */
    public static int resolveZone(BlockState state, BlockPos pos, Vec3d hitPos) {
        double lx = hitPos.x - pos.getX();
        double lz = hitPos.z - pos.getZ();
        Direction facing = state.getBlock() instanceof ForgingAnvilBlock ? state.get(FACING) : Direction.NORTH;
        double along = switch (facing) {
            case NORTH -> lx;
            case SOUTH -> 1.0 - lx;
            case EAST -> lz;
            case WEST -> 1.0 - lz;
            default -> lx;
        };
        if (along < 0.36) return 0;
        if (along > 0.64) return 2;
        return 1;
    }

    public static ActionResult handleHammerStrike(BlockState state, World world, BlockPos pos,
                                                  PlayerEntity player, Vec3d hitPos, boolean heavy) {
        if (!(world.getBlockEntity(pos) instanceof ForgingAnvilBlockEntity anvil)) {
            return ActionResult.PASS;
        }
        ItemStack onAnvil = anvil.getHeldItem();
        if (!onAnvil.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            return ActionResult.PASS;
        }
        if (!world.isClient() && world instanceof ServerWorld sw) {
            HotBlankData data = HotSpiritBlankItem.getData(onAnvil);
            if (data.isTooCold()) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.anvil_too_cold"), true);
                sw.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.45F, 0.65F);
                return ActionResult.SUCCESS;
            }

            int zone = resolveZone(state, pos, hitPos);
            boolean hitHotspot = (zone == anvil.getHotspotZone());
            int baseGain = 6 + world.random.nextInt(4);

            HotBlankData next = data.afterZoneHammerHit(zone, heavy, hitHotspot, baseGain);
            onAnvil.set(ModDataComponents.HOT_BLANK_DATA, next);
            anvil.setHotspotZone(world.random.nextInt(3));

            double hx = hitPos.x;
            double hy = pos.getY() + 0.92;
            double hz = hitPos.z;
            sw.spawnParticles(ParticleTypes.LAVA, hx, hy, hz, heavy ? 12 : 5, 0.14, 0.06, 0.14, 0.03);
            sw.spawnParticles(new SpiritAuraParticleEffect(hitHotspot ? 0xFFE66D : (heavy ? 0xFF6B2B : 0xFF9C42)),
                    hx, hy + 0.05, hz, hitHotspot ? 16 : (heavy ? 11 : 7), 0.18, 0.12, 0.18, 0.04);
            sw.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS,
                    heavy ? 0.9F : 0.55F, heavy ? 0.78F : (1.2F + next.hits() * 0.04F));
            if (hitHotspot) {
                sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.8F, 1.55F);
            }

            ForgingWeaponType exact = ForgingWeaponType.matchExact(next);
            if (exact != null) {
                sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.85F, 1.35F);
                player.sendMessage(Text.translatable("artifact.aura_recovery.anvil_shaped_ready",
                        Text.translatable(exact.translationKey()), next.purity()), true);
            } else if (next.isMalformed()) {
                sw.playSound(null, pos, SoundEvents.BLOCK_ANVIL_BREAK, SoundCategory.BLOCKS, 0.55F, 0.9F);
                player.sendMessage(Text.translatable("artifact.aura_recovery.anvil_malformed"), true);
            } else if (hitHotspot) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.anvil_crit_hit",
                        next.purity(), next.temperature()), true);
            } else {
                player.sendMessage(Text.translatable(heavy
                        ? "artifact.aura_recovery.anvil_heavy_hit"
                        : "artifact.aura_recovery.anvil_light_hit", next.purity(), next.temperature()), true);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof ForgingAnvilBlockEntity anvil)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        ItemStack onAnvil = anvil.getHeldItem();

        // 1. 砧面为空时：放置赤热灵胚、四型本命法宝、风雅法宝（琴/笛/扇）或原版剑类
        if (onAnvil.isEmpty()) {
            if (stack.isOf(ModItems.HOT_SPIRIT_BLANK)
                    || stack.getItem() instanceof FlyingSwordItem
                    || stack.getItem() instanceof com.qingning.aura_recovery.item.custom.GuqinItem
                    || stack.getItem() instanceof com.qingning.aura_recovery.item.custom.MusicalArtifactItem
                    || stack.getItem() instanceof com.qingning.aura_recovery.item.custom.SpiritFanItem
                    || stack.isIn(ItemTags.SWORDS)) {
                if (!world.isClient()) {
                    anvil.setHeldItem(stack.copyWithCount(1));
                    if (!player.isCreative()) stack.decrement(1);
                    world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.BLOCKS, 0.55F, 1.3F);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }

        // 2. 手持炼器灵锤三段定位敲打赤热灵胚（普通右键=轻敲收锋，潜行+右键由 RefiningHammerItem 触发重锤拓宽）
        if (stack.getItem() instanceof RefiningHammerItem && onAnvil.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            return handleHammerStrike(state, world, pos, player, hit.getPos(), player.isSneaking());
        }

        // 3. 手持成品灵符给本命法宝与风雅法宝铭刻神通（器修 × 符修联动！）
        if (stack.getItem() instanceof TalismanItem
                && (onAnvil.getItem() instanceof FlyingSwordItem
                || onAnvil.getItem() instanceof com.qingning.aura_recovery.item.custom.GuqinItem
                || onAnvil.getItem() instanceof com.qingning.aura_recovery.item.custom.MusicalArtifactItem
                || onAnvil.getItem() instanceof com.qingning.aura_recovery.item.custom.SpiritFanItem)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                TalismanData tData = TalismanItem.getData(stack);
                ArtifactData cur = onAnvil.getOrDefault(ModDataComponents.ARTIFACT_DATA, ArtifactData.DEFAULT);
                ArtifactData next = cur.withInscribedTalisman(tData.kind(), tData.elementId(), tData.grade());
                onAnvil.set(ModDataComponents.ARTIFACT_DATA, next);
                anvil.sync();
                if (!player.isCreative()) stack.decrement(1);

                sw.spawnParticles(new SpiritAuraParticleEffect(tData.grade().color() & 0xFFFFFF),
                        pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 22, 0.28, 0.22, 0.28, 0.04);
                sw.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 0.9F, 1.2F);
                player.sendMessage(Text.translatable("artifact.aura_recovery.inscribed",
                        Text.translatable(tData.kind().translationKey())), true);
            }
            return ActionResult.SUCCESS;
        }

        // 4. 手持灵石给原版剑类洗炼赋灵
        if (stack.getItem() instanceof SpiritStoneItem && onAnvil.isIn(ItemTags.SWORDS) && !(onAnvil.getItem() instanceof FlyingSwordItem)) {
            if (!world.isClient() && world instanceof ServerWorld sw) {
                SpiritStoneData sData = SpiritStoneItem.getData(stack);
                SpiritElement dom = sData.dominantElement();
                String elId = dom == null ? "" : dom.id();
                ArtifactData awakened = new ArtifactData(sData.grade(), elId, 80, 2, "", "", 0);
                onAnvil.set(ModDataComponents.ARTIFACT_DATA, awakened);
                if (sData.grade().hasGlint()) {
                    onAnvil.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
                }
                anvil.sync();
                if (!player.isCreative()) stack.decrement(1);

                sw.spawnParticles(new SpiritAuraParticleEffect(sData.blendColor()),
                        pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 24, 0.28, 0.22, 0.28, 0.04);
                sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.85F, 1.35F);
                player.sendMessage(Text.translatable("artifact.aura_recovery.vanilla_awakened",
                        Text.translatable(sData.grade().translationKey())), true);
            }
            return ActionResult.SUCCESS;
        }

        // 5. 手持【灵笔】或【笔砚】点触砧上已成器的法宝/灵兵：开启后期重题名号或抹去落款恢复原名！
        if ((stack.isOf(ModItems.SPIRIT_BRUSH) || stack.isOf(ModItems.BRUSH_INKSTONE))
                && !onAnvil.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            if (!world.isClient() && player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                com.qingning.aura_recovery.artifact.ArtisanManager.promptRenameOnAnvil(sp, pos, onAnvil);
            }
            return ActionResult.SUCCESS;
        }

        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof ForgingAnvilBlockEntity anvil) {
            ItemStack onAnvil = anvil.getHeldItem();
            if (!onAnvil.isEmpty()) {
                if (!player.getInventory().insertStack(onAnvil.copy())) {
                    ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, onAnvil.copy());
                }
                anvil.setHeldItem(ItemStack.EMPTY);
                world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.5F, 1.15F);
                return ActionResult.SUCCESS;
            }
        }
        return ActionResult.PASS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof ForgingAnvilBlockEntity anvil) {
            ItemStack onAnvil = anvil.getHeldItem();
            if (!onAnvil.isEmpty()) {
                ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, onAnvil);
            }
        }
        return super.onBreak(world, pos, state, player);
    }
}
