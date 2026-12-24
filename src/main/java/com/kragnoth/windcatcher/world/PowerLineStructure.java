package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Canvas;
import com.kragnoth.windcatcher.build.Kind;
import com.kragnoth.windcatcher.build.Palette;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** One stop of a {@link LinePlacement}: a pylon, or a substation where the line has one and the ground allows it. */
public class PowerLineStructure extends Structure implements Paletted {
    public static final MapCodec<PowerLineStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i),
        Kind.CODEC.fieldOf("kind").forGetter(s -> s.kind),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_slope").forGetter(s -> s.maxSlope),
        Palette.CODEC.fieldOf("palette").forGetter(s -> s.palette)
    ).apply(i, PowerLineStructure::new));

    private final Kind kind;
    private final int maxSlope;
    private final Palette palette;

    public PowerLineStructure(StructureSettings settings, Kind kind, int maxSlope, Palette palette) {
        super(settings);
        this.kind = kind;
        this.maxSlope = maxSlope;
        this.palette = palette;
    }

    @Override
    public Palette materials() {
        return palette;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var stop = LinePlacement.at(context.seed(), context.chunkPos().x(), context.chunkPos().z());
        if (stop == null || !context.validBiome().test(VillageStructure.biome(context, stop.x(), stop.z()))) return Optional.empty();
        Integer station = stop.station() ? VillageStructure.floor(context, stop.x(), stop.z(), Kind.WASTE_SUBSTATION.pad, maxSlope) : null;
        // Exactly one of the two structures takes each stop.
        if (station != null != (kind == Kind.WASTE_SUBSTATION)) return Optional.empty();
        Integer y = station != null ? station : planted(context, stop);
        if (y == null) return Optional.empty();
        BlockPos at = new BlockPos(stop.x(), y, stop.z());
        return Optional.of(new GenerationStub(at, builder -> {
            var random = context.random();
            var id = context.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(this);
            // Buildings are drawn with the line running from north to south.
            Direction front = stop.alongX() ? Direction.EAST : Direction.SOUTH;
            if (random.nextBoolean()) front = front.getOpposite();
            builder.addPiece(new BuildingPiece(kind, random.nextLong(), random.nextInt(16), id, at, front, Direction.NORTH));
        }));
    }

    /** Pylons need no level ground. Legs go down as far as they must, and dunes have swallowed the foot of every other one. */
    private Integer planted(GenerationContext context, LinePlacement.Stop stop) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = -4; x <= 4; x += 4) for (int z = -4; z <= 4; z += 4) {
            var generator = context.chunkGenerator();
            int y = generator.getFirstOccupiedHeight(stop.x() + x, stop.z() + z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            if (y != generator.getFirstOccupiedHeight(stop.x() + x, stop.z() + z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState())) return null;
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        if (high - low > maxSlope) return null;
        long roll = Canvas.mix(context.seed(), stop.x(), 5, stop.z(), 6);
        int sunk = Canvas.unit(roll) < 0.5F ? 0 : 2 + (int) (Canvas.unit(Canvas.mix(roll, 1, 1, 1, 7)) * 10);
        return (low + high) / 2 - sunk;
    }

    @Override
    public StructureType<?> type() {
        return WindcatcherVillages.POWER_LINE.get();
    }
}
