package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationEvents;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import com.qingning.aura_recovery.entity.custom.MeditationSeatEntity;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * 古仙残碑（古修洞府核心机缘方块）：
 * <ul>
 *   <li>凡人右键开启约 6 秒的静心参悟仪式（碑文灵光汇入眉心，盘膝坐于蒲团上参悟可加速至 4 秒，远离则中断）；</li>
 *   <li>参悟圆满后破凡入道踏入「炼体期」，但不直接白送功法玉简（功法需通过探索、交易或残魂机缘获取）；</li>
 *   <li>已踏入仙途的修士参悟时泛起青玉灵光，感受前人遗韵。</li>
 * </ul>
 */
public class AncientDaoSteleBlock extends HorizontalFacingBlock {

    public static final MapCodec<AncientDaoSteleBlock> CODEC = createCodec(AncientDaoSteleBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(1.0, 0.0, 3.0, 15.0, 16.0, 13.0);

    /** 参悟圆满所需进度（120 步 ≈ 静立 6 秒，坐于蒲团上 1.5 倍速 ≈ 4 秒）。 */
    private static final int REQUIRED_PROGRESS = 120;
    private static final double MAX_DIST_SQ = 4.5 * 4.5;

    private static final class ComprehensionSession {
        final RegistryKey<World> worldKey;
        final BlockPos stelePos;
        int progress;
        int tickCounter;

        ComprehensionSession(RegistryKey<World> worldKey, BlockPos stelePos) {
            this.worldKey = worldKey;
            this.stelePos = stelePos.toImmutable();
        }
    }

    private static final Map<UUID, ComprehensionSession> SESSIONS = new HashMap<>();

    public AncientDaoSteleBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.SOUTH));
    }

    public static void clearSessions() {
        SESSIONS.clear();
    }

    /** 每服务端 tick 驱动所有正在残碑前参悟的凡人玩家。 */
    public static void tickComprehensions(MinecraftServer server) {
        if (SESSIONS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, ComprehensionSession>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ComprehensionSession> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            ComprehensionSession session = entry.getValue();
            if (player == null || !player.isAlive() || CultivationData.stage(player) != CultivationStage.MORTAL) {
                it.remove();
                continue;
            }
            ServerWorld sw = player.getEntityWorld();
            if (!sw.getRegistryKey().equals(session.worldKey)
                    || !sw.getBlockState(session.stelePos).isOf(thisBlock(sw, session.stelePos))) {
                it.remove();
                continue;
            }
            Vec3d steleCenter = Vec3d.ofCenter(session.stelePos);
            if (player.squaredDistanceTo(steleCenter) > MAX_DIST_SQ) {
                player.sendMessage(Text.translatable("block.aura_recovery.ancient_dao_stele.interrupted").withColor(0xFFB8A690), true);
                it.remove();
                continue;
            }

            session.tickCounter++;
            boolean onCushion = player.getVehicle() instanceof MeditationSeatEntity;
            session.progress += onCushion ? (session.tickCounter % 2 == 0 ? 2 : 1) : 1;

            // 每 10 tick 释放一缕汇向眉心的青玉碑文灵光与清越玉鸣
            if (session.tickCounter % 10 == 0) {
                double t = Math.min(1.0, (double) session.progress / REQUIRED_PROGRESS);
                Vec3d eye = player.getEyePos();
                for (int i = 0; i < 4; i++) {
                    double frac = (i + 1) / 5.0;
                    double px = steleCenter.x + (eye.x - steleCenter.x) * frac + (sw.random.nextDouble() - 0.5) * 0.25;
                    double py = steleCenter.y + 0.35 + (eye.y - (steleCenter.y + 0.35)) * frac + (sw.random.nextDouble() - 0.5) * 0.2;
                    double pz = steleCenter.z + (eye.z - steleCenter.z) * frac + (sw.random.nextDouble() - 0.5) * 0.25;
                    sw.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.runeGlyph(0x76F2E0, 1.05F),
                            px, py, pz, 1, 0.03, 0.04, 0.03, 0.01);
                }
                sw.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.inkWisp(0x76F2E0, 0.9F),
                        steleCenter.x, steleCenter.y + 0.65, steleCenter.z, 2, 0.25, 0.25, 0.25, 0.01);
                sw.playSound(null, session.stelePos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.BLOCKS, 0.45F, 0.95F + (float) t * 0.65F);

                int pct = (int) Math.min(99, Math.round(t * 100.0));
                int filled = Math.min(6, (int) Math.round(t * 6.0));
                String bar = "■".repeat(filled) + "□".repeat(6 - filled);
                player.sendMessage(Text.translatable("block.aura_recovery.ancient_dao_stele.comprehending", bar, pct)
                        .withColor(0xFF8BECE0), true);
            }

            if (session.progress >= REQUIRED_PROGRESS) {
                it.remove();
                sw.spawnParticles(new SpiritAuraParticleEffect(0x76F2E0),
                        steleCenter.x, steleCenter.y + 0.6, steleCenter.z,
                        32, 0.45, 0.55, 0.45, 0.05);
                sw.playSound(null, session.stelePos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.BLOCKS, 0.95F, 1.45F);
                CultivationEvents.enterBodyRefining(player);
                WorldAuraManager.addWorldDensity(server, 0.05);
                player.sendMessage(Text.translatable("block.aura_recovery.ancient_dao_stele.enlightened")
                        .withColor(0xFF7BF2DE), false);
            }
        }
    }

    private static Block thisBlock(ServerWorld sw, BlockPos pos) {
        return com.qingning.aura_recovery.block.ModBlocks.ANCIENT_DAO_STELE;
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
            sw.spawnParticles(new SpiritAuraParticleEffect(0x76F2E0),
                    pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5,
                    14, 0.35, 0.45, 0.35, 0.03);
            sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.7F, 1.1F);

            if (CultivationData.stage(sp) == CultivationStage.MORTAL) {
                ComprehensionSession existing = SESSIONS.get(sp.getUuid());
                if (existing != null && existing.stelePos.equals(pos)) {
                    int pct = (int) Math.min(99, Math.round(existing.progress * 100.0 / REQUIRED_PROGRESS));
                    int filled = Math.min(6, (int) Math.round(existing.progress * 6.0 / REQUIRED_PROGRESS));
                    String bar = "■".repeat(filled) + "□".repeat(6 - filled);
                    sp.sendMessage(Text.translatable("block.aura_recovery.ancient_dao_stele.comprehending", bar, pct)
                            .withColor(0xFF8BECE0), true);
                } else {
                    SESSIONS.put(sp.getUuid(), new ComprehensionSession(sw.getRegistryKey(), pos));
                    sp.sendMessage(Text.translatable("block.aura_recovery.ancient_dao_stele.start")
                            .withColor(0xFF8BECE0), true);
                }
            } else {
                sp.sendMessage(Text.translatable("block.aura_recovery.ancient_dao_stele.already_awakened")
                        .withColor(0xFF9CE8DC), true);
            }
        }
        return ActionResult.SUCCESS;
    }
}
