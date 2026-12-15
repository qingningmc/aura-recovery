package com.qingning.aura_recovery.world.structure;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Optional;

/**
 * 跨多区块生成的巨型「灵脉矿山」结构（支持 /locate structure aura_recovery:spirit_vein_mountain）。
 */
public class SpiritVeinMountainStructure extends Structure {

    public static final MapCodec<SpiritVeinMountainStructure> CODEC = createCodec(SpiritVeinMountainStructure::new);

    public SpiritVeinMountainStructure(Structure.Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        int centerX = chunkPos.getCenterX();
        int centerZ = chunkPos.getCenterZ();
        int surfaceY = context.chunkGenerator().getHeightInGround(
                centerX, centerZ, Heightmap.Type.WORLD_SURFACE_WG, context.world(), context.noiseConfig());

        // 仅在高山/高原地面以上生成，避免落在海底或低地
        if (surfaceY < 74) {
            return Optional.empty();
        }

        ChunkRandom random = context.random();
        int radius = 32 + random.nextInt(13); // 32..44（直径 64..88 格）
        int height = 34 + random.nextInt(19); // 34..52 格高

        // 采样中心与四周 4 个点的地形高度，取较低的平均基准面让山体稳稳“坐”进山脊里而非架在尖顶上
        int sampleDist = radius / 2;
        int hN = context.chunkGenerator().getHeightInGround(centerX, centerZ - sampleDist, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        int hS = context.chunkGenerator().getHeightInGround(centerX, centerZ + sampleDist, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        int hE = context.chunkGenerator().getHeightInGround(centerX + sampleDist, centerZ, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        int hW = context.chunkGenerator().getHeightInGround(centerX - sampleDist, centerZ, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        int avgY = (surfaceY * 2 + hN + hS + hE + hW) / 6;
        int baseY = Math.min(surfaceY, avgY);

        SpiritElement[] elements = SpiritElement.FIVE_ELEMENTS;
        SpiritElement chosen = elements[random.nextInt(elements.length)];
        long layoutSeed = random.nextLong();

        // 避免山顶超出世界建筑高度上限
        int maxTop = context.world().getTopYInclusive() - 8;
        if (baseY + height > maxTop) {
            height = Math.max(20, maxTop - baseY);
        }

        int finalHeight = height;
        BlockPos anchor = new BlockPos(centerX, baseY, centerZ);
        return Optional.of(new StructurePosition(anchor, collector ->
                collector.addPiece(new SpiritVeinMountainPiece(centerX, baseY, centerZ, radius, finalHeight, chosen, layoutSeed))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.SPIRIT_VEIN_MOUNTAIN;
    }
}
