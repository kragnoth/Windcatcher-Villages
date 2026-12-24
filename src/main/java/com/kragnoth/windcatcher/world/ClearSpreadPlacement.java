package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFileCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** The usual random grid, but keeping its distance from any number of other structure sets instead of just one. */
public class ClearSpreadPlacement extends RandomSpreadStructurePlacement {
    public record Clear(Holder<StructureSet> set, int chunks) {
        static final Codec<Clear> CODEC = RecordCodecBuilder.create(i -> i.group(
            RegistryFileCodec.create(Registries.STRUCTURE_SET, StructureSet.DIRECT_CODEC, false).fieldOf("set").forGetter(Clear::set),
            Codec.intRange(1, 16).fieldOf("chunks").forGetter(Clear::chunks)
        ).apply(i, Clear::new));
    }

    public static final MapCodec<ClearSpreadPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.intRange(1, 4096).fieldOf("spacing").forGetter(ClearSpreadPlacement::spacing),
        Codec.intRange(0, 4095).fieldOf("separation").forGetter(ClearSpreadPlacement::separation),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(p -> p.salt()),
        Clear.CODEC.listOf().fieldOf("keep_clear").forGetter(p -> p.keepClear)
    ).apply(i, ClearSpreadPlacement::new));

    private final List<Clear> keepClear;

    public ClearSpreadPlacement(int spacing, int separation, int salt, List<Clear> keepClear) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, salt, Optional.empty(), spacing, Math.min(separation, spacing - 1), RandomSpreadType.LINEAR);
        this.keepClear = keepClear;
    }

    protected List<Clear> keepClear() {
        return keepClear;
    }

    @Override
    public boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState state, int x, int z) {
        for (Clear c : keepClear) if (state.hasStructureChunkInRange(c.set, x, z, c.chunks)) return false;
        return true;
    }

    @Override
    public StructurePlacementType<?> type() {
        return WindcatcherVillages.CLEAR_SPREAD.get();
    }
}
