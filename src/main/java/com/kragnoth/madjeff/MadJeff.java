package com.kragnoth.madjeff;

import com.kragnoth.madjeff.world.BuildingPiece;
import com.kragnoth.madjeff.world.PathPiece;
import com.kragnoth.madjeff.world.StreamPiece;
import com.kragnoth.madjeff.world.VillageStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MadJeff.ID)
public final class MadJeff {
    public static final String ID = "madjeff";

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ID);

    public static final DeferredHolder<StructureType<?>, StructureType<VillageStructure>> VILLAGE =
        STRUCTURES.register("village", () -> () -> VillageStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BUILDING =
        PIECES.register("building", () -> (StructurePieceType.ContextlessType) BuildingPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PATH =
        PIECES.register("path", () -> (StructurePieceType.ContextlessType) PathPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> STREAM =
        PIECES.register("stream", () -> (StructurePieceType.ContextlessType) StreamPiece::new);

    public MadJeff(IEventBus modBus) {
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        NeoForge.EVENT_BUS.addListener(BuildCommand::register);
    }
}
