package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Canvas;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Stops along lines that cross the whole world in gentle bends. Everything follows from the world seed alone, so a stop
 * needs to know nothing of its neighbours to stand in line with them. All lines of a world run the same way.
 */
public class LinePlacement extends ClearSpreadPlacement {
    /** Chunks from stop to stop, and from line to line (a multiple of the first). */
    private static final int STEP = 3, GAP = 48;
    /** Stops in a stretch, which is there or missing as a whole, and stops per substation. */
    private static final int STRETCH = 40, STATIONS = 8;

    /** @param x middle of the stop, in blocks */
    public record Stop(int x, int z, boolean station, boolean alongX) {}

    public static final MapCodec<LinePlacement> LINE_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(p -> p.salt()),
        Clear.CODEC.listOf().fieldOf("keep_clear").forGetter(p -> p.keepClear())
    ).apply(i, LinePlacement::new));

    public LinePlacement(int salt, List<Clear> keepClear) {
        super(STEP, 1, salt, keepClear);
    }

    /** The stop in this chunk, or null. */
    public static Stop at(long seed, int chunkX, int chunkZ) {
        boolean alongX = alongX(seed);
        int along = alongX ? chunkX : chunkZ, across = alongX ? chunkZ : chunkX;
        if (Math.floorMod(along, STEP) != 1) return null;
        int line = Math.floorDiv(across, GAP), i = Math.floorDiv(along, STEP), block = across(seed, line, i);
        if (block >> 4 != across || !stands(seed, line, i)) return null;
        boolean station = Math.floorMod(i, STATIONS) == (int) (roll(seed, line, Math.floorDiv(i, STATIONS), 3) * STATIONS);
        int here = along * 16 + 8;
        return alongX ? new Stop(here, block, station, true) : new Stop(block, here, station, false);
    }

    private static boolean alongX(long seed) {
        return roll(seed, 0, 0, 1) < 0.5F;
    }

    private static boolean stands(long seed, int line, int i) {
        return roll(seed, line, Math.floorDiv(i, STRETCH), 2) < 0.85F;
    }

    private static int across(long seed, int line, int i) {
        int bend = Math.floorDiv(i, 16);
        double t = Math.floorMod(i, 16) / 16.0;
        t = t * t * (3 - 2 * t);
        double wander = roll(seed, line, bend, 5) * (1 - t) + roll(seed, line, bend + 1, 5) * t;
        return (int) Math.round((line + 0.5) * GAP * 16 + (roll(seed, line, 0, 4) - 0.5) * 300 + (wander - 0.5) * 150);
    }

    private static float roll(long seed, int a, int b, int salt) {
        return Canvas.unit(Canvas.mix(seed, a, 77, b, salt));
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        boolean alongX = alongX(seed);
        int i = Math.floorDiv(alongX ? chunkX : chunkZ, STEP), across = alongX ? chunkZ : chunkX;
        int cell = Math.floorDiv(across, STEP), on = across(seed, Math.floorDiv(across, GAP), i) >> 4;
        // Where no line comes through, any chunk of the cell will do: the check below turns it down.
        int found = Math.floorDiv(on, STEP) == cell ? on : cell * STEP;
        return alongX ? new ChunkPos(i * STEP + 1, found) : new ChunkPos(found, i * STEP + 1);
    }

    @Override
    public boolean applyAdditionalChunkRestrictions(int chunkX, int chunkZ, long seed) {
        return at(seed, chunkX, chunkZ) != null;
    }

    @Override
    public StructurePlacementType<?> type() {
        return WindcatcherVillages.LINE.get();
    }
}
