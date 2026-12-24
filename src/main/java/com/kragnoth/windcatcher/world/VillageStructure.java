package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Kind;
import com.kragnoth.windcatcher.build.Palette;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/**
 * Lays out a whole village once, when the structure starts. What a village is made of (its buildings, distances
 * and materials) comes from JSON, so a new family needs data plus any new {@link Kind}s, not a new structure.
 */
public class VillageStructure extends Structure implements Paletted {
    /** {@code min}..{@code max} buildings of one kind, {@code near}..{@code far} blocks from the centre. */
    public record Ring(Kind kind, int min, int max, int near, int far) {
        static final Codec<Ring> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(Ring::kind),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min").forGetter(Ring::min),
            ExtraCodecs.POSITIVE_INT.fieldOf("max").forGetter(Ring::max),
            ExtraCodecs.POSITIVE_INT.fieldOf("near").forGetter(Ring::near),
            ExtraCodecs.POSITIVE_INT.fieldOf("far").forGetter(Ring::far)
        ).apply(i, Ring::new));
    }

    public static final MapCodec<VillageStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i),
        Kind.CODEC.fieldOf("centre").forGetter(s -> s.centre),
        Ring.CODEC.listOf().fieldOf("rings").forGetter(s -> s.rings),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_buildings", 6).forGetter(s -> s.minBuildings),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("max_slope", 5).forGetter(s -> s.maxSlope),
        Codec.BOOL.optionalFieldOf("paths", true).forGetter(s -> s.paths),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("streams", 0).forGetter(s -> s.streams),
        Palette.CODEC.fieldOf("palette").forGetter(s -> s.palette)
    ).apply(i, VillageStructure::new));

    private static final int GAP = 3;

    private final Kind centre;
    private final List<Ring> rings;
    private final int minBuildings;
    private final int maxSlope;
    private final boolean paths;
    private final int streams;
    private final Palette palette;

    public VillageStructure(StructureSettings settings, Kind centre, List<Ring> rings, int minBuildings, int maxSlope, boolean paths, int streams, Palette palette) {
        super(settings);
        this.centre = centre;
        this.rings = rings;
        this.minBuildings = minBuildings;
        this.maxSlope = maxSlope;
        this.paths = paths;
        this.streams = streams;
        this.palette = palette;
    }

    /** Materials of the given village type. Pieces save only the id, and look the palette up when they are drawn. */
    public static Palette palette(RegistryAccess registries, ResourceLocation village) {
        return registries.registryOrThrow(Registries.STRUCTURE).get(village) instanceof Paletted v ? v.materials() : Palette.EMPTY;
    }

    @Override
    public Palette materials() {
        return palette;
    }

    private static final int WIDE = 18;
    private static final int[] LOOK = {0, 1, -1, 2, -2};

    private record Plot(Kind kind, BlockPos at, Direction front) {}

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int cx = context.chunkPos().getMiddleBlockX(), cz = context.chunkPos().getMiddleBlockZ();
        // Terrain sampling is slow, so rule out the wrong biome before looking at any plots.
        if (!context.validBiome().test(biome(context, cx, cz))) return Optional.empty();

        List<Plot> plots = layout(context, cx, cz);
        if (plots.size() - 1 < minBuildings) return Optional.empty();
        return Optional.of(new GenerationStub(plots.getFirst().at, builder -> assemble(builder, plots, context)));
    }

    static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome(GenerationContext context, int x, int z) {
        int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        return context.chunkGenerator().getBiomeSource().getNoiseBiome(
            QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), context.randomState().sampler());
    }

    private List<Plot> layout(GenerationContext context, int cx, int cz) {
        RandomSource random = context.random();
        List<Plot> plots = new ArrayList<>();
        Integer middle = floor(context, cx, cz, centre);
        boolean alone = rings.isEmpty() && !paths;
        // The biggest ruins would hardly ever land on level ground by luck, so they look around for it.
        for (int i = 1; middle == null && alone && centre.pad >= WIDE && i < 25; i++) {
            int x = cx + LOOK[i % 5] * 24, z = cz + LOOK[i / 5] * 24;
            if (!context.validBiome().test(biome(context, x, z))) continue;
            middle = floor(context, x, z, centre);
            if (middle == null) continue;
            cx = x;
            cz = z;
        }
        if (middle == null) return plots;
        plots.add(new Plot(centre, new BlockPos(cx, middle, cz), alone ? Direction.Plane.HORIZONTAL.getRandomDirection(random) : Direction.SOUTH));

        for (Ring ring : rings) {
            int count = ring.min + random.nextInt(ring.max - ring.min + 1);
            double turn = random.nextDouble() * Math.PI * 2;
            for (int n = 0; n < count; n++) {
                for (int attempt = 0; attempt < 14; attempt++) {
                    double angle = turn + Math.PI * 2 * n / count + Math.toRadians((random.nextDouble() * 40 - 20) * (1 + attempt * 0.7));
                    double distance = ring.near + random.nextDouble() * (ring.far - ring.near);
                    int x = cx + (int) Math.round(Math.cos(angle) * distance);
                    int z = cz + (int) Math.round(Math.sin(angle) * distance);
                    if (crowded(plots, ring.kind, x, z)) continue;
                    Integer at = floor(context, x, z, ring.kind);
                    if (at == null || Math.abs(at - middle) > maxSlope * 3) continue;
                    plots.add(new Plot(ring.kind, new BlockPos(x, at, z), Direction.getNearest(cx - x, 0, cz - z)));
                    break;
                }
            }
        }
        return plots;
    }

    private static boolean crowded(List<Plot> plots, Kind kind, int x, int z) {
        for (Plot p : plots) {
            if (Math.hypot(p.at.getX() - x, p.at.getZ() - z) < p.kind.pad + kind.pad + GAP) return true;
        }
        return false;
    }

    /** The plot's median ground height, or null if it is wet or too steep to build on. */
    private Integer floor(GenerationContext context, int x, int z, Kind kind) {
        // What lies in untouched land takes it as it comes.
        return floor(context, x, z, kind.pad, kind.wild() ? maxSlope + 5 : maxSlope);
    }

    static Integer floor(GenerationContext context, int x, int z, int r, int maxSlope) {
        int[] heights = new int[9];
        for (int i = 0; i < 9; i++) {
            int px = x + (i % 3 - 1) * r * 4 / 5, pz = z + (i / 3 - 1) * r * 4 / 5;
            var generator = context.chunkGenerator();
            heights[i] = generator.getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            int surface = generator.getFirstOccupiedHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            if (surface != heights[i]) return null;
        }
        java.util.Arrays.sort(heights);
        // Wide plots cover more ground, so they tolerate a little more fall across them.
        return heights[8] - heights[0] > maxSlope + r / 4 ? null : heights[4];
    }

    private void assemble(StructurePiecesBuilder builder, List<Plot> plots, GenerationContext context) {
        RandomSource random = context.random();
        ResourceLocation id = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(this);
        Direction wind = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos middle = plots.getFirst().at;
        int variant = random.nextInt(16);
        for (Plot plot : plots) {
            builder.addPiece(new BuildingPiece(plot.kind, random.nextLong(), variant++, id, plot.at, plot.front, wind));
        }
        // Streams come after the buildings, so they cut through the mounds and not the other way round.
        if (streams > 0) {
            long seed = random.nextLong();
            var houses = plots.subList(1, plots.size()).stream()
                .map(p -> new StreamPlanner.Keepout(p.at.getX(), p.at.getZ(), p.kind.pad)).toList();
            var arms = new StreamPlanner(context, middle, centre.pad, houses, seed).plan(streams);
            if (!arms.isEmpty()) builder.addPiece(new StreamPiece(middle, arms, seed, id));
        }
        if (!paths) return;
        for (Plot plot : plots.subList(1, plots.size())) {
            double dx = plot.at.getX() - middle.getX(), dz = plot.at.getZ() - middle.getZ();
            double length = Math.hypot(dx, dz);
            double from = centre.pad + 1, to = length - plot.kind.pad - 1;
            if (to - from < 3) continue;
            builder.addPiece(new PathPiece(
                middle.getX() + (int) (dx / length * from), middle.getZ() + (int) (dz / length * from),
                middle.getX() + (int) (dx / length * to), middle.getZ() + (int) (dz / length * to),
                middle.getY(), random.nextLong(), id));
        }
    }

    @Override
    public StructureType<?> type() {
        return WindcatcherVillages.VILLAGE.get();
    }
}
