package com.qingning.aura_recovery.world.structure;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.structure.StructureType;

public final class ModStructures {

    private ModStructures() {
    }

    public static final StructurePieceType SPIRIT_VEIN_MOUNTAIN_PIECE = Registry.register(
            Registries.STRUCTURE_PIECE,
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_vein_mountain_piece"),
            (StructurePieceType) SpiritVeinMountainPiece::new
    );

    public static final StructureType<SpiritVeinMountainStructure> SPIRIT_VEIN_MOUNTAIN = Registry.register(
            Registries.STRUCTURE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_vein_mountain"),
            () -> SpiritVeinMountainStructure.CODEC
    );

    public static final StructurePieceType ANCIENT_RUIN_PIECE = Registry.register(
            Registries.STRUCTURE_PIECE,
            Identifier.of(Aura_Recovery.MOD_ID, "ancient_ruin_piece"),
            (StructurePieceType) AncientRuinPiece::new
    );

    public static final StructureType<AncientRuinStructure> ANCIENT_CULTIVATOR_RUIN = Registry.register(
            Registries.STRUCTURE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "ancient_cultivator_ruin"),
            () -> AncientRuinStructure.CODEC
    );

    public static final StructurePieceType MOUNTAIN_GROTTO_PIECE = Registry.register(
            Registries.STRUCTURE_PIECE,
            Identifier.of(Aura_Recovery.MOD_ID, "mountain_grotto_piece"),
            (StructurePieceType) MountainGrottoPiece::new
    );

    public static final StructureType<MountainGrottoStructure> MOUNTAIN_GROTTO = Registry.register(
            Registries.STRUCTURE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "mountain_grotto"),
            () -> MountainGrottoStructure.CODEC
    );

    public static final StructurePieceType SEALED_VEIN_CHAMBER_PIECE = Registry.register(
            Registries.STRUCTURE_PIECE,
            Identifier.of(Aura_Recovery.MOD_ID, "sealed_vein_chamber_piece"),
            (StructurePieceType) SealedVeinChamberPiece::new
    );

    public static final StructureType<SealedVeinChamberStructure> SEALED_VEIN_CHAMBER = Registry.register(
            Registries.STRUCTURE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "sealed_vein_chamber"),
            () -> SealedVeinChamberStructure.CODEC
    );

    public static void register() {
    }
}
