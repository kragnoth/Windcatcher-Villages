package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Canvas;
import com.kragnoth.windcatcher.build.Palette;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A worn trail between two points: broken runs with sideways jogs, following the ground. */
public class PathPiece extends StructurePiece {
    private final int x0, z0, x1, z1;
    private final long seed;
    private final Identifier village;

    public PathPiece(int x0, int z0, int x1, int z1, int y, long seed, Identifier village) {
        super(WindcatcherVillages.PATH.get(), 0, new BoundingBox(
            Math.min(x0, x1) - 3, y - 24, Math.min(z0, z1) - 3, Math.max(x0, x1) + 3, y + 24, Math.max(z0, z1) + 3));
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
        this.seed = seed;
        this.village = village;
    }

    public PathPiece(CompoundTag tag) {
        super(WindcatcherVillages.PATH.get(), tag);
        x0 = tag.getIntOr("X0", 0);
        z0 = tag.getIntOr("Z0", 0);
        x1 = tag.getIntOr("X1", 0);
        z1 = tag.getIntOr("Z1", 0);
        seed = tag.getLongOr("Seed", 0);
        this.village = Identifier.parse(tag.getString("Village").orElseThrow());
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X0", x0);
        tag.putInt("Z0", z0);
        tag.putInt("X1", x1);
        tag.putInt("Z1", z1);
        tag.putLong("Seed", seed);
        tag.putString("Village", village.toString());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource ignored,
                            BoundingBox box, ChunkPos chunk, BlockPos pos) {
        Palette palette = VillageStructure.palette(level.registryAccess(), village);
        RandomSource random = RandomSource.create(seed);
        double length = Math.hypot(x1 - x0, z1 - z0);
        if (length < 1) return;
        double ux = (x1 - x0) / length, uz = (z1 - z0) / length;
        int run = 0, jog = 0;
        boolean on = false;
        for (int i = 0; i <= length; i++) {
            if (run-- <= 0) {
                on = !on;
                run = on ? 3 + random.nextInt(5) : 2 + random.nextInt(4);
                jog = random.nextInt(3) - 1;
            }
            boolean wide = random.nextInt(3) > 0;
            if (!on) continue;
            int x = (int) Math.round(x0 + ux * i - uz * jog);
            int z = (int) Math.round(z0 + uz * i + ux * jog);
            tile(level, box, palette, x, z);
            if (wide) tile(level, box, palette, Math.abs(ux) > Math.abs(uz) ? x : x + 1, Math.abs(ux) > Math.abs(uz) ? z + 1 : z);
        }
    }

    private void tile(WorldGenLevel level, BoundingBox box, Palette palette, int x, int z) {
        if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) return;
        BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
        BlockState there = level.getBlockState(at);
        if (!there.getFluidState().isEmpty() || !there.isSolidRender()) return;
        level.setBlock(at, palette.pick("path", Canvas.mix(seed, x, 0, z, 5)), 2);
        BuildingPiece.uproot(level, new BlockPos.MutableBlockPos(), x, z, at.getY() + 1, at.getY() + 2);
    }
}
