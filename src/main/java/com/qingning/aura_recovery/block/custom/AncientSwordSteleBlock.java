package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.entity.custom.MeditationSeatEntity;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.sword.SwordHeartRealm;
import com.qingning.aura_recovery.sword.SwordIntentStyle;
import com.qingning.aura_recovery.sword.SwordManager;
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
 * 古剑碑（山巅与桃源遗世剑道机缘）：
 * <ul>
 *   <li>持任意剑类（本命飞剑或原版剑）右键开启约 5 秒观剑参悟（坐于蒲团上加速 1.5 倍）；</li>
 *   <li>参悟圆满大幅精进剑心感悟，并领悟尚未掌握的剑意流派（锋锐 / 青莲 / 寒雷 / 浩然）；</li>
 *   <li>临近古剑碑时佩剑亦会自动触发「剑鸣」共鸣。</li>
 * </ul>
 */
public class AncientSwordSteleBlock extends HorizontalFacingBlock {

    public static final MapCodec<AncientSwordSteleBlock> CODEC = createCodec(AncientSwordSteleBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(1.0, 0.0, 3.0, 15.0, 16.0, 13.0);

    private static final int REQUIRED_PROGRESS = 100;
    private static final double MAX_DIST_SQ = 4.5 * 4.5;
    private static final long COOLDOWN_TICKS = 1200L; // 60 秒参悟冷却

    private static final class SwordSession {
        final RegistryKey<World> worldKey;
        final BlockPos stelePos;
        int progress;
        int tickCounter;

        SwordSession(RegistryKey<World> worldKey, BlockPos stelePos) {
            this.worldKey = worldKey;
            this.stelePos = stelePos.toImmutable();
        }
    }

    private static final Map<UUID, SwordSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();

    public AncientSwordSteleBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.SOUTH));
    }

    public static void clearSessions() {
        SESSIONS.clear();
        COOLDOWNS.clear();
    }

    public static void tickComprehensions(MinecraftServer server) {
        if (SESSIONS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, SwordSession>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, SwordSession> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            SwordSession session = entry.getValue();
            if (player == null || !player.isAlive()) {
                it.remove();
                continue;
            }
            ServerWorld sw = player.getEntityWorld();
            if (!sw.getRegistryKey().equals(session.worldKey)
                    || !sw.getBlockState(session.stelePos).isOf(ModBlocks.ANCIENT_SWORD_STELE)) {
                it.remove();
                continue;
            }
            Vec3d steleCenter = Vec3d.ofCenter(session.stelePos);
            if (player.squaredDistanceTo(steleCenter) > MAX_DIST_SQ || !SwordManager.isSword(player.getMainHandStack())) {
                player.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.interrupted").withColor(0xFFB8A690), true);
                it.remove();
                continue;
            }

            session.tickCounter++;
            boolean onCushion = player.getVehicle() instanceof MeditationSeatEntity;
            session.progress += onCushion ? (session.tickCounter % 2 == 0 ? 2 : 1) : 1;

            if (session.tickCounter % 10 == 0) {
                double t = Math.min(1.0, (double) session.progress / REQUIRED_PROGRESS);
                Vec3d eye = player.getEyePos();
                int intentRgb = SwordData.intent(player).rgb();
                for (int i = 0; i < 4; i++) {
                    double frac = (i + 1) / 5.0;
                    double px = steleCenter.x + (eye.x - steleCenter.x) * frac + (sw.random.nextDouble() - 0.5) * 0.22;
                    double py = steleCenter.y + 0.4 + (eye.y - (steleCenter.y + 0.4)) * frac + (sw.random.nextDouble() - 0.5) * 0.18;
                    double pz = steleCenter.z + (eye.z - steleCenter.z) * frac + (sw.random.nextDouble() - 0.5) * 0.22;
                    sw.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.runeGlyph(intentRgb, 1.0F),
                            px, py, pz, 1, 0.03, 0.03, 0.03, 0.01);
                }
                sw.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.swordGlint(intentRgb, 1.15F),
                        steleCenter.x, steleCenter.y + 0.85, steleCenter.z, 1, 0.18, 0.18, 0.18, 0.01);
                sw.playSound(null, session.stelePos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.BLOCKS, 0.45F, 1.1F + (float) t * 0.55F);

                int pct = (int) Math.min(99, Math.round(t * 100.0));
                int filled = Math.min(6, (int) Math.round(t * 6.0));
                String bar = "■".repeat(filled) + "□".repeat(6 - filled);
                player.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.comprehending", bar, pct)
                        .withColor(0xFF9DE6FF), true);
            }

            if (session.progress >= REQUIRED_PROGRESS) {
                it.remove();
                COOLDOWNS.put(player.getUuid(), (long) server.getTicks() + COOLDOWN_TICKS);

                SwordIntentStyle unlocked = SwordData.unlockNextIntent(player);
                int xpGain = unlocked != null ? 120 : 50;
                SwordHeartRealm promoted = SwordData.addSwordHeartXp(player, xpGain);
                SwordData.setMomentum(player, 100);

                sw.spawnParticles(ModParticles.SWORD_SLASH, steleCenter.x, steleCenter.y + 0.9, steleCenter.z, 2, 0.25, 0.25, 0.25, 0.0);
                sw.spawnParticles(new SpiritAuraParticleEffect(unlocked != null ? unlocked.rgb() : 0x9DE6FF),
                        steleCenter.x, steleCenter.y + 0.7, steleCenter.z, 30, 0.45, 0.55, 0.45, 0.05);
                sw.playSound(null, session.stelePos, SoundEvents.BLOCK_BELL_RESONATE,
                        SoundCategory.BLOCKS, 0.9F, 1.35F);

                if (unlocked != null) {
                    SwordData.setIntent(player, unlocked);
                    player.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.unlocked_intent",
                            Text.translatable(unlocked.translationKey()).withColor(unlocked.accentColor()), xpGain), false);
                } else {
                    player.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.enlightened", xpGain)
                            .withColor(0xFF9DE6FF), false);
                }
                if (promoted != null) {
                    SwordManager.announceSwordHeartBreakthrough(player, promoted);
                }
                // 参悟圆满时概率赐予《青莲剑歌》或《惊雷疾剑诀》剑诀玉简感悟
                if (sw.random.nextFloat() < 0.45F) {
                    boolean foundation = com.qingning.aura_recovery.cultivation.CultivationData.stage(player).ordinal()
                            >= com.qingning.aura_recovery.cultivation.CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal();
                    net.minecraft.item.Item rewardSlip = (foundation && sw.random.nextBoolean())
                            ? com.qingning.aura_recovery.item.ModItems.THUNDER_SWIFT_SWORD_SLIP
                            : com.qingning.aura_recovery.item.ModItems.AZURE_SWORD_ART_SLIP;
                    net.minecraft.item.ItemStack slipStack = new net.minecraft.item.ItemStack(rewardSlip, 1);
                    if (!player.getInventory().insertStack(slipStack)) {
                        player.dropItem(slipStack, false);
                    }
                    player.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.grant_technique",
                            slipStack.getName()).withColor(0xFF7BE8D4), false);
                }
            }
        }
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
            if (!SwordManager.isSword(sp.getMainHandStack())) {
                sp.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.need_sword")
                        .withColor(0xFFE0C890), true);
                return ActionResult.SUCCESS;
            }
            long now = sw.getServer().getTicks();
            long readyAt = COOLDOWNS.getOrDefault(sp.getUuid(), 0L);
            if (!sp.isCreative() && now < readyAt) {
                long sec = Math.max(1L, (readyAt - now) / 20L);
                sp.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.cooldown", sec)
                        .withColor(0xFFB8C4CA), true);
                return ActionResult.SUCCESS;
            }

            sw.spawnParticles(new SpiritAuraParticleEffect(SwordData.intent(sp).rgb()),
                    pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 14, 0.35, 0.45, 0.35, 0.03);
            sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.7F, 1.25F);

            SwordSession existing = SESSIONS.get(sp.getUuid());
            if (existing != null && existing.stelePos.equals(pos)) {
                int pct = (int) Math.min(99, Math.round(existing.progress * 100.0 / REQUIRED_PROGRESS));
                int filled = Math.min(6, (int) Math.round(existing.progress * 6.0 / REQUIRED_PROGRESS));
                String bar = "■".repeat(filled) + "□".repeat(6 - filled);
                sp.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.comprehending", bar, pct)
                        .withColor(0xFF9DE6FF), true);
            } else {
                SESSIONS.put(sp.getUuid(), new SwordSession(sw.getRegistryKey(), pos));
                sp.sendMessage(Text.translatable("block.aura_recovery.ancient_sword_stele.start")
                        .withColor(0xFF9DE6FF), true);
            }
        }
        return ActionResult.SUCCESS;
    }
}
