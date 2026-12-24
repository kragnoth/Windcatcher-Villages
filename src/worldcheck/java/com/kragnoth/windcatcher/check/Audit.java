package com.kragnoth.windcatcher.check;

import com.mojang.logging.LogUtils;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Checks that every block in a finished structure is held up, joined to its neighbours and facing the right way. */
final class Audit {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    /** Rust & Rebar blocks whose facing points away from what holds them. They never check this themselves. */
    private static final Set<String> FIXED = Set.of("caged_lamp", "sodium_floodlight", "fluorescent_batten", "corrugated_sheet", "hazard_plate",
        "sign_danger", "sign_flammable", "sign_high_voltage", "sign_no_entry", "rusted_rung_ladder", "caged_rusted_ladder");
    private static final Set<String> STANDING = Set.of("mast_warning_lamp", "burning_barrel", "rusted_drum");
    private static final Set<String> HANGING = Set.of("hanging_bulb");

    static void run(ServerLevel level, BoundingBox b, String name) {
        Map<String, Integer> bad = new TreeMap<>();
        Map<String, Integer> fixtures = new TreeMap<>();
        int modded = 0, blocks = 0;
        for (BlockPos at : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            BlockPos p = at.immutable();
            BlockState s = level.getBlockState(p);
            if (s.isAir() || s.getBlock() instanceof LiquidBlock || s.getBlock() instanceof LeavesBlock) continue;
            blocks++;
            var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
            boolean rust = id.getNamespace().equals("rustandrebar");
            if (rust) modded++;
            if (!s.canSurvive(level, p)) note(bad, "unsupported", s, p);
            // Past the levelled ground, deserts hang sand over caves all by themselves.
            boolean ours = Math.hypot(p.getX() - b.getCenter().getX(), p.getZ() - b.getCenter().getZ()) <= b.getXSpan() / 2 - 2.5;
            // Well below the floor, the game adds its gravel pockets after us.
            ours &= p.getY() > b.minY() + 5;
            if (ours && s.getBlock() instanceof FallingBlock && FallingBlock.isFree(level.getBlockState(p.below()))) note(bad, "would fall", s, p);
            BlockState settled = Block.updateFromNeighbourShapes(s, level, p);
            // Mushroom caps show their skin on every side on purpose.
            // A wild giant mushroom's cap may take the top half of tall grass; the game does that everywhere.
            boolean capped = s.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock && level.getBlockState(p.above()).getBlock() instanceof HugeMushroomBlock;
            if (settled != s && !capped && !(s.getBlock() instanceof HugeMushroomBlock)) note(bad, "not joined up", s, p);
            Direction away = null;
            if (rust && FIXED.contains(id.getPath())) {
                away = s.hasProperty(BlockStateProperties.FACING) ? s.getValue(BlockStateProperties.FACING) : s.getValue(BlockStateProperties.HORIZONTAL_FACING);
            } else if (rust && STANDING.contains(id.getPath())) away = Direction.UP;
            else if (rust && HANGING.contains(id.getPath())) away = Direction.DOWN;
            if (away != null && !level.getBlockState(p.relative(away.getOpposite())).isFaceSturdy(level, p.relative(away.getOpposite()), away, SupportType.CENTER)) {
                note(bad, "not touching its surface", s, p);
            }
            if (away != null || s.getLightEmission(level, p) > 0 || s.getBlock() instanceof LadderBlock) {
                fixtures.merge(id.getPath() + (away == null ? "" : " from " + away.getOpposite()), 1, Integer::sum);
            }
        }
        floating(level, b, bad);
        LOG.info("CHECK audit {}: {} blocks, {} from Rust & Rebar, problems {}", name, blocks, modded, bad.isEmpty() ? "none" : bad);
        LOG.info("CHECK fixtures {}: {}", name, fixtures);
        reach(level, b, name);
        for (var trader : level.getEntitiesOfClass(net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader.class, net.minecraft.world.phys.AABB.of(b))) {
            boolean ok = level.noCollision(trader) && trader.isPersistenceRequired() && !trader.getOffers().isEmpty();
            LOG.info("CHECK {} {}: at {}, {} offers", ok ? "trader" : "bad: trader stuck or empty", name, trader.blockPosition().toShortString(), trader.getOffers().size());
        }
    }

    /** The pit has to hold: nothing pouring in, no cave mouths, nothing hanging, and its ladders and loot in order. */
    static void quarry(ServerLevel level, com.kragnoth.windcatcher.world.QuarryPiece q) {
        BoundingBox b = q.getBoundingBox();
        Map<String, Integer> bad = new TreeMap<>(), ores = new TreeMap<>(), fixtures = new TreeMap<>();
        int dug = 0, deepest = Integer.MAX_VALUE;
        for (int x = b.minX() + 2; x <= b.maxX() - 2; x++) for (int z = b.minZ() + 2; z <= b.maxZ() - 2; z++) {
            int floor = q.level(x, z), top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            if (Math.hypot(x - b.getCenter().getX(), z - b.getCenter().getZ()) > 67) continue;
            for (int y = Math.max(floor + 1, b.minY()); y <= b.maxY(); y++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState s = level.getBlockState(p);
                if (y > top && s.isAir()) break;
                if (!s.getFluidState().isEmpty()) note(bad, "liquid in the pit", s, p);
                if (!s.canSurvive(level, p)) note(bad, "unsupported", s, p);
                if (s.getBlock() instanceof LadderBlock) fixtures.merge(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1, Integer::sum);
            }
            if (floor <= top) {
                dug++;
                deepest = Math.min(deepest, floor);
                BlockPos p = new BlockPos(x, floor, z);
                if (top == floor && level.getBlockState(p).getBlock() instanceof FallingBlock && FallingBlock.isFree(level.getBlockState(p.below()))) note(bad, "would fall", level.getBlockState(p), p);
                // Under a leaning trunk at the rim there is simply air.
                if (level.getBlockState(p).isAir() && !level.getBlockState(new BlockPos(x, top, z)).is(net.minecraft.tags.BlockTags.LOGS)) note(bad, "hole in the floor", level.getBlockState(p), p);
            }
            for (int y = Math.min(floor, top); y > Math.min(floor, top) - 10; y--) {
                String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(x, y, z)).getBlock()).getPath();
                if (id.endsWith("_ore") || id.startsWith("raw_")) ores.merge(id.replace("deepslate_", ""), 1, Integer::sum);
            }
        }
        LOG.info("CHECK audit quarry: {} columns, floor at y {}, problems {}", dug, deepest, bad.isEmpty() ? "none" : bad);
        LOG.info("CHECK ores in the walls {}, ladders {}", ores, fixtures);
        reach(level, b, "quarry", q);
    }

    /** Anything not connected to the ground, even by a corner. */
    private static void floating(ServerLevel level, BoundingBox in, Map<String, Integer> bad) {
        // Trees at the edge may stand on a trunk outside it, so look further out than the part being judged.
        BoundingBox b = new BoundingBox(in.minX() - 12, in.minY(), in.minZ() - 12, in.maxX() + 12, in.maxY() + 12, in.maxZ() + 12);
        Set<BlockPos> held = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.minY() + 9, b.maxZ())) {
            if (solid(level, p) && held.add(p.immutable())) queue.add(p.immutable());
        }
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (b.isInside(q) && !held.contains(q) && solid(level, q)) { held.add(q.immutable()); queue.add(q.immutable()); }
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(in.minX(), in.minY(), in.minZ(), in.maxX(), in.maxY(), in.maxZ())) {
            // Snow lies on treetops, and leaves do not count as holding anything here.
            boolean snowy = level.getBlockState(p).is(Blocks.SNOW) && level.getBlockState(p.below()).getBlock() instanceof LeavesBlock;
            if (solid(level, p) && !snowy && !held.contains(p)) note(bad, "floating", level.getBlockState(p), p.immutable());
        }
    }

    private static boolean solid(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && !(s.getBlock() instanceof LeavesBlock);
    }

    private static void note(Map<String, Integer> bad, String what, BlockState s, BlockPos p) {
        if (bad.merge(what, 1, Integer::sum) <= 4) LOG.info("CHECK bad: {} {} at {}", what, s, p.toShortString());
    }

    /** Walks in from the edge with single jumps, short drops and ladders, and counts the barrels that come within reach. */
    private static void reach(ServerLevel level, BoundingBox b, String name) {
        reach(level, b, name, null);
    }

    private static void reach(ServerLevel level, BoundingBox b, String name, com.kragnoth.windcatcher.world.QuarryPiece pit) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BoundingBox around = b.inflatedBy(3);
        for (int x = around.minX(); x <= around.maxX(); x++) for (int z = around.minZ(); z <= around.maxZ(); z++) {
            if (x != around.minX() && x != around.maxX() && z != around.minZ() && z != around.maxZ()) continue;
            for (int y = b.maxY(); y > b.minY(); y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (stand(level, p)) { if (seen.add(p)) queue.add(p); break; }
            }
        }
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = p.relative(d);
                if (free(level, p.above(2)) && stand(level, side.above())) add(seen, queue, side.above(), around);
                if (free(level, side) && free(level, side.above())) {
                    for (int drop = 0; drop <= 3; drop++) if (stand(level, side.below(drop))) { add(seen, queue, side.below(drop), around); break; }
                }
                // One corner at a time, on the level or up one.
                BlockPos corner = side.relative(d.getClockWise()), other = p.relative(d.getClockWise());
                for (int up = 0; up <= 1; up++) {
                    boolean clear = free(level, p.above(1 + up)) && free(level, side.above(up)) && free(level, side.above(1 + up))
                        || free(level, p.above(1 + up)) && free(level, other.above(up)) && free(level, other.above(1 + up));
                    if (clear && stand(level, corner.above(up))) add(seen, queue, corner.above(up), around);
                }
            }
            if (ladder(level, p) && free(level, p.above()) && free(level, p.above(2))) add(seen, queue, p.above(), around);
            if (ladder(level, p.below())) add(seen, queue, p.below(), around);
        }
        BlockPos highest = seen.stream().max(java.util.Comparator.comparingInt(BlockPos::getY)).orElse(BlockPos.ZERO);
        int barrels = 0, reached = 0;
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            if (!level.getBlockState(p).is(Blocks.BARREL)) continue;
            // Below the pit lie only the game's own trial chambers, which have barrels too.
            if (pit != null && p.getY() < pit.level(p.getX(), p.getZ())) continue;
            barrels++;
            boolean near = false;
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 1, 2))) near |= seen.contains(q);
            if (near) reached++;
            else {
                LOG.info("CHECK bad: cannot reach barrel at {}, highest point reached {}", p.toShortString(), highest.toShortString());
                BlockPos.betweenClosedStream(p.offset(-9, -7, -9), p.offset(9, 2, 9)).filter(q -> ladder(level, q)).map(BlockPos::immutable).forEach(q ->
                    LOG.info("CHECK rung at {}, way there {}, beside {}", q.subtract(p).toShortString(), seen.contains(q), Direction.Plane.HORIZONTAL.stream().map(d -> d + "=" + BuiltInRegistries.BLOCK.getKey(level.getBlockState(q.relative(d)).getBlock()).getPath() + (seen.contains(q.relative(d)) ? "*" : "")).toList()));
                // Name what stands round the place where the way ends.
                Map<String, String> round = new TreeMap<>();
                for (BlockPos q : BlockPos.betweenClosed(highest.offset(-3, -1, -3), highest.offset(3, 3, 3))) {
                    if (!free(level, q)) round.merge(BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).getPath(), q.subtract(highest).toShortString(), (l, r) -> l.length() > 90 ? l : l + " / " + r);
                }
                LOG.info("CHECK around the end of the way: {}", round);
                BlockPos.betweenClosedStream(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()).filter(q -> level.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.WeatheringCopper && !seen.contains(q.above()))
                    .map(BlockPos::immutable).sorted(java.util.Comparator.comparingInt(BlockPos::getY)).limit(4)
                    .forEach(q -> LOG.info("CHECK step out of reach {}: above it {}, {}", q.subtract(b.getCenter()).atY(q.getY() - 232).toShortString(), level.getBlockState(q.above()), level.getBlockState(q.above(2))));
                for (int y = -1; y <= 3; y++) {
                    for (int z = -4; z <= 4; z++) {
                        StringBuilder row = new StringBuilder();
                        for (int x = -4; x <= 4; x++) {
                            BlockPos q = highest.offset(x, y, z);
                            row.append(seen.contains(q) ? '*' : free(level, q) ? '.' : '#');
                        }
                        if (System.getProperty("windcatcher.check").contains("many")) LOG.info("CHECK map y{} {}", y, row);
                    }
                }
            }
        }
        LOG.info("CHECK reach {}: {} of {} barrels", name, reached, barrels);
    }

    private static void add(Set<BlockPos> seen, ArrayDeque<BlockPos> queue, BlockPos p, BoundingBox in) {
        if (in.isInside(p) && seen.add(p)) queue.add(p);
    }

    private static boolean ladder(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getBlock() instanceof LadderBlock;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        return ladder(level, p) || level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private static boolean stand(ServerLevel level, BlockPos p) {
        if (!free(level, p) || !free(level, p.above())) return false;
        if (ladder(level, p) || ladder(level, p.below())) return true;
        var under = level.getBlockState(p.below()).getCollisionShape(level, p.below());
        return !under.isEmpty() && under.max(Direction.Axis.Y) > 0.4 && under.max(Direction.Axis.Y) <= 1;
    }

    private Audit() {}
}
