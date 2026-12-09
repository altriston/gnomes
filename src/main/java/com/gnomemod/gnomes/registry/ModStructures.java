package com.gnomemod.gnomes.registry;

import com.gnomemod.gnomes.Gnomes;
import com.gnomemod.gnomes.world.GnomeVillagePiece;
import com.gnomemod.gnomes.world.GnomeVillageStructure;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Gnomes.MODID);
    public static final DeferredRegister<StructurePieceType> PIECE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Gnomes.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<GnomeVillageStructure>> GNOME_VILLAGE =
            STRUCTURE_TYPES.register("gnome_village", ModStructures::villageType);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> GNOME_VILLAGE_PIECE =
            PIECE_TYPES.register("gnome_village_piece", ModStructures::villagePieceType);

    private static StructureType<GnomeVillageStructure> villageType() {
        return () -> GnomeVillageStructure.CODEC;
    }

    private static StructurePieceType villagePieceType() {
        return (StructurePieceType.ContextlessType) GnomeVillagePiece::new;
    }
}
