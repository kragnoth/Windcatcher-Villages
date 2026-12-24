package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Canvas;
import com.kragnoth.windcatcher.build.Palette;
import com.kragnoth.windcatcher.world.StreamPlanner.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluids;

/**
 * All of a village's streams. They are one piece so that forks share banks: which columns are water is worked out
 * for the whole network first, then only the current chunk's columns are drawn.
 */
public class StreamPiece extends StructurePiece {
    private static final int MARGIN = 6, ABOVE = 6, BELOW = 10, BANK = 2;
    /** The pond's own water, which streams must not disturb. */
    private static final int POND = 5;

    private final BlockPos pond;
    private final long seed;
    private final Identifier village;
    private final List<List<Point>> arms;

    StreamPiece(BlockPos pond, List<List<Point>> arms, long seed, Identifier village) {
        super(WindcatcherVillages.STREAM.get(), 0, bounds(arms));
        this.pond = pond;
        this.arms = arms;
        this.seed = seed;
        this.village = village;
    }

    public StreamPiece(CompoundTag tag) {
        super(WindcatcherVillages.STREAM.get(), tag);
        pond = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0));
        seed = tag.getLongOr("Seed", 0);
        village = Identifier.parse(tag.getString("Village").orElseThrow());
        arms = new ArrayList<>();
        for (Tag t : tag.getListOrEmpty("Arms")) {
            int[] v = ((IntArrayTag) t).getAsIntArray();
            List<Point> arm = new ArrayList<>();
            for (int i = 0; i + 3 < v.length; i += 4) arm.add(new Point(v[i], v[i + 1], v[i + 2], v[i + 3]));
            arms.add(arm);
        }
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", pond.getX());
        tag.putInt("Y", pond.getY());
        tag.putInt("Z", pond.getZ());
        tag.putLong("Seed", seed);
        tag.putString("Village", village.toString());
        ListTag list = new ListTag();
        for (List<Point> arm : arms) {
            int[] v = new int[arm.size() * 4];
            for (int i = 0; i < arm.size(); i++) {
                Point p = arm.get(i);
                v[i * 4] = p.x();
                v[i * 4 + 1] = p.z();
                v[i * 4 + 2] = p.level();
                v[i * 4 + 3] = p.half();
            }
            list.add(new IntArrayTag(v));
        }
        tag.put("Arms", list);
    }

    public int arms() {
        return arms.size();
    }

    private static BoundingBox bounds(List<List<Point>> arms) {
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (List<Point> arm : arms) {
            for (Point p : arm) {
                x0 = Math.min(x0, p.x());
                x1 = Math.max(x1, p.x());
                y0 = Math.min(y0, p.level());
                y1 = Math.max(y1, p.level());
                z0 = Math.min(z0, p.z());
                z1 = Math.max(z1, p.z());
            }
        }
        return new BoundingBox(x0 - MARGIN, y0 - BELOW, z0 - MARGIN, x1 + MARGIN, y1 + ABOVE + 1, z1 + MARGIN);
    }

    private static long key(int x, int z) {
        return ChunkPos.pack(x, z);
    }

    private record Water(int level, int depth) {}

    private Map<Long, Water> water() {
        Map<Long, Water> cells = new HashMap<>();
        for (List<Point> arm : arms) {
            for (Point p : arm) {
                double half = p.half() / 10.0;
                int r = (int) Math.ceil(half);
                for (int x = p.x() - r; x <= p.x() + r; x++) {
                    for (int z = p.z() - r; z <= p.z() + r; z++) {
                        double d = Math.hypot(x - p.x(), z - p.z());
                        if (d + Canvas.unit(Canvas.mix(seed, x, 0, z, 311)) * 0.5 > half) continue;
                        if (Math.hypot(x - pond.getX(), z - pond.getZ()) < POND) continue;
                        Water next = new Water(p.level(), d < half - 0.9 ? 2 : 1);
                        cells.merge(key(x, z), next, (a, b) -> new Water(Math.min(a.level, b.level), Math.max(a.depth, b.depth)));
                    }
                }
            }
        }
        return cells;
    }

    /** One plank walkway per stream, on a stretch past the middle where the water is level. */
    private Set<Long> crossings(Map<Long, Water> water) {
        Set<Long> planks = new HashSet<>();
        for (List<Point> arm : arms) {
            for (int i = arm.size() * 3 / 5; i + 3 < arm.size() - 4; i++) {
                Point a = arm.get(i - 3), p = arm.get(i), b = arm.get(i + 3);
                if (a.level() != b.level()) continue;
                boolean alongX = Math.abs(b.x() - a.x()) > Math.abs(b.z() - a.z());
                Set<Long> line = new HashSet<>();
                boolean landed = true;
                for (int side = -1; side <= 1; side += 2) {
                    int k = side < 0 ? 0 : 1;
                    for (; k <= 5; k++) {
                        long cell = alongX ? key(p.x(), p.z() + k * side) : key(p.x() + k * side, p.z());
                        line.add(cell);
                        if (!water.containsKey(cell)) break;
                    }
                    landed &= k <= 5;
                }
                if (!landed) continue;
                planks.addAll(line);
                break;
            }
        }
        return planks;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource ignored,
                            BoundingBox box, ChunkPos chunk, BlockPos pos) {
        Palette palette = VillageStructure.palette(level.registryAccess(), village);
        Map<Long, Water> water = water();
        Set<Long> planks = crossings(water);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                Water here = water.get(key(x, z));
                boolean plank = planks.contains(key(x, z));
                if (here != null) channel(level, palette, here, x, z, plank);
                else bank(level, palette, water, x, z, plank);
                BuildingPiece.uproot(level, p, x, z, boundingBox.minY(), boundingBox.maxY() + 2);
            }
        }
        for (List<Point> arm : arms) {
            if (arm.getLast().half() == StreamPlanner.POOL) spring(level, box, palette, water, arm);
        }
        dryCane(level, box, water, p);
        BuildingPiece.steady(level, box, boundingBox, boundingBox.minY(), boundingBox.maxY() + 8);
    }

    /** Wild cane whose water the banks have covered. Looks one block past the chunk, as the cane may stand next door. */
    private void dryCane(WorldGenLevel level, BoundingBox box, Map<Long, Water> water, BlockPos.MutableBlockPos p) {
        for (int x = Math.max(box.minX() - 1, boundingBox.minX()); x <= Math.min(box.maxX() + 1, boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ() - 1, boundingBox.minZ()); z <= Math.min(box.maxZ() + 1, boundingBox.maxZ()); z++) {
                // Our own cane may be waiting for water that the next chunk has yet to draw.
                if (water.containsKey(key(x + 1, z)) || water.containsKey(key(x - 1, z)) || water.containsKey(key(x, z + 1)) || water.containsKey(key(x, z - 1))) continue;
                for (int y = boundingBox.minY(); y <= boundingBox.maxY() + 4; y++) {
                    BlockState state = level.getBlockState(p.set(x, y, z));
                    if (state.is(Blocks.SUGAR_CANE) && !state.canSurvive(level, p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** A low mossy arch at the far side of an end pool: an opening three wide, with the water running in under it. */
    private void spring(WorldGenLevel level, BoundingBox box, Palette palette, Map<Long, Water> water, List<Point> arm) {
        Point end = arm.getLast(), before = arm.get(Math.max(0, arm.size() - 6));
        Direction out = Direction.getApproximateNearest(end.x() - before.x(), 0, end.z() - before.z());
        int ox = out.getStepX(), oz = out.getStepZ(), reach = 0;
        while (water.containsKey(key(end.x() + ox * reach, end.z() + oz * reach))) {
            if (++reach > 4) return;
        }
        int top = end.level();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int back = 0; back <= 1; back++) {
            for (int side = -2; side <= 2; side++) {
                int x = end.x() + ox * (reach + back) - oz * side, z = end.z() + oz * (reach + back) + ox * side;
                if (!box.isInside(p.set(x, top, z)) || !boundingBox.isInside(p)) continue;
                boolean opening = back == 0 && Math.abs(side) < 2;
                boolean corner = Math.abs(side) == 2;
                if (corner && back == 1) continue;
                for (int y = top + 4; y >= top - 1; y--) {
                    p.set(x, y, z);
                    BlockState state;
                    if (y > top + 2) {
                        // Only clear what was growing here; a hillside above the arch stays.
                        if (solid(level, p)) continue;
                        state = Blocks.AIR.defaultBlockState();
                    } else if (y == top + 2) {
                        state = palette.pick(corner || back == 1 ? "spring_slab" : "spring_stone", Canvas.mix(seed, x, y, z, 321));
                    } else if (opening && y == top + 1) {
                        state = Blocks.AIR.defaultBlockState();
                    } else if (opening && y == top) {
                        state = Blocks.WATER.defaultBlockState();
                        level.scheduleTick(p.immutable(), Fluids.WATER, 0);
                    } else {
                        state = opening && side == 0 ? palette.pick("glow", 0) : palette.pick("spring_stone", Canvas.mix(seed, x, y, z, 321));
                    }
                    level.setBlock(p, state, 2);
                }
                for (int y = top - 2; y > top - BELOW && !solid(level, p.set(x, y, z)); y--) level.setBlock(p, palette.pick("spring_stone", y), 2);
            }
        }
    }

    private void channel(WorldGenLevel level, Palette palette, Water here, int x, int z, boolean plank) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // A tree from the chunk next door keeps its crown and trunk; cutting them at a fixed height would leave the rest hanging.
        BlockState trunk = null;
        for (int y = here.level + 1; y <= here.level + ABOVE; y++) {
            BlockState there = level.getBlockState(p.set(x, y, z));
            if (y <= here.level + 2 && upright(there)) trunk = there;
            else if (y <= here.level + 2 || !there.is(BlockTags.LOGS) && !there.is(BlockTags.LEAVES)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        int bed = here.level - here.depth;
        for (int y = here.level; y > bed; y--) {
            level.setBlock(p.set(x, y, z), Blocks.WATER.defaultBlockState(), 2);
            level.scheduleTick(p.immutable(), Fluids.WATER, 0);
        }
        // Patches two blocks wide, so the bed looks silted instead of speckled.
        level.setBlock(p.set(x, bed, z), palette.pick("stream_bed", Canvas.mix(seed, x >> 1, 0, z >> 1, 312)), 2);
        for (int y = bed - 1; y > here.level - BELOW && !solid(level, p.set(x, y, z)); y--) level.setBlock(p, palette.pick("fill", 0), 2);

        if (trunk != null) {
            for (int y = bed + 1; y <= here.level + 2; y++) level.setBlock(p.set(x, y, z), trunk, 2);
            return;
        }
        float roll = Canvas.unit(Canvas.mix(seed, x, 1, z, 313));
        if (here.depth == 2 && roll > 0.6F) level.setBlock(p.set(x, bed + 1, z), Blocks.SEAGRASS.defaultBlockState(), 2);
        if (plank) level.setBlock(p.set(x, here.level + 1, z), palette.pick("crossing", 0), 2);
        else if (roll < 0.09F) level.setBlock(p.set(x, here.level + 1, z), Blocks.LILY_PAD.defaultBlockState(), 2);
    }

    /** Holds the water in where the ground is low, slopes it back where it is high, and plants the edge. */
    private void bank(WorldGenLevel level, Palette palette, Map<Long, Water> water, int x, int z, boolean plank) {
        if (Math.hypot(x - pond.getX(), z - pond.getZ()) < POND) return;
        int hold = Integer.MIN_VALUE, limit = Integer.MAX_VALUE, base = 0;
        for (int dx = -BANK; dx <= BANK; dx++) {
            for (int dz = -BANK; dz <= BANK; dz++) {
                Water w = water.get(key(x + dx, z + dz));
                if (w == null) continue;
                int d = Math.max(Math.abs(dx), Math.abs(dz));
                if (w.level + d - 1 < limit) {
                    limit = w.level + d - 1;
                    base = w.level;
                }
                if (Math.abs(dx) + Math.abs(dz) == 1) hold = Math.max(hold, w.level);
            }
        }
        if (limit == Integer.MAX_VALUE) return;
        boolean edge = hold != Integer.MIN_VALUE;
        limit = Math.max(limit, hold);

        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = base + ABOVE;
        while (top > base - BELOW && (!solid(level, p.set(x, top, z)) || upright(level.getBlockState(p)))) {
            // Never bank up over a natural pool or the village pond.
            if (!level.getFluidState(p).isEmpty()) return;
            top--;
        }
        if (top == base + ABOVE) return;
        // A trunk holds the water as well as a bank would.
        if (upright(level.getBlockState(p.set(x, top + 1, z)))) return;
        BlockState skin = level.getBlockState(p.set(x, top, z));
        for (int y = top; y > limit; y--) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        for (int y = top + 1; edge && y < hold; y++) level.setBlock(p.set(x, y, z), palette.pick("fill", 0), 2);
        int surface = edge ? Math.max(hold, Math.min(top, limit)) : Math.min(top, limit);
        if (edge && Canvas.unit(Canvas.mix(seed, x >> 1, 2, z >> 1, 314)) < 0.75F) {
            skin = palette.pick("stream_bank", Canvas.mix(seed, x >> 1, 3, z >> 1, 315));
        }
        if (edge || surface != top) {
            level.setBlock(p.set(x, surface, z), skin, 2);
            if (surface != top) level.setBlock(p.set(x, surface + 1, z), Blocks.AIR.defaultBlockState(), 2);
        }
        if (!level.getBlockState(p.set(x, surface + 1, z)).isAir()) return;
        if (plank) {
            if (surface == hold) level.setBlock(p, palette.pick("crossing", 0), 2);
            return;
        }
        // Reeds stand in clumps right at the water; loose grass fills in behind them.
        if (!skin.is(BlockTags.SUBSTRATE_OVERWORLD)) return;
        float roll = Canvas.unit(Canvas.mix(seed, x, 4, z, 316));
        boolean clump = Canvas.unit(Canvas.mix(seed, x >> 2, 5, z >> 2, 317)) < 0.45F;
        if (surface == hold && clump && roll < 0.55F) {
            int tall = 1 + (int) (roll * 5.4F);
            for (int y = 1; y <= tall; y++) level.setBlock(p.set(x, surface + y, z), Blocks.SUGAR_CANE.defaultBlockState(), 2);
        } else if (roll > 0.72F) {
            level.setBlock(p.set(x, surface + 1, z), palette.pick("stream_plant", Canvas.mix(seed, x, 6, z, 318)), 2);
        }
    }

    private static boolean upright(BlockState state) {
        return state.is(BlockTags.LOGS) && state.getOptionalValue(BlockStateProperties.AXIS).orElse(null) == Direction.Axis.Y;
    }

    private static boolean solid(WorldGenLevel level, BlockPos at) {
        return level.getBlockState(at).isSolidRender();
    }
}
