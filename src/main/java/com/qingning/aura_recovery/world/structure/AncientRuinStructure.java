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
 * 上古修士洞府遗迹结构（支持 /locate structure aura_recovery:ancient_cultivator_ruin）。
 */
public class AncientRuinStructure extends Structure {

    public static final MapCodec<AncientRuinStructure> CODEC = createCodec(AncientRuinStructure::new);

    public AncientRuinStructure(Structure.Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        int cx = chunkPos.getCenterX();
        int cz = chunkPos.getCenterZ();
        int surfaceY = context.chunkGenerator().getHeightInGround(
                cx, cz, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        if (surfaceY < 63) {
            return Optional.empty();
        }
        ChunkRandom random = context.random();
        SpiritElement[] all = SpiritElement.values();
        SpiritElement chosen = all[random.nextInt(all.length)];
        long seed = random.nextLong();

        BlockPos anchor = new BlockPos(cx, surfaceY, cz);
        return Optional.of(new StructurePosition(anchor, collector ->
                collector.addPiece(new AncientRuinPiece(cx, surfaceY, cz, chosen, seed))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.ANCIENT_CULTIVATOR_RUIN;
    }
}
