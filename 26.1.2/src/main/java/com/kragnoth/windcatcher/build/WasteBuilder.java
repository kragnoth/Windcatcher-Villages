package com.kragnoth.windcatcher.build;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Ruins of the dry lands: tall ones to steer by, each with a way up, and small wrecks to find in between. */
final class WasteBuilder {
    private final Canvas c;
    private final RandomSource random;
    private final int variant;
    /** Loose heaps stay on ground that is certain to be level. */
    private final double level;

    WasteBuilder(Canvas canvas, RandomSource random, int variant, int pad) {
        this.c = canvas;
        this.random = random;
        this.variant = variant;
        this.level = pad - 1.8;
    }

    /** A leaning round chimney. Steps wind up the outside to a ledge under the broken rim. */
    void stack() {
        int height = 44 + random.nextInt(9);
        double lean = 3 + random.nextDouble() * 3, heading = random.nextDouble() * Math.PI * 2;
        int ledge = height - 13;
        for (int y = 0; y <= height; y++) {
            int cx = shift(lean, heading, y, height, true), cz = shift(lean, heading, y, height, false);
            double r = radius(y, height);
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    double d = Math.hypot(x, z);
                    int side = (int) Math.floor((Math.atan2(z, x) + Math.PI) * 2.2);
                    if (y > height - 1 - c.chance(side, 0, 0, 11) * 9) continue;
                    if (d <= r && (d > r - 1.3 || y == 0 || y == ledge)) c.set(cx + x, y, cz + z, y == 0 ? "floor" : y == ledge ? "concrete" : "stack");
                    else if (d > r && d <= r + 1 && y % 9 == 8) c.set(cx + x, y, cz + z, "plate");
                }
            }
        }
        double start = Math.PI / 2 + 0.8;
        for (int i = 0; i < 3; i++) {
            double angle = start + 1.4 + i * 1.5;
            int top = (int) (height * (0.45 + random.nextDouble() * 0.4));
            for (int y = 1; y <= top; y++) {
                double r = radius(y, height) + 0.9;
                c.set(shift(lean, heading, y, height, true) + (int) Math.round(Math.cos(angle) * r), y,
                    shift(lean, heading, y, height, false) + (int) Math.round(Math.sin(angle) * r), "pipe");
            }
        }
        List<BlockPos> steps = climb(start, ledge, lean, heading, height);
        for (BlockPos p : steps) {
            double out = Math.atan2(p.getZ() - shift(lean, heading, p.getY(), height, false), p.getX() - shift(lean, heading, p.getY(), height, true));
            boolean wideX = Math.abs(Math.cos(out)) > Math.abs(Math.sin(out));
            BlockPos beside = p.offset(wideX ? (int) Math.signum(Math.cos(out)) : 0, 0, wideX ? 0 : (int) Math.signum(Math.sin(out)));
            // Twice as wide, except where that would hang over the heads of people a few steps down.
            if (steps.stream().noneMatch(q -> q.getX() == beside.getX() && q.getZ() == beside.getZ())) c.set(beside.getX(), p.getY(), beside.getZ(), "step");
        }
        for (BlockPos p : steps) {
            c.set(p.getX(), p.getY(), p.getZ(), "step");
            for (int up = 1; up <= 3; up++) c.air(p.getX(), p.getY() + up, p.getZ());
        }
        BlockPos last = steps.getLast();
        int cx = shift(lean, heading, ledge, height, true), cz = shift(lean, heading, ledge, height, false);
        double angle = Math.atan2(last.getZ() - cz, last.getX() - cx);
        for (double out = 0; out <= Math.hypot(last.getX() - cx, last.getZ() - cz); out += 0.4) {
            for (double w = -0.8; w <= 0.8; w += 0.4) {
                int x = cx + (int) Math.round(Math.cos(angle) * out - Math.sin(angle) * w), z = cz + (int) Math.round(Math.sin(angle) * out + Math.cos(angle) * w);
                if (out > 1) for (int up = 1; up <= 3; up++) c.air(x, ledge + up, z);
                boolean overhead = steps.stream().anyMatch(q -> q.getX() == x && q.getZ() == z && q.getY() < ledge);
                if (!overhead && !c.has(x, ledge, z)) c.set(x, ledge, z, "step");
            }
        }
        store(cx - (int) Math.round(Math.cos(angle) * 2), ledge + 1, cz - (int) Math.round(Math.sin(angle) * 2));

        for (int x = -1; x <= 1; x++) for (int z = 2; z <= 7; z++) for (int y = 1; y <= 3; y++) c.air(x, y, z);
        store(2, 1, -2);
        lampBeside(-2, 3, 0);
        double lee = -Math.PI / 2 + random.nextDouble() * 0.8 - 0.4;
        rubble(-8, 5, 3, 2);
        rubble(7, 7, 2.5, 2);
        // Far enough out that no soil ends up inside the wall.
        bank(lee, 6, 5, 4);
    }

    /** One cell per level, each beside the one before, winding round the stack and clear of its lean for a jump's height. */
    private static List<BlockPos> climb(double start, int ledge, double lean, double heading, int height) {
        List<BlockPos> path = new ArrayList<>();
        double r = radius(1, height) + 1.3;
        path.add(new BlockPos((int) Math.round(Math.cos(start) * r), 1, (int) Math.round(Math.sin(start) * r)));
        extend(path, ledge, lean, heading, height);
        return path;
    }

    private record Option(BlockPos at, double score) {}

    /** Tries the best next cell first and backs out of dead ends. */
    private static boolean extend(List<BlockPos> path, int ledge, double lean, double heading, int height) {
        if (path.size() >= ledge) return true;
        BlockPos from = path.getLast();
        int y = from.getY() + 1, cx = shift(lean, heading, y, height, true), cz = shift(lean, heading, y, height, false);
        double was = Math.atan2(from.getZ() - cz, from.getX() - cx);
        List<Option> options = new ArrayList<>();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos to = from.relative(d).above();
            // Never back over the last few steps, which need the headroom.
            boolean blocked = path.subList(Math.max(0, path.size() - 6), path.size()).stream()
                .anyMatch(q -> q.getX() == to.getX() && q.getZ() == to.getZ());
            for (int up = 0; up <= 3; up++) blocked |= wall(to.getX(), y + up, to.getZ(), lean, heading, height);
            double off = Math.abs(Math.hypot(to.getX() - cx, to.getZ() - cz) - radius(y, height) - 1);
            if (blocked || off > 2.5) continue;
            double on = Math.atan2(to.getZ() - cz, to.getX() - cx) - was;
            options.add(new Option(to, Math.atan2(Math.sin(on), Math.cos(on)) * radius(y, height) - off));
        }
        options.sort((a, b) -> Double.compare(b.score, a.score));
        for (Option o : options) {
            path.add(o.at);
            if (extend(path, ledge, lean, heading, height)) return true;
            path.removeLast();
        }
        return false;
    }

    private static int shift(double lean, double heading, int y, int height, boolean x) {
        return (int) Math.round((x ? Math.cos(heading) : Math.sin(heading)) * lean * Math.pow((double) y / height, 1.4));
    }

    private static double radius(int y, int height) {
        return 5.5 - 1.2 * y / height;
    }

    private static boolean wall(int x, int y, int z, double lean, double heading, int height) {
        return Math.hypot(x - shift(lean, heading, y, height, true), z - shift(lean, heading, y, height, false)) <= radius(y, height);
    }

    /** A block of floors with one side sheared away. Flights of steps inside, as far up as the floors last. */
    void tower() {
        int storeys = 6 + random.nextInt(3), height = storeys * 5;
        int bx = random.nextBoolean() ? 1 : -1, bz = -1;
        int lx = random.nextInt(3) - 1, lz = random.nextInt(3) - 1;
        Set<BlockPos> open = new HashSet<>();
        for (int f = 0; f <= storeys; f++) {
            int sx = lx * f * 2 / 5, sz = lz * f * 2 / 5, y0 = f * 5;
            c.origin(sx, y0, sz);
            for (int x = -6; x <= 6; x++) {
                for (int z = -5; z <= 5; z++) {
                    if (!gone(x, y0, z, bx, bz, height) && (y0 == 0 || c.chance(x >> 1, y0, z >> 1, 21) > 0.07F)) c.set(x, 0, z, y0 == 0 ? "floor" : "concrete");
                    boolean ex = Math.abs(x) == 6, ez = Math.abs(z) == 5;
                    if (f == storeys || !ex && !ez) continue;
                    boolean post = ex && Math.abs(z) % 5 == 0 || ez && x % 6 == 0;
                    for (int y = 1; y <= 4; y++) {
                        if (gone(x, y0 + y, z, bx, bz, height)) {
                            if (post && y > 1 && !gone(x, y0 + y - 1, z, bx, bz, height)) c.set(x, y, z, "rebar");
                            continue;
                        }
                        if (post) c.set(x, y, z, "column");
                        else if (y == 2 || y == 3) {
                            if ((ex ? z : x) % 3 == 0) c.set(x, y, z, "concrete");
                            else if (c.chance(x, y0 + y, z, 22) < 0.35F) c.set(x, y, z, "window");
                        } else if (c.chance(x >> 1, y0 + y, z >> 1, 23) > 0.08F) c.set(x, y, z, y == 4 && f % 3 == 1 ? "stripe" : "concrete");
                    }
                }
            }
        }
        for (int f = 0; f < storeys; f++) {
            c.origin(lx * f * 2 / 5, f * 5, lz * f * 2 / 5);
            // Flights turn back on each other, on the side away from the missing corner.
            int way = f % 2 == 0 ? 1 : -1, row = f % 2 == 0 ? 2 : 0;
            if (gone(2 * way, f * 5 + 5, row, bx, bz, height) || gone(-3 * way, f * 5, row, bx, bz, height)) break;
            for (int k = 0; k < 5; k++) {
                for (int w = row; w <= row + 1; w++) {
                    c.set((k - 3) * way, k + 1, w, "concrete");
                    if (k == 4) c.set(2 * way, 5, w, "concrete");
                    for (int up = 2; up <= 4; up++) c.air((k - 3) * way, k + up, w);
                }
            }
            if (f == 0 || f == 2 || f == 4) {
                c.under(-bx * 4, 0, 4, "concrete");
                store(-bx * 4, 1, 4);
            }
            for (int x = 2; x <= 4; x++) if (c.attach(-bx * x, 4, -2, "lamp", Direction.DOWN)) break;
        }
        c.origin(0, 0, 0);
        for (int x = 1; x <= 2; x++) for (int y = 1; y <= 3; y++) for (int z = 4; z <= 6; z++) c.air(x, y, z);
        rubble(bx * 8, bz * 6, 4, 3);
        rubble(bx * 2, bz * 9, 3, 2);
        bank(bx > 0 ? Math.PI : 0, 7, 4, 3);
    }

    /** The missing corner: nothing near the ground, more than half the plan at the top. */
    private boolean gone(int x, int y, int z, int bx, int bz, int height) {
        if (y < 7) return false;
        double corner = x * bx / 6.0 + z * bz / 5.0;
        return corner > 2.0 - 2.9 * y / height + (c.chance(x >> 1, y >> 1, z >> 1, 24) - 0.5) * 0.8;
    }

    /** A lattice mast on a stone foot, with a ladder up the core and a camp below. */
    void mast() {
        int deck = 34, top = 46 + random.nextInt(8);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double d = Math.hypot(x, z);
                if (d <= 5.3) c.set(x, 0, z, "floor");
                if (d <= 4.4) c.set(x, 1, z, "concrete");
                if (d <= 3.3) c.set(x, 2, z, "concrete");
            }
        }
        for (int y = 3; y < deck; y++) {
            int h = y <= 18 ? 2 : 1;
            for (int x = -h; x <= h; x++) {
                for (int z = -h; z <= h; z++) {
                    boolean ex = Math.abs(x) == h, ez = Math.abs(z) == h;
                    if (!ex && !ez || x == 0 && z > 0) continue;
                    if (ex && ez) c.set(x, y, z, "leg");
                    else if (y % 5 == 0 && h == 2) c.set(x, y, z, "plate");
                    else if (h == 2 && y > 5 && c.chance(x, y, z, 31) < 0.45F) c.set(x, y, z, "lattice");
                }
            }
            c.set(0, y, 0, "core");
        }
        for (int level : new int[] {18, deck}) {
            int r = level == deck ? 2 : 3;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if ((x != 0 || z != 1) && (level == deck || Math.abs(x) < r || Math.abs(z) < r)) c.set(x, level, z, "step");
            }
        }
        for (int y = deck; y < top; y++) c.set(0, y, 0, "core");
        for (int y = 3; y <= deck; y++) c.attach(0, y, 1, "ladder", Direction.SOUTH);
        store(-1, deck + 1, -1);
        c.attach(1, deck + 3, 0, "lamp", Direction.EAST);
        c.attach(0, 21, -1, "lamp", Direction.NORTH);
        c.attach(0, top, 0, "beacon", Direction.UP);
        // A dish held out on an arm.
        int out = random.nextBoolean() ? 1 : -1;
        for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) c.set(out * 3, deck + 6 + y, z, "dish");
        for (int x = 1; x <= 2; x++) c.set(out * x, deck + 6, 0, "core");

        for (int x = 5; x <= 9; x++) for (int z = 4; z <= 8; z++) c.set(x, 0, z, "floor");
        for (int x = 5; x <= 9; x += 4) for (int z = 4; z <= 8; z += 4) for (int y = 1; y <= 2; y++) c.set(x, y, z, "pole");
        for (int x = 5; x <= 9; x++) for (int z = 4; z <= 8; z++) if (z < 7 || x % 4 == 1 || c.chance(x, 3, z, 32) < 0.6F) c.set(x, 3, z, "awning");
        store(6, 1, 5);
        c.set(8, 1, 5, "crate");
        c.set(4, 0, 9, "floor");
        c.attach(4, 1, 9, "fire", Direction.UP);
        rubble(-7, 4, 2.5, 2);
        bank(-Math.PI / 2, 4.6, 4, 2);
    }

    /** One or two shipping containers, half sunk where they were dropped. */
    void containers() {
        box(variant, -1, 0, true);
        if (random.nextInt(3) > 0) box(variant + 1 + random.nextInt(2), 1, -4, false);
        rubble(5, 4, 2, 1);
        bank(Math.PI, 3.5, 4, 3);
    }

    private void box(int colour, int ox, int oz, boolean entered) {
        BlockState side = c.palette.nth("container", colour);
        for (int x = -3; x <= 3; x++) {
            int sink = entered ? (3 - x) / 4 : 0;
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y <= 3; y++) {
                    boolean shell = Math.abs(z) == 1 || y == 0 || y == 3 || x == -3 || x == 3 && !entered;
                    if (shell) c.set(ox + x, y - sink, oz + z, side);
                    else c.air(ox + x, y - sink, oz + z);
                }
            }
        }
        if (!entered) return;
        store(ox - 1, 0, oz);
        c.attach(ox + 1, 2, oz, "lamp", Direction.DOWN);
    }

    /** Bent plating, a fallen beam and a few drums. */
    void scrap() {
        for (int x = -3; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 1; y <= 3; y++) {
                    if ((Math.abs(z) == 1 || x == -3 || y == 3) && c.chance(x, y, z, 41) > 0.22F) c.set(x, y, z, "hull");
                }
            }
        }
        for (int i = 0; i <= 11; i++) c.set(-5 + i * 9 / 11, 1 + i * 7 / 11, 3 - i * 3 / 11, "core");
        store(0, 1, 0);
        rubble(0, 0, 4.5, 2);
        for (int[] at : new int[][] {{4, 3}, {5, 2}, {4, -3}}) {
            c.set(at[0], 0, at[1], "floor");
            c.set(at[0], 1, at[1], "drum");
        }
        bank(random.nextDouble() * Math.PI * 2, 4, 3, 2);
    }

    /** A filling station by a road that is no longer there. Ladders behind the workshop lead to a camp on the canopy. */
    void garage() {
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double d = Math.hypot(x - 1, z - 2) + c.chance(x >> 1, 0, z >> 1, 61) * 3;
                if (d < 11.5 && Math.hypot(x, z) <= level && c.chance(x >> 1, 1, z >> 1, 62) > 0.08F) c.set(x, 0, z, "asphalt");
            }
        }
        // Workshop, open to the front.
        for (int x = -11; x <= -4; x++) {
            for (int z = -3; z <= 4; z++) {
                boolean ex = x == -11 || x == -4, ez = z == -3 || z == 4;
                c.set(x, 0, z, "slab");
                c.set(x, 5, z, "plate");
                for (int y = 1; y <= 4; y++) {
                    if (!ex && !ez) c.air(x, y, z);
                    else if (ex && ez) c.set(x, y, z, "column");
                    else if (z == 4 && x >= -9 && x <= -6 && y < 4) c.air(x, y, z);
                    else if (ex && y == 3 && Math.abs(z) < 2) c.set(x, y, z, "window");
                    else c.set(x, y, z, y == 4 ? "stripe" : "siding");
                }
            }
        }
        store(-10, 1, -2);
        c.set(-9, 1, -2, Blocks.CRAFTING_TABLE.defaultBlockState());
        c.set(-8, 1, -2, Blocks.SMITHING_TABLE.defaultBlockState());
        c.set(-5, 1, -2, "drum");
        c.set(-5, 1, -1, "drum");
        c.set(-10, 1, 2, "crate");
        c.set(-10, 2, 2, "crate");
        c.set(-10, 1, 1, "crate");
        c.attach(-7, 4, 1, "lamp", Direction.DOWN);

        // Canopy on four thick posts.
        for (int px : new int[] {-1, 8}) for (int pz : new int[] {-1, 6}) {
            for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) for (int y = 0; y <= 7; y++) c.set(px + x, y, pz + z, "concrete");
        }
        for (int x = -3; x <= 11; x++) {
            for (int z = -3; z <= 9; z++) {
                boolean rim = x == -3 || x == 11 || z == -3 || z == 9;
                c.set(x, 8, z, rim ? "trim" : "slab");
                if (!rim) continue;
                c.set(x, 7, z, "trim");
                if (x == -3 && z == 0) continue;
                c.set(x, 9, z, "trim");
                c.set(x, 10, z, "fence");
            }
        }
        c.set(-3, 6, 0, "concrete");
        for (int y = 1; y <= 5; y++) c.attach(-8, y, -4, "ladder", Direction.NORTH);
        for (int y = 6; y <= 8; y++) c.attach(-4, y, 0, "ladder", Direction.WEST);
        c.attach(4, 7, 3, "lamp", Direction.DOWN);
        for (int[] at : new int[][] {{0, 5, 1}, {9, 5, 1}}) c.attach(at[0], at[1], at[2], "lamp", Direction.SOUTH);
        camp(1, 9, -1);

        // Pumps on their island.
        for (int x = 2; x <= 6; x++) for (int z = 2; z <= 3; z++) c.set(x, 0, z, "slab");
        for (int x : new int[] {3, 5}) {
            c.set(x, 1, 2, "trim");
            c.set(x, 2, 2, "pump");
        }
        car(6, 11, random.nextInt(3));
        // The sign: an arrow pointing down at the place.
        String[] arrow = {".......", "...#...", ".#####.", "..###..", "...#..."};
        for (int x = -9; x <= -8; x++) for (int y = 0; y <= 9; y++) c.set(x, y, 9, "column");
        for (int row = 0; row < arrow.length; row++) {
            for (int i = 0; i < 7; i++) {
                if (c.chance(i, row, 0, 63) < 0.06F) continue;
                c.set(-12 + i, 14 - row, 9, arrow[row].charAt(i) == '#' ? "sign_mark" : "sign_board");
            }
        }
        rubble(10, -7, 2.5, 2);
        bank(-Math.PI / 2, 6, 5, 2);
    }

    /** Nose along x, five long and three wide. One wheel is always gone. */
    private void car(int cx, int cz, int colour) {
        BlockState paint = c.palette.nth("car", colour);
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean wheel = Math.abs(x) == 2 && z != 0;
                if (wheel) c.set(cx + x, 1, cz + z, x == 2 && z == 1 ? "rubble" : "tyre");
                else c.set(cx + x, 1, cz + z, paint);
                if (Math.abs(x) <= 1) c.set(cx + x, 2, cz + z, z == 0 && x == 0 ? "core" : "window");
                else if (z == 0 || c.chance(cx + x, 2, cz + z, 64) > 0.3F) c.set(cx + x, 2, cz + z, paint);
            }
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (c.chance(x, 3, z, 65) > 0.2F) c.set(cx + x, 3, cz + z, paint);
    }

    /** Awning, fire, seats and a trader, on any floor at {@code y - 1}. Takes 8 by 5 blocks from the given corner. */
    private void camp(int x0, int y, int z0) {
        for (int x = 0; x <= 3; x += 3) for (int z = 0; z <= 3; z += 3) for (int up = 0; up <= 1; up++) c.set(x0 + x, y + up, z0 + z, "pole");
        for (int x = 0; x <= 3; x++) for (int z = 0; z <= 3; z++) c.set(x0 + x, y + 2, z0 + z, "awning");
        store(x0 + 1, y, z0);
        c.set(x0 + 2, y, z0, "crate");
        c.attach(x0 + 6, y, z0 + 2, "fire", Direction.UP);
        c.set(x0 + 6, y, z0 + 4, seat(Direction.SOUTH));
        c.set(x0 + 6, y, z0, seat(Direction.NORTH));
        c.trader(x0 + 2, y, z0 + 2);
    }

    /** {@code back} is the side the backrest is on. */
    private static BlockState seat(Direction back) {
        return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, back);
    }

    /** A ring of whatever could be dragged here, with one way in. */
    void traderCamp() {
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double d = Math.hypot(x, z);
                if (d + c.chance(x >> 1, 0, z >> 1, 71) * 2 < 9) c.set(x, 0, z, "yard");
                if (d <= 7.9 || d > 8.9 || Math.abs(x) <= 1 && z > 0) continue;
                c.set(x, 0, z, "slab");
                float part = c.chance((int) Math.floor((Math.atan2(z, x) + Math.PI) * 2.6), 0, 0, 72);
                String made = part < 0.4F ? "fence" : part < 0.75F ? "hull" : "crate";
                c.set(x, 1, z, made);
                if (part < 0.4F || c.chance(x, 2, z, 73) < 0.6F) c.set(x, 2, z, made);
            }
        }
        for (int x = -2; x <= 2; x += 4) {
            for (int y = 0; y <= 4; y++) c.set(x, y, 8, "column");
            c.attach(x, 5, 8, "lamp", Direction.UP);
        }
        for (int x = -6; x <= 6; x++) for (int z = -1; z <= 4; z++) if (Math.hypot(x, z) < 7.5) c.set(x, 0, z, "slab");
        box(variant, 0, -4, true);
        camp(-5, 1, 0);
        for (int y = 0; y <= 9; y++) c.set(5, y, -1, "column");
        c.set(5, 10, -1, "core");
        c.attach(5, 11, -1, "beacon", Direction.UP);
        for (int x = 3; x <= 4; x++) for (int y = 8; y <= 9; y++) c.set(x, y, -1, "awning");
        bank(Math.PI, 9.5, 3, 2);
    }

    private void store(int x, int y, int z) {
        c.loot(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        c.air(x, y + 1, z);
    }

    /** Hangs a lamp on whichever wall is found first going sideways from here. */
    private void lampBeside(int x, int y, int z) {
        for (int step = 0; step < 6; step++) if (c.attach(x - step, y, z, "lamp", Direction.EAST)) return;
    }

    private void rubble(int cx, int cz, double r, int height) {
        int reach = (int) Math.ceil(r);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double d = Math.hypot(x, z) / r;
                int top = (int) Math.round((1 - d) * height + c.chance(cx + x, 0, cz + z, 51) * 1.2 - 0.3);
                if (d <= 1 && Math.hypot(cx + x, cz + z) <= level) for (int y = 1; y <= top && !c.has(cx + x, y, cz + z); y++) c.set(cx + x, y, cz + z, "rubble");
            }
        }
    }

    /** Ground blown up against one side, starting {@code from} blocks out. */
    private void bank(double towards, double from, int width, int height) {
        int reach = (int) Math.ceil(from + width);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double d = Math.hypot(x, z), facing = Math.cos(Math.atan2(z, x) - towards);
                if (facing < 0.35 || d < from - 1.5 || d > level) continue;
                double slope = Math.min(1, 1 - (d - from) / width) * Math.min(1, (facing - 0.35) * 2.2);
                c.drift(x, z, (int) Math.round(slope * height + c.chance(x >> 1, 0, z >> 1, 52) * 0.6 - 0.3));
            }
        }
    }
}
