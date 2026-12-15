package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.planting.HerbAge;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

/**
 * 蕴灵沃土（修仙专属木框灵田，不惧踩踏，支持四向无缝连片拼接）：
 * <ul>
 *   <li>{@code FERTILITY (0..3)}：肥力等级，通过投入炼丹药渣、骨粉或灵石碎晶追肥提升；</li>
 *   <li>{@code NURTURE (0..6)}：上方灵草的年份孕育进度（0..1=凡株，2..3=十年份，4..5=百年份，6=千年份）；</li>
 *   <li>{@code NORTH/EAST/SOUTH/WEST}：相邻同为蕴灵沃土时自动隐去内侧木框，连成整片规整药圃；</li>
 *   <li>拒绝无脑挂机：自然随机刻最高只能长至「十年份（2）」即遇瓶颈；突破「百年份」需追肥 + 水土契合，突破「千年份」需追满肥力并置于【聚灵阵】中蕴养！</li>
 * </ul>
 */
public class SpiritSoilBlock extends Block {

    public static final MapCodec<SpiritSoilBlock> CODEC = createCodec(SpiritSoilBlock::new);
    public static final IntProperty FERTILITY = IntProperty.of("fertility", 0, 3);
    public static final IntProperty NURTURE = IntProperty.of("nurture", 0, 6);
    public static final BooleanProperty NORTH = Properties.NORTH;
    public static final BooleanProperty EAST = Properties.EAST;
    public static final BooleanProperty SOUTH = Properties.SOUTH;
    public static final BooleanProperty WEST = Properties.WEST;

    public SpiritSoilBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(FERTILITY, 1)
                .with(NURTURE, 0)
                .with(NORTH, false)
                .with(EAST, false)
                .with(SOUTH, false)
                .with(WEST, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FERTILITY, NURTURE, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        WorldView world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        return getDefaultState()
                .with(NORTH, world.getBlockState(pos.north()).isOf(this))
                .with(EAST, world.getBlockState(pos.east()).isOf(this))
                .with(SOUTH, world.getBlockState(pos.south()).isOf(this))
                .with(WEST, world.getBlockState(pos.west()).isOf(this));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction.getAxis().isHorizontal()) {
            boolean connected = neighborState.isOf(this);
            return switch (direction) {
                case NORTH -> state.with(NORTH, connected);
                case EAST -> state.with(EAST, connected);
                case SOUTH -> state.with(SOUTH, connected);
                case WEST -> state.with(WEST, connected);
                default -> state;
            };
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    public static HerbAge ageFromNurture(int nurture) {
        if (nurture >= 6) return HerbAge.THOUSAND_YEAR;
        if (nurture >= 4) return HerbAge.HUNDRED_YEAR;
        if (nurture >= 2) return HerbAge.TEN_YEAR;
        return HerbAge.WILD;
    }

    public static int nurtureForAge(HerbAge age) {
        return switch (age) {
            case WILD -> 0;
            case TEN_YEAR -> 2;
            case HUNDRED_YEAR -> 4;
            case THOUSAND_YEAR -> 6;
        };
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        BlockState above = world.getBlockState(pos.up());
        if (!(above.getBlock() instanceof SpiritHerbBlock)) {
            if (state.get(NURTURE) != 0) {
                world.setBlockState(pos, state.with(NURTURE, 0), Block.NOTIFY_LISTENERS);
            }
            return;
        }

        int nurture = state.get(NURTURE);
        int fertility = state.get(FERTILITY);

        // 自然随机刻规则：
        // 1) 未追肥最多长到 2（十年份瓶颈）；
        // 2) 肥力 >= 2 且满足灵草生态水土契合时，可缓慢突破至 4（百年份）；
        // 3) 4 -> 6（千年份）必须依靠聚灵阵脉冲突破，纯挂机自然刻无法抵达千年！
        if (nurture < 2) {
            if (random.nextInt(3) == 0) {
                advanceNurture(world, pos, state, 1, false);
            }
        } else if (nurture < 4 && fertility >= 2 && matchesHerbEcology(world, pos.up(), above.getBlock())) {
            if (random.nextInt(4) == 0) {
                advanceNurture(world, pos, state, 1, true);
            }
        }
    }

    /** 由运转中的【聚灵阵】每数秒调用一次，助灵田冲破百年/千年瓶颈！ */
    public static void pulseFromFormation(ServerWorld world, BlockPos pos, BlockState state, float potencyMult) {
        BlockState above = world.getBlockState(pos.up());
        if (!(above.getBlock() instanceof SpiritHerbBlock)) {
            return;
        }
        int nurture = state.get(NURTURE);
        int fertility = state.get(FERTILITY);
        if (nurture >= 6) {
            // 千年份成熟宝药散发金色灵雾
            world.spawnParticles(new SpiritAuraParticleEffect(0xFFD86B),
                    pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5, 3, 0.22, 0.2, 0.22, 0.01);
            return;
        }
        // 突破百年需肥力 >= 1，突破千年需肥力 >= 2
        if (nurture >= 4 && fertility < 2) {
            return;
        }
        if (nurture >= 2 && fertility < 1) {
            return;
        }

        float chance = 0.22F * potencyMult * (matchesHerbEcology(world, pos.up(), above.getBlock()) ? 1.6F : 1.0F);
        if (world.random.nextFloat() < chance) {
            advanceNurture(world, pos, state, 1, nurture >= 3);
        } else {
            HerbAge curAge = ageFromNurture(nurture);
            world.spawnParticles(new SpiritAuraParticleEffect(curAge.color() & 0xFFFFFF),
                    pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 2, 0.2, 0.15, 0.2, 0.01);
        }
    }

    private static void advanceNurture(ServerWorld world, BlockPos pos, BlockState state, int step, boolean consumeFertility) {
        int before = state.get(NURTURE);
        int next = Math.min(6, before + step);
        int nextFert = consumeFertility ? Math.max(0, state.get(FERTILITY) - 1) : state.get(FERTILITY);
        BlockState updated = state.with(NURTURE, next).with(FERTILITY, nextFert);
        world.setBlockState(pos, updated, Block.NOTIFY_ALL);

        HerbAge newAge = ageFromNurture(next);
        if (newAge != ageFromNurture(before)) {
            world.spawnParticles(new SpiritAuraParticleEffect(newAge.color() & 0xFFFFFF),
                    pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.03);
            world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.65F, 1.25F);
        }
    }

    /** 判断灵草是否处于水土相宜的微生态环境中（雪莲喜冰雪/高寒，赤炎芝喜火热，其余喜水源/灵木）。 */
    public static boolean matchesHerbEcology(World world, BlockPos herbPos, Block herbBlock) {
        if (herbBlock == ModBlocks.SNOW_LOTUS && herbPos.getY() >= 110) {
            return true;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockState st = world.getBlockState(herbPos.add(dx, dy, dz));
                    if (herbBlock == ModBlocks.SNOW_LOTUS) {
                        if (st.isIn(BlockTags.ICE) || st.isOf(Blocks.SNOW_BLOCK) || st.isOf(Blocks.POWDER_SNOW)) {
                            return true;
                        }
                    } else if (herbBlock == ModBlocks.CRIMSON_LINGZHI) {
                        if (st.isOf(Blocks.MAGMA_BLOCK) || st.isOf(Blocks.LAVA) || st.isOf(Blocks.FIRE)
                                || (st.isOf(Blocks.CAMPFIRE) && st.contains(CampfireBlock.LIT) && st.get(CampfireBlock.LIT))) {
                            return true;
                        }
                    } else {
                        if (st.isOf(Blocks.WATER) || st.isOf(ModBlocks.SPIRIT_LOG) || st.isOf(ModBlocks.PEACH_LOG)
                                || st.isOf(ModBlocks.QUENCHING_POOL)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** 对灵田施肥或查看状态（灵草方块右键也会委托到此方法）。 */
    public static boolean tryFertilizeOrInspect(World world, BlockPos soilPos, BlockState soilState,
                                                PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        int fert = soilState.get(FERTILITY);
        int addFert = 0;
        if (stack.isOf(ModItems.MEDICINAL_DREGS)) {
            addFert = 1;
        } else if (stack.isOf(Items.BONE_MEAL)) {
            addFert = 1;
        } else if (stack.getItem() instanceof SpiritStoneItem) {
            addFert = 2;
        }

        if (addFert > 0) {
            if (fert >= 3) {
                if (!world.isClient()) {
                    player.sendMessage(Text.translatable("planting.aura_recovery.soil_full_fertility"), true);
                }
                return true;
            }
            if (!world.isClient() && world instanceof ServerWorld sw) {
                int nextFert = Math.min(3, fert + addFert);
                // 若上方已有灵草且尚在凡株，施肥同时推一把初苗！
                int nextNurture = soilState.get(NURTURE);
                if (sw.getBlockState(soilPos.up()).getBlock() instanceof SpiritHerbBlock && nextNurture < 2) {
                    nextNurture++;
                }
                sw.setBlockState(soilPos, soilState.with(FERTILITY, nextFert).with(NURTURE, nextNurture), Block.NOTIFY_ALL);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                sw.spawnParticles(new SpiritAuraParticleEffect(0x7BE898),
                        soilPos.getX() + 0.5, soilPos.getY() + 1.1, soilPos.getZ() + 0.5, 14, 0.35, 0.2, 0.35, 0.03);
                sw.playSound(null, soilPos, SoundEvents.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, 0.8F, 1.15F);
                player.sendMessage(Text.translatable("planting.aura_recovery.soil_fertilized", nextFert), true);
            }
            return true;
        }

        if (stack.isEmpty() && !world.isClient() && player instanceof ServerPlayerEntity sp) {
            BlockState above = world.getBlockState(soilPos.up());
            HerbAge age = ageFromNurture(soilState.get(NURTURE));
            if (above.getBlock() instanceof SpiritHerbBlock) {
                boolean eco = matchesHerbEcology(world, soilPos.up(), above.getBlock());
                sp.sendMessage(Text.translatable(
                        eco ? "planting.aura_recovery.soil_status_herb_eco" : "planting.aura_recovery.soil_status_herb",
                        Text.translatable(age.translationKey()), fert).withColor(age.color()), true);
            } else {
                sp.sendMessage(Text.translatable("planting.aura_recovery.soil_status_empty", fert), true);
            }
            return true;
        }
        return false;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof SpiritHerbBlockItem) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION; // 交给灵草物品直接种在上方
        }
        if (tryFertilizeOrInspect(world, pos, state, player, hand)) {
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (tryFertilizeOrInspect(world, pos, state, player, Hand.MAIN_HAND)) {
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
}
