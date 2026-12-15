package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.entity.custom.SwordVeinGuardianEntity;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.List;

/**
 * 九锁封脉灵眼：位于封脉古洞剑台中央。
 * <ul>
 *   <li>未解封（{@code unsealed = false}）：右键叩阵唤醒沉睡的「守脉剑傀 · 陆青崖」；</li>
 *   <li>已解封（{@code unsealed = true}）：灵泉涌动，持续散发青金灵气微粒并大幅滋养所在区块灵气。</li>
 * </ul>
 */
public class SealedVeinAltarBlock extends Block {

    public static final MapCodec<SealedVeinAltarBlock> CODEC = createCodec(SealedVeinAltarBlock::new);
    public static final BooleanProperty UNSEALED = BooleanProperty.of("unsealed");

    public SealedVeinAltarBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(UNSEALED, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(UNSEALED);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) {
            return ActionResult.PASS;
        }

        if (state.get(UNSEALED)) {
            sp.sendMessage(Text.translatable("block.aura_recovery.sealed_vein_altar.already_unsealed")
                    .withColor(0xFF7BF2DE), true);
            sw.spawnParticles(new SpiritAuraParticleEffect(0x7BF2DE),
                    pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    14, 0.45, 0.5, 0.45, 0.02);
            return ActionResult.SUCCESS;
        }

        // 检查是否已有守脉剑傀在战场上
        List<SwordVeinGuardianEntity> existing = sw.getEntitiesByClass(
                SwordVeinGuardianEntity.class,
                new Box(pos).expand(28.0),
                SwordVeinGuardianEntity::isAlive);
        if (!existing.isEmpty()) {
            sp.sendMessage(Text.translatable("block.aura_recovery.sealed_vein_altar.guardian_active")
                    .withColor(0xFFFFB570), true);
            return ActionResult.SUCCESS;
        }

        // 叩阵唤醒守脉剑傀
        SwordVeinGuardianEntity guardian = SwordVeinGuardianEntity.summonFromAltar(sw, pos, sp);
        if (guardian != null) {
            sw.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.9F, 0.8F);
            sw.spawnParticles(new SpiritAuraParticleEffect(SpiritElement.GOLD.color()),
                    pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    32, 1.2, 0.9, 1.2, 0.04);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(UNSEALED)) {
            if (random.nextInt(2) == 0) {
                world.addParticleClient(new SpiritAuraParticleEffect(0x7BF2DE),
                        pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.8,
                        pos.getY() + 1.05,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.8,
                        0.0, 0.04 + random.nextDouble() * 0.03, 0.0);
            }
        } else if (random.nextInt(5) == 0) {
            world.addParticleClient(new SpiritAuraParticleEffect(SpiritElement.GOLD.color()),
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6,
                    pos.getY() + 1.0,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6,
                    0.0, 0.015, 0.0);
        }
    }
}
