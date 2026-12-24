package com.kragnoth.windcatcher;

import com.kragnoth.windcatcher.block.Decor;
import com.kragnoth.windcatcher.world.BuildingPiece;
import com.kragnoth.windcatcher.world.ClearSpreadPlacement;
import com.kragnoth.windcatcher.world.LinePlacement;
import com.kragnoth.windcatcher.world.PathPiece;
import com.kragnoth.windcatcher.world.PowerLineStructure;
import com.kragnoth.windcatcher.world.QuarryPiece;
import com.kragnoth.windcatcher.world.QuarryStructure;
import com.kragnoth.windcatcher.world.StreamPiece;
import com.kragnoth.windcatcher.world.VillageStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(WindcatcherVillages.ID)
public final class WindcatcherVillages {
    public static final String ID = "windcatcher_villages";

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ID);

    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, ID);

    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ClearSpreadPlacement>> CLEAR_SPREAD =
        PLACEMENTS.register("clear_spread", () -> () -> ClearSpreadPlacement.CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<LinePlacement>> LINE =
        PLACEMENTS.register("line", () -> () -> LinePlacement.LINE_CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<PowerLineStructure>> POWER_LINE =
        STRUCTURES.register("power_line", () -> () -> PowerLineStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<VillageStructure>> VILLAGE =
        STRUCTURES.register("village", () -> () -> VillageStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BUILDING =
        PIECES.register("building", () -> (StructurePieceType.ContextlessType) BuildingPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PATH =
        PIECES.register("path", () -> (StructurePieceType.ContextlessType) PathPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> STREAM =
        PIECES.register("stream", () -> (StructurePieceType.ContextlessType) StreamPiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<QuarryStructure>> QUARRY =
        STRUCTURES.register("quarry", () -> () -> QuarryStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> QUARRY_PIECE =
        PIECES.register("quarry", () -> (StructurePieceType.ContextlessType) QuarryPiece::new);

    public WindcatcherVillages(IEventBus modBus) {
        Decor.register(modBus);
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        PLACEMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(BuildCommand::register);
    }
}
