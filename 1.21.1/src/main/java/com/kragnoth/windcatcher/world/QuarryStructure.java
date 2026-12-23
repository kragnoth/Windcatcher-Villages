package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Kind;
import com.kragnoth.windcatcher.build.Palette;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/** One open pit, with wrecks on its rim. */
public class QuarryStructure extends Structure implements Paletted {
    public static final MapCodec<QuarryStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i),
        ExtraCodecs.POSITIVE_INT.optionalFieldOf("max_depth", 64).forGetter(s -> s.maxDepth),
        ExtraCodecs.POSITIVE_INT.optionalFieldOf("max_slope", 22).forGetter(s -> s.maxSlope),
        Palette.CODEC.fieldOf("palette").forGetter(s -> s.palette)
    ).apply(i, QuarryStructure::new));

    private final int maxDepth;
    private final int maxSlope;
    private final Palette palette;

    public QuarryStructure(StructureSettings settings, int maxDepth, int maxSlope, Palette palette) {
        super(settings);
        this.maxDepth = maxDepth;
        this.maxSlope = maxSlope;
        this.palette = palette;
    }

    @Override
    public Palette materials() {
        return palette;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int cx = context.chunkPos().getMiddleBlockX(), cz = context.chunkPos().getMiddleBlockZ();
        Integer middle = height(context, cx, cz);
        if (middle == null) return Optional.empty();
        var biome = context.chunkGenerator().getBiomeSource().getNoiseBiome(
            QuartPos.fromBlock(cx), QuartPos.fromBlock(middle), QuartPos.fromBlock(cz), context.randomState().sampler());
        if (!context.validBiome().test(biome)) return Optional.empty();
        // Dry and fairly level right out past the rim, so no lake or river drains into the pit.
        int low = middle, high = middle, sum = 0, count = 0;
        for (int r = 16; r <= QuarryPiece.REACH; r += 9) {
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6 + r;
                Integer h = height(context, cx + (int) (Math.cos(angle) * r), cz + (int) (Math.sin(angle) * r));
                if (h == null) return Optional.empty();
                low = Math.min(low, h);
                high = Math.max(high, h);
                sum += h;
                count++;
            }
        }
        if (high - low > maxSlope) return Optional.empty();
        int rim = sum / count, bottom = Math.max(rim - maxDepth, context.heightAccessor().getMinBuildHeight() + 20);
        return Optional.of(new GenerationStub(new BlockPos(cx, middle, cz), builder -> assemble(builder, context, new BlockPos(cx, bottom, cz), rim)));
    }

    private static Integer height(GenerationContext context, int x, int z) {
        var generator = context.chunkGenerator();
        int ground = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        return ground == generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) ? ground : null;
    }

    private void assemble(StructurePiecesBuilder builder, GenerationContext context, BlockPos bottom, int rim) {
        RandomSource random = context.random();
        ResourceLocation id = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(this);
        builder.addPiece(new QuarryPiece(bottom, rim, random.nextLong(), id));
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 4; i++) {
            Kind kind = i % 2 == 0 ? Kind.WASTE_CONTAINER : Kind.WASTE_SCRAP;
            double angle = turn + i * Math.PI / 2;
            int x = bottom.getX() + (int) (Math.cos(angle) * 72), z = bottom.getZ() + (int) (Math.sin(angle) * 72);
            Integer at = height(context, x, z);
            if (at == null) continue;
            boolean flat = true;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Integer h = height(context, x + d.getStepX() * kind.pad, z + d.getStepZ() * kind.pad);
                flat &= h != null && Math.abs(h - at) <= 3;
            }
            if (flat) builder.addPiece(new BuildingPiece(kind, random.nextLong(), random.nextInt(16), id, new BlockPos(x, at, z),
                Direction.getNearest(bottom.getX() - x, 0, bottom.getZ() - z), Direction.WEST));
        }
    }

    @Override
    public StructureType<?> type() {
        return WindcatcherVillages.QUARRY.get();
    }
}
