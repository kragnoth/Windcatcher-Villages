package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.build.Canvas;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

/**
 * Finds winding routes from a village's pond, between its houses and out past them. Water levels are settled here,
 * where the whole terrain can be asked for, and only ever stay level or step down on the way out.
 */
final class StreamPlanner {
    /** A place the water must keep away from. */
    record Keepout(int x, int z, int radius) {}
    /** One point of a stream: centre line, water surface, and half the width in tenths of a block. */
    record Point(int x, int z, int level, int half) {}

    /** Half-width that marks the pool at a stream's dry end. */
    static final int POOL = 26;

    private static final int STEP = 3, REACH = 17, SIZE = REACH * 2 + 1;
    private static final int CLEARANCE = 4;
    private static final int DEEPEST_CUT = 3, TALLEST_FALL = 4;

    private final GenerationContext context;
    private final BlockPos pond;
    private final int pondPad;
    private final List<Keepout> houses;
    private final long seed;

    StreamPlanner(GenerationContext context, BlockPos pond, int pondPad, List<Keepout> houses, long seed) {
        this.context = context;
        this.pond = pond;
        this.pondPad = pondPad;
        this.houses = houses;
        this.seed = seed;
    }

    List<List<Point>> plan(int wanted) {
        double[] cost = new double[SIZE * SIZE];
        int[] from = new int[SIZE * SIZE];
        search(cost, from);

        // The cheapest way out in each of twelve directions, best first.
        int[] exits = new int[12];
        Arrays.fill(exits, -1);
        for (int i = 0; i < cost.length; i++) {
            int gx = i % SIZE - REACH, gz = i / SIZE - REACH;
            double d = Math.hypot(gx, gz);
            if (d < REACH - 1.5 || d > REACH || cost[i] == Double.MAX_VALUE) continue;
            int sector = Math.floorMod((int) Math.floor(Math.atan2(gz, gx) / Math.PI * 6), 12);
            if (exits[sector] < 0 || cost[i] < cost[exits[sector]]) exits[sector] = i;
        }
        List<Integer> order = new ArrayList<>();
        for (int e : exits) if (e >= 0) order.add(e);
        order.sort(Comparator.comparingDouble(e -> cost[e]));

        List<List<Point>> arms = new ArrayList<>();
        List<Double> angles = new ArrayList<>();
        for (int exit : order) {
            if (arms.size() == wanted) break;
            double angle = Math.atan2(exit / SIZE - REACH, exit % SIZE - REACH);
            boolean close = angles.stream().anyMatch(a -> Math.abs(Math.IEEEremainder(a - angle, Math.PI * 2)) < Math.toRadians(80));
            if (close) continue;
            List<Point> arm = settle(smooth(trace(from, exit)));
            if (arm == null) continue;
            arms.add(arm);
            angles.add(angle);
        }
        return arms;
    }

    /** Cheapest paths outward over a coarse grid. Patchy random costs are what make the streams wander. */
    private void search(double[] cost, int[] from) {
        Arrays.fill(cost, Double.MAX_VALUE);
        Arrays.fill(from, -1);
        record Step(int cell, double cost) {}
        var queue = new PriorityQueue<Step>(Comparator.comparingDouble(Step::cost));
        int start = REACH * SIZE + REACH;
        cost[start] = 0;
        queue.add(new Step(start, 0));
        while (!queue.isEmpty()) {
            Step at = queue.poll();
            if (at.cost > cost[at.cell]) continue;
            int x = at.cell % SIZE, z = at.cell / SIZE;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int nx = x + dx, nz = z + dz;
                    if ((dx == 0 && dz == 0) || nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE) continue;
                    double enter = price(nx - REACH, nz - REACH);
                    if (enter < 0) continue;
                    int cell = nz * SIZE + nx;
                    double total = at.cost + enter * Math.hypot(dx, dz);
                    if (total < cost[cell]) {
                        cost[cell] = total;
                        from[cell] = at.cell;
                        queue.add(new Step(cell, total));
                    }
                }
            }
        }
    }

    /** Cost of entering a grid cell, or -1 if a house is in the way. Passing near a house is cheaper than open ground. */
    private double price(int gx, int gz) {
        double nearest = Double.MAX_VALUE;
        for (Keepout h : houses) {
            nearest = Math.min(nearest, Math.hypot(pond.getX() + gx * STEP - h.x, pond.getZ() + gz * STEP - h.z) - h.radius);
        }
        if (nearest < CLEARANCE) return -1;
        return 1 + Canvas.unit(Canvas.mix(seed, gx >> 1, 0, gz >> 1, 301)) * 5 + (nearest > 10 ? 1.5 : 0);
    }

    private List<double[]> trace(int[] from, int exit) {
        List<double[]> line = new ArrayList<>();
        for (int c = exit; c >= 0; c = from[c]) {
            line.add(new double[] {pond.getX() + (c % SIZE - REACH) * STEP, pond.getZ() + (c / SIZE - REACH) * STEP});
        }
        Collections.reverse(line);
        return line;
    }

    /** Corner cutting, twice: turns grid steps into bends. */
    private static List<double[]> smooth(List<double[]> line) {
        for (int pass = 0; pass < 2; pass++) {
            List<double[]> next = new ArrayList<>();
            next.add(line.getFirst());
            for (int i = 0; i + 1 < line.size(); i++) {
                double[] a = line.get(i), b = line.get(i + 1);
                next.add(new double[] {a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25});
                next.add(new double[] {a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75});
            }
            next.add(line.getLast());
            line = next;
        }
        return line;
    }

    /** Gives every point a water level, ending the stream where the ground no longer suits it. Null if it is too short. */
    private List<Point> settle(List<double[]> line) {
        List<Point> out = new ArrayList<>();
        int level = pond.getY();
        boolean joined = false;
        for (int i = 0; i < line.size() && !joined; i++) {
            double[] at = line.get(i);
            int x = (int) Math.round(at[0]), z = (int) Math.round(at[1]);
            if (i % 3 == 0 && Math.hypot(x - pond.getX(), z - pond.getZ()) > pondPad) {
                double[] a = line.get(Math.max(0, i - 2)), b = line.get(Math.min(line.size() - 1, i + 2));
                double length = Math.max(0.01, Math.hypot(b[0] - a[0], b[1] - a[1]));
                int sx = (int) Math.round(-(b[1] - a[1]) / length * 3), sz = (int) Math.round((b[0] - a[0]) / length * 3);
                int middle = height(x, z, Heightmap.Types.OCEAN_FLOOR_WG);
                int surface = height(x, z, Heightmap.Types.WORLD_SURFACE_WG);
                if (surface != middle) {
                    if (surface > level || level - surface > TALLEST_FALL) break;
                    level = surface;
                    joined = true;
                } else {
                    int left = height(x + sx, z + sz, Heightmap.Types.OCEAN_FLOOR_WG), right = height(x - sx, z - sz, Heightmap.Types.OCEAN_FLOOR_WG);
                    int low = Math.min(middle, Math.min(left, right)), high = Math.max(middle, Math.max(left, right));
                    if (middle > level + DEEPEST_CUT || high > level + DEEPEST_CUT + 2 || low < level - TALLEST_FALL) break;
                    // Never below the natural water level, or lakes and channels nearby would spill in.
                    level = Math.min(level, Math.max(low, context.chunkGenerator().getSeaLevel() - 1));
                }
            }
            int half = 11 + (int) (Canvas.unit(Canvas.mix(seed, i / 5, 0, 0, 302)) * 9);
            out.add(new Point(x, z, level, half));
        }
        if (out.isEmpty() || Math.hypot(out.getLast().x - pond.getX(), out.getLast().z - pond.getZ()) < pondPad + 11) return null;
        if (!joined) {
            // Dry end: widen into a small marshy pool.
            for (int i = Math.max(0, out.size() - 4); i < out.size(); i++) {
                Point p = out.get(i);
                out.set(i, new Point(p.x, p.z, p.level, POOL));
            }
        }
        return out;
    }

    private int height(int x, int z, Heightmap.Types type) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, type, context.heightAccessor(), context.randomState());
    }
}
