package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.LeavesBlock;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.ParticleUtil;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 青崖丹枫树叶：冷岩孤峰间的一抹秋红，自带绯红/朱赤落叶粒子，不受群系绿色染色影响。
 */
public class CrimsonMapleLeavesBlock extends LeavesBlock {

    public static final MapCodec<CrimsonMapleLeavesBlock> CODEC = createCodec(CrimsonMapleLeavesBlock::new);
    private static final float LEAF_PARTICLE_CHANCE = 0.025F;
    private static final int[] FALL_LEAF_COLORS = {
            0xFFB8322A, // 绯红
            0xFF9C241E, // 深朱红
            0xFFD45B2A, // 秋橘红
            0xFFCC7B28  // 残金枫
    };

    public CrimsonMapleLeavesBlock(Settings settings) {
        super(LEAF_PARTICLE_CHANCE, settings);
    }

    @Override
    public MapCodec<? extends CrimsonMapleLeavesBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void spawnLeafParticle(World world, BlockPos pos, Random random) {
        int color = FALL_LEAF_COLORS[random.nextInt(FALL_LEAF_COLORS.length)];
        TintedParticleEffect effect = TintedParticleEffect.create(ParticleTypes.TINTED_LEAVES, color);
        ParticleUtil.spawnParticle(world, pos, random, effect);
    }
}
