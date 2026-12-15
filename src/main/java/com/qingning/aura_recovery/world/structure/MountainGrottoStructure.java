package com.qingning.aura_recovery.world.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Optional;

/**
 * 山体/洞穴间的「古修洞府」遗迹（支持 /locate structure aura_recovery:mountain_grotto）：
 * 内设古仙残碑（凡人可直接参悟破凡入道）、蒲团、香炉与前人起步资源宝箱（概率藏有裂纹古玉佩）。
 */
public class MountainGrottoStructure extends Structure {

    public static final MapCodec<MountainGrottoStructure> CODEC = createCodec(MountainGrottoStructure::new);

    public MountainGrottoStructure(Structure.Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        int cx = chunkPos.getCenterX();
        int cz = chunkPos.getCenterZ();
        int surfaceY = context.chunkGenerator().getHeightInGround(
                cx, cz, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        if (surfaceY < 66) {
            return Optional.empty();
        }
        ChunkRandom random = context.random();
        int minY = Math.max(24, surfaceY - 30);
        int maxY = Math.max(minY + 4, surfaceY - 10);
        int grottoY = minY + random.nextInt(Math.max(1, maxY - minY + 1));
        long seed = random.nextLong();

        BlockPos anchor = new BlockPos(cx, grottoY, cz);
        return Optional.of(new StructurePosition(anchor, collector ->
                collector.addPiece(new MountainGrottoPiece(cx, grottoY, cz, seed))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.MOUNTAIN_GROTTO;
    }
}
