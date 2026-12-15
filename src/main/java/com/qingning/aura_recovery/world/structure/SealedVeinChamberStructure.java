package com.qingning.aura_recovery.world.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Optional;

/**
 * 「九锁封脉古洞」结构（支持 /locate structure aura_recovery:sealed_vein_chamber 与寻脉罗盘定位）：
 * <ul>
 *   <li>地表显露青崖古宗山门坊与陆青崖封脉主碑，绝不埋死在地下；</li>
 *   <li>顺青石阶梯步入山腹环形古剑台，中央坐镇「九锁封脉灵眼」与四座锁脉阵柱，可叩阵唤醒「守脉剑傀 · 陆青崖」。</li>
 * </ul>
 */
public class SealedVeinChamberStructure extends Structure {

    public static final MapCodec<SealedVeinChamberStructure> CODEC = createCodec(SealedVeinChamberStructure::new);

    public SealedVeinChamberStructure(Structure.Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        int cx = chunkPos.getCenterX();
        int cz = chunkPos.getCenterZ();

        // 先做极低开销的生物群系预检：不匹配的区块直接跳过，绝不白算高开销的九州地形噪声高度（彻底杜绝 /locate 卡死超时！）
        RegistryEntry<Biome> quickBiome = context.biomeSource().getBiome(
                BiomeCoords.fromBlock(cx), BiomeCoords.fromBlock(112), BiomeCoords.fromBlock(cz),
                context.noiseConfig().getMultiNoiseSampler());
        if (!context.biomePredicate().test(quickBiome)) {
            return Optional.empty();
        }

        int surfaceY = context.chunkGenerator().getHeightInGround(
                cx, cz, Heightmap.Type.WORLD_SURFACE_WG, context.world(), context.noiseConfig());
        if (surfaceY < 62) {
            return Optional.empty();
        }
        ChunkRandom random = context.random();
        long seed = random.nextLong();
        BlockPos anchor = new BlockPos(cx, surfaceY, cz);
        return Optional.of(new StructurePosition(anchor, collector ->
                collector.addPiece(new SealedVeinChamberPiece(cx, surfaceY, cz, seed))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.SEALED_VEIN_CHAMBER;
    }
}
