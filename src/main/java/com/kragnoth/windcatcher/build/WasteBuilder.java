package com.kragnoth.windcatcher.build;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Ruins of the dry lands: tall ones to steer by, each with a way up, and small wrecks to find in between. */
final class WasteBuilder {
    private final Canvas c;
    private final Dressing dress;
    private final RandomSource random;
    private final int variant;
    /** Loose heaps stay on ground that is certain to be level. */
    private final double level;

    WasteBuilder(Canvas canvas, RandomSource random, int variant, int pad) {
        this.c = canvas;
        this.dress = new Dressing(canvas);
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
                    if (d <= r && (d > r - 1.3 || y == 0 || y == ledge)) c.set(cx + x, y, cz + z, y == 0 ? c.palette.nth("rig_concrete", 0) : y == ledge ? c.palette.nth("rig_deck", 0) : soot(x, y, z, height));
                    else if (d > r && d <= r + 1 && y % 9 == 8) c.set(cx + x, y, cz + z, c.palette.nth("rig_hull", 2));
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
                    shift(lean, heading, y, height, false) + (int) Math.round(Math.sin(angle) * r), "rig_pipe_y");
            }
        }
        List<BlockPos> steps = climb(start, ledge, lean, heading, height);
        for (BlockPos p : steps) {
            double out = Math.atan2(p.getZ() - shift(lean, heading, p.getY(), height, false), p.getX() - shift(lean, heading, p.getY(), height, true));
            boolean wideX = Math.abs(Math.cos(out)) > Math.abs(Math.sin(out));
            BlockPos beside = p.offset(wideX ? (int) Math.signum(Math.cos(out)) : 0, 0, wideX ? 0 : (int) Math.signum(Math.sin(out)));
            // Twice as wide, except where that would hang over the heads of people a few steps down.
            if (steps.stream().noneMatch(q -> q.getX() == beside.getX() && q.getZ() == beside.getZ())) c.set(beside.getX(), p.getY(), beside.getZ(), "rig_deck");
        }
        for (BlockPos p : steps) {
            c.set(p.getX(), p.getY(), p.getZ(), "rig_deck");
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
                if (!overhead && !c.has(x, ledge, z)) c.set(x, ledge, z, "rig_deck");
            }
        }
        store(cx - (int) Math.round(Math.cos(angle) * 2), ledge + 1, cz - (int) Math.round(Math.sin(angle) * 2));

        for (int x = -1; x <= 1; x++) for (int z = 2; z <= 7; z++) for (int y = 1; y <= 3; y++) c.air(x, y, z);
        store(2, 1, -2);
        lampBeside(-2, 3, 0);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int up = 1; up <= 4; up++) {
            if (!c.has(x, up, z) && Math.hypot(x, z) < radius(up, height) - 0.6) c.air(x, up, z);
            if (!c.has(cx + x, ledge + up, cz + z) && Math.hypot(x, z) < radius(ledge + up, height) - 0.6) c.air(cx + x, ledge + up, cz + z);
        }
        c.attach(0, 1, 0, "fire", Direction.UP);
        // Bracket rings, a sign at eye height, and whoever slept in the bottom of it.
        dress.room(-5, 1, -5, 5, 4, 5, "waste", 0.6F, (x, y, z) -> Math.abs(x) <= 1 && z >= 0 || Math.hypot(x, z) > radius(y, height) - 0.6);
        dress.room(cx - 4, ledge + 1, cz - 4, cx + 4, ledge + 3, cz + 4, "waste", 0.35F, (x, y, z) -> Math.hypot(x - cx, z - cz) > radius(y, height) - 0.6 || y == ledge + 1 && steps.stream().anyMatch(q -> Math.abs(q.getX() - x) <= 2 && Math.abs(q.getZ() - z) <= 2));
        for (int x = -4; x <= 4; x += 8) for (int z = 8; z >= 3; z--) if (c.attach(x / 2, 3, z, "sign", Direction.SOUTH)) break;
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

    /** Fired brick, black with soot towards the top; the two run into each other in tongues. */
    private BlockState soot(int x, int y, int z, int height) {
        double at = (double) y / height + Math.sin(Math.atan2(z, x) * 3 + variant) * 0.12 + c.chance(x >> 1, y >> 2, z >> 1, 12) * 0.04;
        return c.palette.nth("old_brick", at > 0.95 ? 2 : at > 0.55 ? 1 : 0);
    }

    /** Broad blots, for the ground and for wear: above zero on about two fifths of any surface. */
    private double blot(int x, int z) {
        return Math.sin(x * 0.41 + variant) + Math.sin(z * 0.47 - variant) + Math.sin((x - z) * 0.23 + 1) + c.chance(x, 0, z, 13) * 0.3 - 0.5;
    }

    /** Weathered concrete, showing its iron in broad patches. Infill walls are block-work. */
    private BlockState old(int x, int y, int z, boolean infill) {
        double wear = Math.sin(x * 0.6 + variant) + Math.sin(y * 0.37 + z * 0.3) + Math.sin((x + z) * 0.4 - y * 0.23);
        return c.palette.nth("old_concrete", wear > 1.5 ? 1 : infill ? 2 : 0);
    }

    /** Copper gone green from the top down. */
    private BlockState copper(int x, int y, int z) {
        double at = Math.sin(Math.atan2(z, x) * 2 + variant) + Math.sin(y * 0.8 + x * 0.5);
        return c.palette.nth("copper", at > 1 ? 2 : at > -0.4 ? 0 : 1);
    }

    /** Half the length and depth of the old hotel, storeys, and the height of its roof. */
    private static final int TX = 10, TZ = 7, STOREYS = 6, ROOF = STOREYS * 5;

    /**
     * A grand hotel from better days. It is drawn whole first, as it was built, and then goes through what a desert does to a
     * building in a hundred years: the back falls in, plaster comes off, the pieces lie where they fell, and sand moves in.
     */
    void tower() {
        // The back corner that gave way, and the stairs well away from it.
        int bx = random.nextBoolean() ? 1 : -1;
        Map<BlockPos, Character> part = new HashMap<>();
        hotel(part, -bx);
        if (Boolean.getBoolean("windcatcher.intact")) return;
        collapse(part, bx);
        weather(part, bx);
        debris(bx);
        sandUp(bx);
        c.settle();
        dust(bx);
        furnish(-bx);
    }

    private void part(Map<BlockPos, Character> part, int x, int y, int z, char kind, String role) {
        c.set(x, y, z, role);
        part.put(new BlockPos(x, y, z), kind);
    }

    /** The hotel on its opening day. Kinds of part: w wall, p pier, f floor, i inner wall, g glass, t trim, r roof things. */
    private void hotel(Map<BlockPos, Character> part, int stairs) {
        for (int f = 0; f <= STOREYS; f++) for (int x = -TX; x <= TX; x++) for (int z = -TZ; z <= TZ; z++) part(part, x, f * 5, z, 'f', "hotel_concrete");
        for (int f = 0; f < STOREYS; f++) {
            int y0 = f * 5;
            for (int x = -TX; x <= TX; x++) for (int z = -TZ; z <= TZ; z++) {
                boolean ex = Math.abs(x) == TX, ez = Math.abs(z) == TZ;
                if (!ex && !ez) continue;
                // Bays of four between piers: wall, window, window, wall. On the ground floor the openings are shop windows.
                int u = ex ? bay(z, TZ) : bay(x, TX);
                boolean pier = ex && ez || u == 0;
                for (int y = 1; y <= 4; y++) {
                    boolean opening = !pier && (f == 0 ? y > 1 && y < 5 : u != 1 && u != 4 && y > 1);
                    if (opening) part(part, x, y0 + y, z, 'g', "hotel_glass");
                    else part(part, x, y0 + y, z, pier ? 'p' : 'w', f == 0 || pier ? "hotel_concrete" : "hotel_plaster");
                }
                // The slab edge is plastered over, except where a course runs round the house.
                if (f > 0) part(part, x, y0, z, 'w', pier ? "hotel_concrete" : "hotel_plaster");
                for (Direction out : Direction.Plane.HORIZONTAL) {
                    int ox = x + out.getStepX(), oz = z + out.getStepZ();
                    if (Math.abs(ox) <= TX && Math.abs(oz) <= TZ) continue;
                    // Piers stand proud of the wall; sills under every window.
                    if (pier) for (int y = f == 0 ? 0 : 1; y <= 5; y++) part(part, ox, y0 + y, oz, 'p', "hotel_concrete");
                    else if (f > 0 && u != 1 && u != 4) part(part, ox, y0 + 1, oz, 't', "hotel_sill");
                }
            }
        }
        // A course over the shops, and a heavy cornice on brackets under the parapet.
        for (int x = -TX - 2; x <= TX + 2; x++) for (int z = -TZ - 2; z <= TZ + 2; z++) {
            int over = Math.max(Math.abs(x) - TX, Math.abs(z) - TZ);
            if (over == 1) {
                part(part, x, 5, z, 't', "hotel_concrete");
                part(part, x, ROOF, z, 't', "hotel_concrete");
            }
            if (over == 2) {
                Direction in = Math.abs(x) - TX == 2 ? (x > 0 ? Direction.WEST : Direction.EAST) : z > 0 ? Direction.NORTH : Direction.SOUTH;
                part(part, x, ROOF, z, 't', "hotel_bracket");
                c.facing(x, ROOF, z, c.palette.nth("hotel_bracket", 0), in);
            }
            if (over == 0) {
                part(part, x, ROOF + 1, z, 'w', "hotel_plaster");
                part(part, x, ROOF + 2, z, 't', "hotel_cap");
            }
        }
        // The front has its name over the parapet.
        for (int x = -4; x <= 4; x++) for (int y = ROOF + 2; y <= ROOF + (Math.abs(x) < 3 ? 4 : 3); y++) part(part, x, y, TZ, 'w', Math.abs(x) < 3 && y == ROOF + 3 ? "hotel_name" : "hotel_plaster");

        // Rooms on both sides of a passage, each floor painted in its own colour.
        for (int f = 0; f < STOREYS; f++) for (int y = 1; y <= 4; y++) {
            for (int x = 1 - TX; x < TX; x++) if (!(y < 3 && (x == -5 || x == 5))) inner(part, x, f * 5 + y, -2, f);
            for (int z = 1 - TZ; z < -2; z++) inner(part, f % 2 == 0 ? 0 : 3 * stairs, f * 5 + y, z, f);
            if (f > 0) for (int z = 5; z < TZ; z++) inner(part, -4 * stairs, f * 5 + y, z, f);
        }
        // Stairs, turning back on each other.
        for (int f = 0; f < STOREYS; f++) {
            int way = f % 2 == 0 ? 1 : -1, row = f % 2 == 0 ? 2 : 0;
            for (int k = 0; k < 5; k++) for (int w = row; w <= row + 1; w++) {
                int x = 5 * stairs + (k - 2) * way;
                part(part, x, f * 5 + k + 1, w, 's', "hotel_concrete");
                for (int up = 2; up <= 4; up++) if (f * 5 + k + up <= ROOF) { c.air(x, f * 5 + k + up, w); part.remove(new BlockPos(x, f * 5 + k + up, w)); }
            }
        }
        // Front door, two steps and an iron canopy on chains.
        for (int x = 2; x <= 3; x++) for (int y = 1; y <= 3; y++) { c.air(x, y, TZ); part.remove(new BlockPos(x, y, TZ)); }
        for (int x = -1; x <= 6; x++) for (int z = TZ + 2; z <= TZ + 4; z++) part(part, x, 5, z, 'r', z == TZ + 4 || x == -1 || x == 6 ? "rig_trim" : "rig_deck");
        for (int x = -1; x <= 6; x += 7) for (int y = 6; y <= 7; y++) part(part, x, y, TZ + 2, 'r', "rig_chain");
        // Water tank on the roof, and the sign down the corner that everyone steered by.
        int cx = 5 * stairs, cz = 2;
        for (int y = 1; y <= 3; y++) for (int x = -2; x <= 2; x += 4) for (int z = -2; z <= 2; z += 4) part(part, cx + x, ROOF + y, cz + z, 'r', "rig_girder_y");
        for (int y = 4; y <= 9; y++) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            double r = Math.hypot(x, z), top = y == 9 ? 1.6 : y == 8 ? 2.4 : 3.2;
            if (r <= top) part(part, cx + x, ROOF + y, cz + z, 'r', y == 4 || y > 7 ? "hotel_tank_iron" : y == 6 ? "rig_trim" : "hotel_tank");
        }
        for (int y = 9; y <= 25; y++) for (int z = TZ + 2; z <= TZ + 3; z++) part(part, 10 * stairs, y, z, 'r', y == 9 || y == 25 ? "rig_girder_z" : z == TZ + 2 ? "rig_lattice" : "rig_trim");
    }

    /** Place in the bay, 0 for a pier. The long side has four bays of four, the short one three. */
    private static int bay(int u, int half) {
        return half == TX ? Math.floorMod(u + half, 5) : Math.abs(u) == TZ ? 0 : Math.floorMod(Math.abs(u) == 7 ? 0 : u + 7, 5) == 0 ? 0 : Math.floorMod(u + 7, 5);
    }

    private void inner(Map<BlockPos, Character> part, int x, int y, int z, int f) {
        c.set(x, y, z, c.palette.nth("hotel_room", f + variant));
        part.put(new BlockPos(x, y, z), 'i');
    }

    /** How high the walls still stand. The front is whole; both sides step down to the back, one of them nearly to the ground. */
    private double standing(int x, int z, int bx) {
        double p = (x * bx + TX) / (2.0 * TX), q = (TZ - z) / (2.0 * TZ);
        double lost = q * (0.5 + 0.55 * p) + p * p * 0.13;
        return Math.max(4, (ROOF + 5) * Math.min(1.1, 1.13 - lost * 1.05));
    }

    private void collapse(Map<BlockPos, Character> part, int bx) {
        for (Map.Entry<BlockPos, Character> e : part.entrySet()) {
            BlockPos p = e.getKey();
            int x = Math.max(-TX, Math.min(TX, p.getX())), z = Math.max(-TZ, Math.min(TZ, p.getZ())), y = p.getY();
            boolean side = Math.abs(x) == TX;
            // Masonry breaks from opening to opening, so whole bays go at once and piers outlast them.
            int bay = Math.floorDiv(side ? z + 7 : x + 10, 5), in = side ? bay(z, TZ) : bay(x, TX);
            double step = (c.chance(side ? 1 : 2, bay, in / 2, 500) - 0.5) * 4 + (in == 0 ? 2.5 : 0);
            double top = standing(x, z, bx) + step;
            char kind = e.getValue();
            boolean gone = switch (kind) {
                case 'f' -> y > 0 && y > standing(p.getX(), p.getZ(), bx) - 4 + (c.chance(p.getX() >> 1, y, p.getZ() >> 1, 501) - 0.5) * 4;
                case 'i' -> y > standing(p.getX(), p.getZ(), bx) - 6 + (c.chance(p.getX() >> 1, y >> 1, p.getZ() >> 1, 502) - 0.5) * 4;
                case 's' -> y > standing(p.getX(), p.getZ(), bx) - 4;
                case 'r' -> y > ROOF && standing(p.getX(), p.getZ(), bx) < ROOF + 1;
                case 't' -> y > top - 1 || c.chance(side ? 3 : 4, Math.floorDiv(side ? z : x, 3), y, 503) < 0.22F;
                default -> y > top;
            };
            if (kind == 'r' && y > ROOF) gone = false;
            if (gone) c.blocks.remove(p);
        }
        // Reinforcement left standing out of broken piers, and hanging from the edges of floors.
        for (Map.Entry<BlockPos, Character> e : part.entrySet()) {
            BlockPos p = e.getKey();
            if (c.blocks.containsKey(p) || p.getY() == 0) continue;
            boolean under = c.has(p.getX(), p.getY() - 1, p.getZ()) && e.getValue() == 'p' && part.getOrDefault(p.below(), ' ') == 'p' && Math.abs(p.getX()) <= TX && Math.abs(p.getZ()) <= TZ;
            if (under && c.chance(p.getX(), p.getY(), p.getZ(), 504) < 0.7F) c.set(p.getX(), p.getY(), p.getZ(), "rebar");
        }
    }

    /** Plaster comes off in sheets: first along broken edges, under sills, and low down where sand scours it. */
    private void weather(Map<BlockPos, Character> part, int bx) {
        for (Map.Entry<BlockPos, Character> e : part.entrySet()) {
            BlockPos p = e.getKey();
            BlockState now = c.blocks.get(p);
            if (now == null || now.isAir()) continue;
            int x = p.getX(), y = p.getY(), z = p.getZ(), u = Math.abs(x) >= TX ? z : x, face = Math.abs(x) >= TX ? 5 : 9;
            double patch = Math.sin(u * 0.52 + face + variant) + Math.sin(y * 0.38 + u * 0.23 + variant * 2) + (c.chance(x, y, z, 505) - 0.5) * 0.2;
            char kind = e.getValue();
            if (kind == 'g') {
                // Hardly a pane has survived, and those that did are high up.
                if (c.chance(x, y, z, 506) < (y < 10 ? 0.97F : 0.86F)) c.blocks.remove(p);
            } else if (kind == 'w' && y <= ROOF + 1) {
                double edge = Math.max(0, 5 - (standing(Math.max(-TX, Math.min(TX, x)), Math.max(-TZ, Math.min(TZ, z)), bx) - y)) * 0.32;
                double bare = patch + edge + (y < 9 ? (9 - y) * 0.16 : 0);
                if (bare > 1.75) c.set(x, y, z, "hotel_brick");
                else if (bare > 1.25) c.set(x, y, z, "hotel_plaster_worn");
            }
        }
    }

    /** What fell, where it fell: a heap of floors and walls in the open corner, running out over the ground, and a skirt of it along the low side. */
    private void debris(int bx) {
        for (int x = -17; x <= 17; x++) for (int z = -17; z <= 17; z++) {
            if (Math.hypot(x, z) > level) continue;
            double heap = 7.5 * Math.exp(-(Math.pow((x - bx * 6) / 6.5, 2) + Math.pow((z + 5) / 5.0, 2)));
            // Foot of the broken side wall, and of the back.
            double out = x * bx - TX, back = -TZ - z;
            if (out > 1 && out < 5 && z < 4) heap = Math.max(heap, 2.8 - out * 0.6 - Math.max(0, z) * 0.4);
            if (back > 1 && back < 5 && x * bx > -8) heap = Math.max(heap, 2.6 - back * 0.6);
            int top = (int) Math.round(heap + (c.chance(x >> 1, 0, z >> 1, 508) - 0.5) * 1.8 - 0.4);
            for (int y = 1; y <= top && !c.has(x, y, z); y++) {
                // Pieces two and three blocks across, not single stones.
                float piece = c.chance(Math.floorDiv(x + y, 4), y >> 1, Math.floorDiv(z + y, 3), 509);
                c.set(x, y, z, piece < 0.5F ? "hotel_concrete" : piece < 0.6F ? "hotel_brick" : piece < 0.88F ? "hotel_plaster" : "hotel_rubble");
            }
            if (top > 2 && c.chance(x, 1, z, 510) < 0.06F && c.has(x, top, z)) c.under(x, top + 1, z, "rebar");
        }
        // One floor came down in one piece and leans on the heap.
        for (int k = 0; k <= 6; k++) for (int w = -2; w <= 2; w++) {
            int x = bx * (1 + k), z = -4 + (w > 1 ? 1 : w), y = 8 - k * 2 / 3;
            if (c.chance(k, 0, w, 511) > 0.12F) c.under(x, y - 2, z, "hotel_concrete");
        }
    }

    /** Wind from the whole side. It scours a hollow along the wall, piles the sand up behind that, and carries the rest in through the openings. */
    private void sandUp(int bx) {
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            double rim = level - Math.hypot(x, z);
            if (rim < 0) continue;
            double wave = Math.sin(z * 0.45 + x * 0.2 + variant) * 0.35, high;
            boolean inside = Math.abs(x) < TX && Math.abs(z) < TZ;
            if (inside) {
                double from = x * bx + TX;
                high = 4.4 - from * 0.42 + Math.sin(z * 0.6 + variant) * 0.8;
                // And through the front door, in a tongue.
                high = Math.max(high, 2.6 - (TZ - z) * 0.45 - Math.abs(x - 2.5) * 0.55);
            } else {
                double off = -x * bx - TX, along = Math.max(0, Math.abs(z + 1) - 5) / 6.0;
                high = off > 1 ? (off < 2.5 ? 3.6 : 5.6 - Math.abs(off - 3.5) * 0.85) * Math.exp(-along * along) : 0;
                // The tail behind the corners, and a low bank across the front.
                double front = z - TZ;
                if (front > 1) high = Math.max(high, (front < 2.5 ? 0.6 : 2.3 - Math.abs(front - 4) * 0.4) * Math.exp(-Math.pow((x * bx + 7) / 6.0, 2)));
            }
            // Behind the ruin the wind drops what it carries, and the sand lies over the foot of the heap.
            double lee = Math.hypot((x - bx * 12) / 5.0, (z + 8) / 6.0);
            if (!inside) high = Math.max(high, 3.4 * Math.exp(-lee * lee));
            int top = (int) Math.round(Math.min(high + wave, rim * 0.8));
            c.drift(x, z, top);
            if (!inside && top > 0 && !c.has(x, top + 1, z) && c.drift.contains(new BlockPos(x, top, z)) && c.chance(x, 0, z, 512) < 0.07F) c.set(x, top + 1, z, "hotel_bush");
        }
    }

    /** Sand on the upper floors. Only once everything loose has come down, so that it never lies on a floor that is gone. */
    private void dust(int bx) {
        // A little has blown in on every floor, under the windows on that side.
        for (int f = 1; f < STOREYS; f++) for (int z = 1 - TZ; z < TZ; z++) for (int in = 1; in <= 3; in++) {
            int x = -bx * (TX - in);
            if (c.has(x, f * 5, z) && !c.has(x, f * 5 + 1, z) && !c.open(x, f * 5 + 1, z) && c.chance(0, f, z >> 1, 513) < 0.75 - in * 0.22) c.drift.add(new BlockPos(x, f * 5 + 1, z));
        }
    }

    /** What the guests left, as far up as the stairs go. */
    private void furnish(int stairs) {
        for (int f = 0; f < STOREYS; f++) {
            int y = f * 5;
            if (!c.has(8 * stairs, y, 5)) break;
            if (f % 2 == 0) {
                // The sand has left a hollow around it.
                c.drift.removeIf(p -> p.getY() > y && p.getY() < y + 5 && Math.abs(p.getX() - 8 * stairs) < 2 && Math.abs(p.getZ() - 5) < 2);
                store(8 * stairs, y + 1, 5);
            }
            for (int x = 1 - TX; x < TX; x++) for (int z = 1 - TZ; z < TZ; z++) {
                boolean way = x * stairs > 1 && z >= -1 && z <= 4;
                if (way || !c.has(x, y, z) || c.has(x, y + 1, z) || c.drift.contains(new BlockPos(x, y + 1, z))) continue;
                if (c.chance(x, y, z, 514) < 0.12F) c.attach(x, y + 1, z, f == 0 ? "waste" : "office", Direction.UP, Direction.from2DDataValue((int) (c.hash(x, y, z, 515) & 3)));
            }
        }
    }

    /** A lattice mast on a stone foot, with a ladder up the core and a camp below. */
    void mast() {
        int deck = 34, top = 46 + random.nextInt(8);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            double d = Math.hypot(x, z);
            for (int y = 0; y <= 2; y++) if (d <= (y == 0 ? 5.3 : y == 1 ? 4.4 : 3.3)) c.set(x, y, z, old(x, y, z, false));
        }
        // Girders at the corners, a ring every fourth block and crossed braces between; the ladder side stays open further up.
        for (int y = 3; y < deck; y++) {
            int h = y <= 18 ? 2 : 1, k = (y - 3) % 4;
            for (int x = -h; x <= h; x += 2 * h) for (int z = -h; z <= h; z += 2 * h) c.set(x, y, z, y < 11 ? "rig_girder_y" : "rig_steel_y");
            for (int side = -h; side <= h; side += 2 * h) {
                boolean way = side > 0 && (h == 1 || y < 6);
                if (k == 3) for (int i = 1 - h; i < h; i++) {
                    if (!way) c.set(i, y, side, "rig_steel_x");
                    c.set(side, y, i, "rig_steel_z");
                } else if (h == 1 || k == 1) {
                    if (!way) c.facing(0, y, side, c.palette.nth("rig_cross", 0), Direction.EAST);
                    c.facing(side, y, 0, c.palette.nth("rig_cross", 0), Direction.NORTH);
                } else {
                    int a = k - 1;
                    if (!way) { strut(a, y, side, Direction.EAST, "rig_brace"); strut(-a, y, side, Direction.WEST, "rig_brace"); }
                    strut(side, y, a, Direction.SOUTH, "rig_brace");
                    strut(side, y, -a, Direction.NORTH, "rig_brace");
                }
            }
            c.set(0, y, 0, "rig_steel_y");
        }
        for (int level : new int[] {18, deck}) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            if (x == 0 && (z == 1 || z == 0)) continue;
            c.set(x, level, z, "rig_deck");
            rail(x, level + 1, z, 3, 3);
        }
        for (int side = -1; side <= 1; side += 2) for (int z = -1; z <= 1; z += 2) strut(side * 2, deck - 1, z, side > 0 ? Direction.EAST : Direction.WEST, "rig_strut");
        // Painted like any tall mast, so that nobody flies into it.
        for (int y = deck; y < top; y++) c.set(0, y, 0, (y - deck) / 3 % 2 == 0 ? "rig_trim" : "rig_white");
        for (int y = 3; y <= deck; y++) c.attach(0, y, 1, "rig_rungs", Direction.SOUTH);
        store(-1, deck + 1, -1);
        c.attach(1, deck + 3, 0, "lamp", Direction.EAST);
        c.attach(0, top, 0, "rig_lamp", Direction.UP);
        // Dish on an arm, and a rack of aerials on the other side.
        int out = random.nextBoolean() ? 1 : -1;
        for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            double d = Math.hypot(y, z);
            if (d > 2.3) continue;
            c.set(out * (d > 1.5 ? 4 : 3), deck + 7 + y, z, "rig_white");
        }
        for (int x = 1; x <= 2; x++) c.set(out * x, deck + 7, 0, "rig_steel_x");
        c.set(out * 4, deck + 7, 0, "rig_pipe_x");
        for (int x = 1; x <= 3; x++) c.set(-out * x, deck + 9, 0, "rig_steel_x");
        for (int y = 8; y <= 11; y++) if (y != 9) c.set(-out * 3, deck + y, 0, "insulator_y");

        for (int x = 5; x <= 9; x++) for (int z = 4; z <= 8; z++) c.under(x, 0, z, "rig_ground_edge");
        for (int x = 5; x <= 9; x += 4) for (int z = 4; z <= 8; z += 4) for (int y = 1; y <= 2; y++) c.set(x, y, z, "pole");
        for (int x = 5; x <= 9; x++) for (int z = 4; z <= 8; z++) if (z < 7 || x % 4 == 1 || c.chance(x, 3, z, 32) < 0.6F) c.set(x, 3, z, c.palette.nth("awning", x % 2 == 0 ? 2 : 1));
        store(6, 1, 5);
        c.set(8, 1, 5, "crate");
        for (int x = 5; x <= 9; x++) dress.awning(x, x, 3, 9, "burlap_awning", 0, Direction.SOUTH);
        for (int[] at : new int[][] {{7, 5}, {9, 6}, {5, 6}, {8, 7}}) c.attach(at[0], 1, at[1], "waste", Direction.UP, Direction.SOUTH);
        c.attach(8, 2, 5, "waste", Direction.UP);
        c.attach(-2, 6, 3, "sign", Direction.SOUTH);
        for (int x = -4; x <= 4; x += 2) if (x != 0) c.attach(x, 1, -4, "hazard", Direction.UP);
        c.set(4, 0, 9, "rig_concrete");
        c.attach(4, 1, 9, "fire", Direction.UP);
        rubble(-7, 4, 2.5, 2);
        bank(-Math.PI / 2, 4.6, 4, 2);
    }

    private void box(int colour, int ox, int oz, boolean entered) {
        BlockState side = c.palette.nth("container", colour);
        for (int x = -3; x <= 3; x++) {
            int sink = entered ? (3 - x) / 4 : 0;
            BlockState end = c.palette.nth("container_door", colour);
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y <= 3; y++) {
                    boolean shell = Math.abs(z) == 1 || y == 0 || y == 3 || x == -3 || x == 3 && !entered;
                    if (shell && x == 3) c.facing(ox + x, y - sink, oz + z, end, Direction.EAST);
                    else if (shell) c.set(ox + x, y - sink, oz + z, side);
                    else c.air(ox + x, y - sink, oz + z);
                }
            }
        }
        if (!entered) return;
        store(ox - 1, 0, oz);
        c.attach(ox + 1, 2, oz, "bulb", Direction.DOWN);
        c.attach(ox - 2, 0, oz, "waste", Direction.UP, Direction.EAST);
        c.attach(ox - 2, 1, oz, "waste", Direction.EAST);
        // Things on the roof and by the door.
        for (int x = -2; x <= 2; x += 2) if (c.chance(ox + x, 4, oz, 241) < 0.5F) c.attach(ox + x, 4 - (3 - x) / 4, oz, "roof", Direction.UP, Direction.EAST);
        c.attach(ox + 4, 2, oz - 1, "sign", Direction.EAST);
        dress.awning(ox, ox + 2, 2, oz + 2, "burlap_awning", 0, Direction.SOUTH);
        for (int x = 0; x <= 2; x++) litter(ox + x, oz + 2);
    }

    /** Shipping containers the desert is swallowing. The land stays as it is, so each lies as deep and as crooked as the dune lets it. */
    void containers() {
        int scene = (int) (c.chance(0, 0, 0, 440) * 4);
        if (scene == 0) {
            // Nose up, as if it had gone down like a ship, and the roof of a second one.
            crate(-1, -3, Rotation.NONE, variant, 3, 2, true);
            crate(3, 5, Rotation.CLOCKWISE_90, variant + 1, 0, 3, false);
        } else if (scene == 1) {
            upright(-5, -2, variant + 1, 2);
            crate(3, 1, Rotation.CLOCKWISE_90, variant, 1, 1, true);
        } else if (scene == 2) {
            crate(-4, -5, Rotation.NONE, variant, 1, 1, true);
            crate(5, 0, Rotation.CLOCKWISE_90, variant + 1, 2, 2, false);
            crate(-3, 4, Rotation.CLOCKWISE_180, variant + 2, 0, 3, false);
        } else {
            // Still stacked, the top one slewed round.
            Canvas.Rest rest = rest(0, 0, 4, 3, 1);
            crate(0, -2, Rotation.NONE, variant, 0, rest, 1, true);
            crate(0, 2, Rotation.NONE, variant + 1, 0, rest, 1, false);
            crate(-1, 0, Rotation.CLOCKWISE_90, variant + 2, 0, rest, 5, false);
        }
        for (int[] at : new int[][] {{6, -5}, {-7, 1}, {1, 9}, {8, 7}, {-8, -7}}) scatter(at[0], at[1]);
    }

    private static Canvas.Rest rest(int cx, int cz, int halfX, int halfZ, int sunk) {
        return new Canvas.Rest(List.of(new BlockPos(cx, 0, cz), new BlockPos(cx - halfX, 0, cz - halfZ), new BlockPos(cx + halfX, 0, cz - halfZ),
            new BlockPos(cx - halfX, 0, cz + halfZ), new BlockPos(cx + halfX, 0, cz + halfZ)), sunk);
    }

    private void crate(int cx, int cz, Rotation turn, int colour, int tilt, int sunk, boolean open) {
        boolean across = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
        crate(cx, cz, turn, colour, tilt, rest(cx, cz, across ? 1 : 3, across ? 3 : 1, sunk), 1, open);
    }

    /** One container with its doors to the east before turning, that end {@code tilt} blocks higher. Sand fills whatever part of it is below ground. */
    private void crate(int cx, int cz, Rotation turn, int colour, int tilt, Canvas.Rest rest, int y0, boolean open) {
        c.lay(rest);
        c.origin(cx, y0, cz, turn);
        BlockState side = c.palette.nth("container", colour), end = c.palette.nth("container_door", colour);
        for (int x = -3; x <= 3; x++) {
            int up = (x + 3) * tilt / 6;
            for (int z = -1; z <= 1; z++) for (int y = 0; y <= 3; y++) {
                boolean shell = Math.abs(z) == 1 || y == 0 || y == 3 || x == -3 || x == 3 && !open;
                if (shell && x == 3) c.facing(x, y + up, z, end, Direction.EAST);
                else if (shell) c.set(x, y + up, z, side);
                else c.air(x, y + up, z);
            }
        }
        if (open) {
            int up = 4 * tilt / 6;
            store(-1, 1 + 2 * tilt / 6, 0);
            c.attach(1, 2 + up, 0, "bulb", Direction.DOWN);
            c.attach(-2, 1 + tilt / 6, 0, "waste", Direction.UP, Direction.EAST);
            c.attach(4, 2 + tilt, -1, "sign", Direction.EAST);
            if (tilt < 2) dress.awning(0, 2, 3, 2, "burlap_awning", 0, Direction.SOUTH);
        }
        for (int x = -2; x <= 2; x += 2) if (c.chance(x, y0, cz, 441) < 0.35F) c.attach(x, 4 + (x + 3) * tilt / 6, 0, "roof", Direction.UP, Direction.EAST);
        c.origin(0, 0, 0);
        c.lay(null);
    }

    /** One that came down on its end and stayed there. */
    private void upright(int cx, int cz, int colour, int sunk) {
        c.lay(rest(cx, cz, 1, 1, sunk));
        BlockState side = c.palette.nth("container", colour);
        for (int y = 1; y <= 8; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x != 0 || z != 0 || y == 1 || y == 8) c.set(cx + x, y, cz + z, side);
        }
        c.lay(null);
    }

    /** Something small on the ground wherever that is. */
    private void scatter(int x, int z) {
        c.lay(new Canvas.Rest(List.of(new BlockPos(x, 0, z)), 0));
        c.set(x, 0, z, "path");
        c.attach(x, 1, z, "waste", Direction.UP, Direction.from2DDataValue((int) (c.hash(x, 0, z, 244) & 3)));
        c.lay(null);
    }

    /** What is left of bigger things: the ribs of a hall, a burst tank, or a piece of crane. */
    void scrap() {
        int scene = (int) (c.chance(0, 0, 0, 442) * 3);
        if (scene == 0) ribs();
        else if (scene == 1) tank();
        else jib();
        for (int[] at : new int[][] {{-6, 6}, {5, 7}, {7, -5}, {-7, -5}}) scatter(at[0], at[1]);
    }

    private BlockState rust(int x, int y, int z) {
        double tone = Math.sin(x * 0.45 + variant) + Math.sin(z * 0.6 + y * 0.35) + (c.chance(x, y, z, 443) - 0.5) * 0.7;
        return c.palette.nth("rig_hull", tone > 0.9 ? 3 : tone > -0.3 ? 2 : 1);
    }

    /** Steel frames in a row, each deeper in the sand than the last, with a few sheets of the roof still on. */
    private void ribs() {
        c.lay(rest(0, 0, 6, 3, 1));
        for (int i = 0; i < 5; i++) {
            int x = -6 + i * 3, top = 8 - i;
            for (int side = -4; side <= 4; side += 8) for (int y = -6; y < top; y++) c.set(x, y, side, "rig_girder_y");
            for (int z = -4; z <= 4; z++) if (i != 3 || z < 0) c.set(x, top, z, "rig_girder_z");
            strut(x, top - 1, -3, Direction.NORTH, "rig_strut");
            if (i != 3) strut(x, top - 1, 3, Direction.SOUTH, "rig_strut");
            if (i == 4) break;
            for (int k = 1; k <= 2; k++) for (int z = -4; z <= 4; z++) {
                int y = top - (k == 2 ? 1 : 0);
                boolean purlin = z == -4;
                if (purlin) c.set(x + k, y, z, "rig_girder_x");
                else if (z < 3 && Math.sin(i * 1.9 + variant) + z * 0.22 < 0.1 && c.chance(x + k, 0, z, 444) > 0.12F) c.set(x + k, y, z, rust(x + k, y, z));
            }
        }
        store(-3, 2, -2);
        c.set(-4, 2, -2, "crate");
        c.set(1, 1, -2, "crate");
        c.lay(null);
    }

    /** A storage tank on its side, burst at one end. */
    private void tank() {
        c.lay(rest(0, 0, 5, 2, 2));
        for (int x = -7; x <= 7; x++) for (int y = -4; y <= 4; y++) for (int z = -4; z <= 4; z++) {
            double r = Math.hypot(y, z);
            boolean cap = x == -7 && r <= 3.1, band = x == -5 || x == -1 || x == 3;
            if (r > 3.7 || x == -7 && !cap) continue;
            // Torn away further at the top than at the bottom.
            if (x > 4 - y * 0.6 + c.chance(0, y, z, 445) * 2.5) continue;
            if (cap || r > 2.7) c.set(x, y + 4, z, band && !cap ? c.palette.nth("rig_hull", 0) : y == 0 && Math.abs(z) > 2 ? c.palette.nth("rig_white", 0) : rust(x, y, z));
            else c.air(x, y + 4, z);
        }
        // Hatch on top, and the stub of a pipe.
        c.set(-2, 8, 0, c.palette.nth("rig_hull", 4));
        c.set(-2, 9, 0, "rig_pipe_y");
        store(-4, 3, 0);
        c.attach(-1, 7, 0, "bulb", Direction.DOWN);
        c.lay(null);
        for (int[] at : new int[][] {{9, 1}, {8, -3}}) {
            c.lay(new Canvas.Rest(List.of(new BlockPos(at[0], 0, at[1])), 0));
            c.set(at[0], 1, at[1], rust(at[0], 0, at[1]));
            c.lay(null);
        }
    }

    /** The end of a crane's arm, dug in where it hit the ground. Mostly air between thin steel, or it would look like stairs. */
    private void jib() {
        c.lay(rest(-2, 0, 6, 1, 2));
        for (int x = -10; x <= 9; x++) {
            int y = 1 + Math.floorDiv(x + 10, 5), k = Math.floorMod(x + 10, 5);
            for (int z = -1; z <= 1; z += 2) {
                c.set(x, y, z, "rig_jib_x");
                if (x < 8) c.set(x, y + 4, z, "rig_jib_x");
                if (k == 0) for (int up = 1; up <= 3; up++) c.set(x, y + up, z, "rig_jib_y");
                else if (k < 4) strut(x, y + k, z, Direction.EAST, "rig_jib_strut");
            }
            if (k == 0) { c.set(x, y, 0, "rig_jib_z"); c.set(x, y + 4, 0, "rig_jib_z"); }
        }
        // The hook still hangs from the tip.
        for (int z = -1; z <= 1; z++) c.set(9, 4, z, "rig_jib_z");
        c.set(9, 3, 0, "rig_chain");
        c.lay(null);
        // Its counterweight, and what came down with it.
        c.lay(rest(-5, -6, 1, 1, 1));
        for (int x = -6; x <= -4; x++) for (int z = -7; z <= -5; z++) for (int y = 1; y <= 3; y++) c.set(x, y, z, y == 2 ? "rig_hazard" : "rig_concrete");
        c.lay(null);
        c.lay(new Canvas.Rest(List.of(new BlockPos(3, 0, 4)), 0));
        store(3, 1, 4);
        c.set(4, 1, 4, "crate");
        c.lay(null);
    }

    /** A two-bay workshop: roller doors, a pit, something up on the lift, and a pair of pumps out front. A ladder behind leads to a camp on the roof. */
    void garage() {
        for (int x = -14; x <= 14; x++) for (int z = 0; z <= 14; z++) {
            // Tarmac apron, crumbling only at its edge.
            double d = Math.hypot(x * 0.95, (z - 4) * 1.15) + c.chance(x, 0, z, 61) * 2.4;
            if (d < 12.5 && Math.hypot(x, z) <= level) c.set(x, 0, z, "asphalt");
        }
        int x0 = -11, x1 = 6, z0 = -8, z1 = 3, wall = -1;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1, inner = x == wall;
            c.set(x, 0, z, "slab");
            c.set(x, 6, z, "roof_deck");
            for (int y = 1; y <= 5; y++) {
                if (ex && ez) c.set(x, y, z, "column");
                else if (ex || ez || inner) c.set(x, y, z, y == 1 ? "siding_low" : "siding");
                else c.air(x, y, z);
            }
            // A low parapet, red over white on the front.
            if (ex || ez) c.set(x, 7, z, "trim");
        }
        for (int x = x0; x <= x1; x++) { c.set(x, 6, z1, "trim_light"); lip(x, 7, z1 + 1, Direction.SOUTH); }

        // Two bays with striped jambs. One shutter is rolled right up, the other stuck halfway.
        BlockState door = c.palette.nth("roller_door", 0), box = c.palette.nth("roller_box", 0);
        for (int bay = 0; bay < 2; bay++) {
            int from = bay == 0 ? -10 : -5;
            for (int x = from; x <= from + 3; x++) {
                for (int y = 1; y <= 4; y++) {
                    c.air(x, y, z1);
                    if (bay == 0 ? y == 4 : y >= 3) c.facing(x, y, z1, door, Direction.SOUTH);
                }
                c.facing(x, 5, z1 + 1, box, Direction.SOUTH);
                c.set(x, 5, z1, "siding");
            }
            for (int y = 1; y <= 4; y++) for (int x : new int[] {from - 1, from + 4}) if (x != x0) c.set(x, y, z1, y % 2 == 0 ? "jamb_dark" : "jamb");
        }
        for (int z = -6; z <= 1; z++) {
            // Service pit under the first bay, one deep, with a painted edge.
            boolean end = z == -6 || z == 1;
            for (int x = -9; x <= -7; x++) {
                boolean edge = end || x == -9;
                if (edge) c.set(x, 0, z, (x + z & 1) == 0 ? "jamb" : "jamb_dark");
                else { c.air(x, 0, z); c.set(x, -1, z, "slab"); }
            }
        }
        c.attach(-8, 0, -4, "spill", Direction.UP);
        c.attach(-7, 0, -2, "waste", Direction.UP);
        lifted(-4, -5, random.nextInt(3));

        // Back wall: tool boards over chests and a bench. Tyres along the side.
        c.set(-10, 1, z0 + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        c.set(-9, 1, z0 + 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        for (int x = -8; x <= -2; x++) {
            if (x == -6) store(x, 1, z0 + 1);
            else c.attach(x, 1, z0 + 1, x == -4 || x == -7 ? "tyres" : "chest", Direction.UP, Direction.SOUTH);
        }
        for (int x = -10; x <= -2; x++) if (x % 3 != 0) c.attach(x, 2, z0 + 1, "board", Direction.SOUTH);
        for (int x = -10; x <= -2; x += 2) c.attach(x, 4, z0 + 1, "tyre", Direction.SOUTH);
        for (int z = -5; z <= 1; z++) {
            if (z % 2 != 0) c.attach(x0 + 1, 1, z, "tyres", Direction.UP, Direction.EAST);
            else c.attach(x0 + 1, 2, z, z == -2 ? "sign" : "tyre", Direction.EAST);
            if (z < 0 && z % 2 == 0) c.attach(wall - 1, 2, z, "board", Direction.WEST);
        }
        for (int x : new int[] {-8, -4}) for (int z : new int[] {-5, -1}) c.attach(x, 5, z, "strip", Direction.DOWN);
        c.attach(-6, 5, -3, "garage", Direction.DOWN);
        for (int[] at : new int[][] {{-4, 0}, {-3, -6}, {-6, 1}, {-9, 6}, {-3, 6}, {2, 11}}) c.attach(at[0], 1, at[1], "spill", Direction.UP);

        // Office: a counter, a window on the yard and a door through to the bays.
        for (int y = 1; y <= 2; y++) { c.air(wall, y, 0); c.air(1, y, z1); }
        for (int x = 3; x <= 5; x++) for (int y = 2; y <= 3; y++) c.set(x, y, z1, "window");
        for (int z = -5; z <= -2; z += 3) for (int y = 2; y <= 3; y++) { c.set(x1, y, z, "window"); c.set(x0, y, z, "window"); }
        for (int x = 2; x <= 4; x++) c.set(x, 1, -2, "crate");
        c.attach(2, 2, -2, "office", Direction.UP);
        c.attach(4, 2, -2, "office", Direction.UP);
        c.set(3, 1, -4, seat(Direction.NORTH));
        store(4, 1, -6);
        c.attach(3, 5, -3, "strip", Direction.DOWN);
        dress.awning(0, 2, 3, z1 + 1, "tin_roof", 0, Direction.SOUTH);
        dress.room(0, 1, z0 + 1, x1 - 1, 3, z1 - 1, "office", 0.6F, (x, y, z) -> x <= 1 && z >= -1);
        c.attach(-6, 3, z1 + 1, "sign", Direction.SOUTH);

        // Outside: tyres by the doors, junk along the wall, and the way up at the back.
        for (int[] at : new int[][] {{x0, 5}, {-6, 5}, {x1 + 2, 1}, {x1 + 1, 2}}) if (!c.has(at[0], 1, at[1])) { c.under(at[0], 0, at[1], "slab"); c.attach(at[0], 1, at[1], "tyres", Direction.UP); }
        for (int z = -6; z <= -1; z += 2) litter(x1 + 1, z);
        for (int y = 1; y <= 7; y++) c.attach(-3, y, z0 - 1, "ladder", Direction.NORTH);
        camp(-9, 7, -5);
        c.attach(2, 7, -5, "tyres", Direction.UP);
        c.attach(4, 7, -2, "roof", Direction.UP);

        // The sign on the roof: a spanner anyone can read from far off.
        String[] spanner = {"...............", ".ss.........ss.", "..ss.......ss..", "..sssssssssss..", "..ss.......ss..", ".ss.........ss.", "..............."};
        for (int row = 0; row < spanner.length; row++) for (int i = 0; i < 15; i++) {
            boolean mark = spanner[row].charAt(i) == 's';
            if (!mark && c.chance(i, row, 0, 63) < 0.03F) continue;
            c.set(-10 + i, 15 - row, 2, mark ? "sign_mark" : "sign_board");
        }
        for (int x : new int[] {-9, -3, 3}) { c.set(x, 7, 2, "column"); c.set(x, 8, 2, "column"); }

        // Pumps on an island under a small roof.
        for (int x = 1; x <= 9; x++) for (int z = 8; z <= 10; z++) {
            boolean post = z == 9 && (x == 2 || x == 8);
            if (z == 9 && x > 1 && x < 9) c.set(x, 0, z, "slab");
            c.set(x, 5, z, x == 1 || x == 9 || z != 9 ? "trim" : "roof_deck");
            if (post) for (int y = 1; y <= 4; y++) c.set(x, y, z, y == 1 ? "jamb" : "column");
        }
        for (int x : new int[] {4, 6}) {
            c.facing(x, 1, 9, c.palette.nth("pump", 0), Direction.SOUTH);
            c.facing(x, 2, 9, c.palette.nth("pump_head", 0), Direction.SOUTH);
        }
        c.attach(5, 4, 9, "strip", Direction.DOWN);
        rubble(11, -5, 2.5, 2);
        bank(-Math.PI / 2, 10, 3, 2);
    }

    /** A stripped truck up on a two-post lift, high enough to walk under. Wheels only where they have not been sold. */
    private void lifted(int cx, int cz, int colour) {
        BlockState paint = c.palette.nth("car", colour);
        for (int z = cz; z <= cz + 5; z++) for (int x = cx; x <= cx + 1; x++) {
            c.set(x, 3, z, paint);
            if (z == cz + 2 || z == cz + 3) c.set(x, 4, z, z == cz + 3 ? "window" : "cab");
        }
        for (int side = -1; side <= 1; side += 2) {
            int x = side < 0 ? cx - 1 : cx + 2;
            for (int y = 1; y <= 5; y++) if (x < -1) c.set(x, y, cz + 2, "lift");
            for (int z : new int[] {cz + 1, cz + 4}) if (side < 0 || z > cz + 1) c.attach(x, 3, z, "tyre", side < 0 ? Direction.WEST : Direction.EAST);
        }
        c.attach(cx, 3, cz + 6, "headlamp", Direction.SOUTH);
        c.attach(cx + 1, 3, cz + 6, "headlamp", Direction.SOUTH);
    }

    /** On its own by the way, with a sign and a few things left by people who stopped. */
    void oddity() {
        for (int x = -4; x <= 4; x++) for (int z = -3; z <= 3; z++) if (Math.hypot(x, z) + c.chance(x, 0, z, 253) < 5) c.set(x, 0, z, "path");
        attraction(0, 0, variant);
        // Something for whoever walks round the back.
        c.set(-2, 0, -4, "path");
        store(-2, 1, -4);
        for (int[] at : new int[][] {{-4, 3}, {3, 3}, {5, 2}, {-5, -2}}) litter(at[0], at[1]);
    }

    /** A derrick over a well, its pump shed and tanks around it. A ladder up one leg leads to two decks, the best loot on the upper. */
    void pumpingStation() {
        int low = 8, high = 24;
        for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) {
            double d = Math.hypot(x, z) + c.chance(x >> 1, 0, z >> 1, 261) * 2;
            if (d < 8.5) c.set(x, 0, z, old(x, 0, z, false));
            else if (d < 14 && blot(x, z) > 0) c.set(x, 0, z, c.palette.nth("rig_ground", blot(x, z) > 0.8 ? 0 : 1));
        }
        // Four legs, a ring of steel every eighth block and crossed braces on each face.
        for (int y = 1; y <= high; y++) for (int i = -4; i <= 4; i++) for (int side = -4; side <= 4; side += 8) {
            boolean corner = Math.abs(i) == 4, ring = y % 8 == 0;
            int a = (y - 1) % 8 - 3;
            if (corner) c.set(i, y, side, y < 13 ? "rig_girder_y" : "rig_steel_y");
            else if (ring) {
                c.set(i, y, side, "rig_steel_x");
                c.set(side, y, i, "rig_steel_z");
            } else if (y > low && i == 0 && a == 0) {
                c.facing(0, y, side, c.palette.nth("rig_cross", 0), Direction.EAST);
                c.facing(side, y, 0, c.palette.nth("rig_cross", 0), Direction.NORTH);
            } else if (y > low && Math.abs(i) == Math.abs(a)) {
                strut(i, y, side, i == a ? Direction.EAST : Direction.WEST, "rig_brace");
                strut(side, y, i, i == a ? Direction.SOUTH : Direction.NORTH, "rig_brace");
            }
        }
        for (int x = -4; x <= 4; x += 8) for (int z = -4; z <= 4; z += 8) {
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) c.set(x + i, 0, z + j, "rig_concrete");
            c.set(x, 1, z, "rig_concrete");
        }
        // Above the upper deck the legs lean in to the crown.
        for (int y = high + 1; y <= 35; y++) {
            int h = Math.max(1, 4 - (y - high) / 3);
            for (int x = -h; x <= h; x++) for (int z = -h; z <= h; z++) {
                boolean ex = Math.abs(x) == h, ez = Math.abs(z) == h;
                if (ex && ez) c.set(x, y, z, "rig_steel_y");
                else if ((ex || ez) && (y - high) % 3 == 2 && h > 1) c.set(x, y, z, ex ? "rig_steel_z" : "rig_steel_x");
            }
        }
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 1; z++) c.set(x, 36, z, c.palette.nth("rig_hull", 3));
        for (int z = -1; z <= 1; z += 2) for (int y = 37; y <= 39; y++) c.set(0, y, z, "rig_steel_y");
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) {
            double d = Math.hypot(x, y);
            if (d < 0.6 || d > 2.4 && d < 3.4 || d <= 2.4 && (x == 0 || y == 0)) c.set(x, 39 + y, 0, d > 2.4 ? c.palette.nth("rig_trim", 0) : d < 0.6 ? c.palette.nth("rig_hull", 4) : c.palette.nth(x == 0 ? "rig_steel_y" : "rig_steel_x", 0));
        }
        c.attach(0, 43, 0, "rig_lamp", Direction.UP);

        for (int deck : new int[] {low, high}) for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            int r = Math.max(Math.abs(x), Math.abs(z));
            if (x == 4 && z == 5 || r < 3 || deck == low && r < 4) continue;
            if (Math.abs(x) != 4 || Math.abs(z) != 4) c.set(x, deck, z, blot(x + deck, z) > 0.9 ? c.palette.nth("rig_hull", 2) : c.palette.nth("rig_deck", 0));
            if (r == 5 && (x < 2 || z < 4) && c.chance(x, deck, z, 263) < 0.9F) rail(x, deck + 1, z, 5, 5);
        }
        for (int y = 1; y <= high; y++) c.attach(4, y, 5, "rig_rungs", Direction.SOUTH);

        // The string down the middle: cables from the wheel, a great copper drum, and the rod that goes into the well.
        for (int y = 19; y <= 35; y++) { c.set(-1, y, 0, "wire_y"); c.set(1, y, 0, "wire_y"); }
        for (int y = 12; y <= 18; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean cap = y == 12 || y == 18;
            if (Math.hypot(x, z) <= (cap ? 1.5 : 2.4)) c.set(x, y, z, cap ? c.palette.nth("rig_hull", 1) : y == 15 ? c.palette.nth("rig_white", 0) : copper(x, y, z));
        }
        for (int y = 0; y <= 11; y++) c.set(0, y, 0, "rig_pipe_y");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            double d = Math.hypot(x, z);
            if (d > 2.4 || d < 0.5) continue;
            if (d < 1.5) { c.set(x, 0, z, "oil"); continue; }
            c.set(x, 1, z, "rig_hazard");
        }
        // A jib on the upper deck still holds its last load.
        for (int x = 5; x <= 9; x++) c.set(-x, high + 1, 0, "rig_jib_x");
        c.set(-6, high + 2, 0, "rig_jib_y");
        strut(-7, high + 2, 0, Direction.EAST, "rig_jib_strut");
        for (int y = high - 6; y <= high; y++) c.set(-9, y, 0, "rig_chain");
        for (int x = -10; x <= -8; x++) for (int z = -1; z <= 1; z++) if (c.chance(x, 0, z, 264) < 0.8F || x == -9 && z == 0) c.set(x, high - 7, z, "crate");
        store(-3, high + 1, -4);
        c.attach(3, high + 1, -4, "waste", Direction.UP);
        c.attach(-4, high + 1, 3, "roof", Direction.UP, Direction.EAST);
        c.attach(4, high + 1, -2, "waste", Direction.UP, Direction.WEST);
        c.attach(-4, low + 1, -2, "waste", Direction.UP);
        c.attach(2, low + 1, -4, "roof", Direction.UP);
        for (int x : new int[] {-2, 2}) c.attach(x, low - 1, 4, "lamp", Direction.DOWN);
        c.attach(-4, 3, 5, "sign", Direction.SOUTH);

        pumpShed(7, -5);
        // Pipeline round the back, from the shed past the well to the tanks, burst where it leaked.
        for (int x = -9; x <= 9; x++) {
            if (x == 3 || x == 4) continue;
            if (x % 4 == 0) c.under(x, 0, -7, "rig_concrete");
            c.set(x, 1, -7, x % 4 == 0 ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_pipe_x", 0));
        }
        for (int x = 2; x <= 5; x++) for (int z = -8; z <= -6; z++) if (x > 2 && x < 5 || z == -7) c.set(x, 0, z, "oil");
        c.set(9, 1, -6, "rig_pipe_z");
        for (int z = -6; z <= -3; z++) c.set(0, 1, z, "rig_pipe_z");
        tank(-9, -2, 3, 6, false);
        tank(-7, 6, 2, 3, true);
        for (int[] at : new int[][] {{7, 5}, {9, 3}, {-3, 9}, {4, 9}, {-11, 3}}) litter(at[0], at[1]);
        bank(Math.PI, 11, 3, 2);
    }

    /** Tin shed with the engine in it. Its flywheel turns outside, towards the well. */
    private void pumpShed(int x0, int z0) {
        int x1 = x0 + 4, z1 = z0 + 5;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            c.set(x, 0, z, "rig_concrete");
            for (int y = 1; y <= 4; y++) {
                if (ex && ez) c.set(x, y, z, "rig_steel_y");
                else if (ex || ez) c.set(x, y, z, y == 1 ? c.palette.nth("rig_concrete", 0) : c.palette.nth("siding", 0));
                else c.air(x, y, z);
            }
            c.set(x, 5, z, ex || ez ? "rig_trim" : "tin_deck");
        }
        int door = x0 + 2, mid = z0 + 2;
        for (int y = 1; y <= 2; y++) c.air(door, y, z1);
        c.set(x1, 2, mid, "window");
        c.set(x1, 2, mid + 1, "window");
        dress.awning(door - 1, door + 1, 3, z1 + 1, "tin_roof", 0, Direction.SOUTH);
        for (int y = 1; y <= 5; y++) for (int z = -2; z <= 2; z++) {
            double d = Math.hypot(y - 3, z);
            if (d > 1.6 && d < 2.6) c.set(x0 - 1, y, mid + z, "rig_trim");
            else if (d <= 1.6 && (y == 3 || z == 0)) c.set(x0 - 1, y, mid + z, z == 0 && y == 3 ? c.palette.nth("rig_hull", 4) : c.palette.nth(z == 0 ? "rig_steel_y" : "rig_steel_z", 0));
        }
        c.set(x0 + 1, 1, mid, c.palette.nth("rig_hull", 1));
        c.set(x0 + 1, 2, mid, "copper");
        c.set(x0 + 1, 3, mid, c.palette.nth("rig_hull", 4));
        store(x1 - 1, 1, z0 + 1);
        c.attach(door, 4, mid, "strip", Direction.DOWN);
        dress.room(x0 + 1, 1, z0 + 1, x1 - 1, 4, z1 - 1, "garage", 0.55F, (x, y, z) -> x == door && z > z0 + 1);
        for (int y = 6; y <= 9; y++) c.set(x1 - 1, y, z0 + 1, "stack_iron");
        c.attach(x0 + 1, 6, z1 - 1, "roof", Direction.UP);
    }

    /** Riveted copper, gone green. A burst one has lost its lid and still holds some oil. */
    private void tank(int cx, int cz, int r, int height, boolean burst) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.hypot(x, z);
            if (d > r + 0.35) continue;
            boolean shell = d > r - 0.75;
            c.set(cx + x, 0, cz + z, "rig_concrete");
            int top = burst ? height - (int) (0.9 + 0.95 * Math.sin(Math.atan2(z, x) * 2 + variant)) : height;
            for (int y = 1; y <= top; y++) if (shell) c.set(cx + x, y, cz + z, y == 1 ? c.palette.nth("rig_hull", 1) : y == 4 ? c.palette.nth("rig_white", 0) : copper(cx + x, y, cz + z));
            if (shell) continue;
            if (burst) c.set(cx + x, 1, cz + z, "oil");
            else c.set(cx + x, height, cz + z, copper(cx + x, height, cz + z));
        }
        if (burst) return;
        c.set(cx, height + 1, cz, c.palette.nth("rig_hull", 3));
        c.attach(cx + 1, height + 1, cz + 1, "waste", Direction.UP);
        for (int y = 1; y <= height; y++) c.attach(cx, y, cz + r + 1, "rig_rungs", Direction.SOUTH);
    }

    /** A well that blew out and never stopped: a black plume over a lake of tar, with the wreck of its derrick lying beside it. */
    void spout() {
        double turn = random.nextDouble() * 6;
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) {
            double a = Math.atan2(z, x), d = Math.hypot(x, z), shore = 5.6 + Math.sin(a * 2 + turn) * 1.1 + Math.sin(a * 3 - turn) * 0.8;
            if (d < shore) c.set(x, 0, z, "oil");
            else if (d < shore + 1 + c.chance(x >> 1, 0, z >> 1, 271) * 0.8) c.set(x, 0, z, "oily");
            else if (d < shore + 2 + Math.max(0, blot(x, z)) * 1.5) c.set(x, 0, z, "rig_ground_edge");
        }
        // Wellhead: a square of concrete, a flange and the casing the jet comes out of.
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            c.set(x, 0, z, "rig_concrete");
            c.set(x, 1, z, x == 0 && z == 0 ? c.palette.nth("rig_pipe_y", 0) : x == 0 || z == 0 ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_hazard", 0));
        }
        c.set(0, 2, 0, "rig_pipe_y");
        c.set(-1, 2, 0, "rig_trim");
        int top = 17 + random.nextInt(4);
        for (int y = 3; y <= top - 2; y++) c.set(0, y, 0, "jet");
        // It widens on the way up into a ragged cloud, thinner the further out, and leans with the wind.
        double lean = 2.6, wx = Math.cos(turn), wz = Math.sin(turn);
        for (int y = 6; y <= top + 1; y++) {
            double up = (y - 6) / (double) (top - 5), r = 0.6 + up * 3.2 * (y > top - 2 ? 0.75 : 1), off = up * up * lean;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                double d = Math.hypot(x - wx * off, z - wz * off);
                if (d > r || c.has(x, y, z)) continue;
                double thick = 1 - d / (r + 0.3);
                if (c.chance(x, y >> 1, z, 273) < 0.25 + thick * 0.95) c.set(x, y, z, thick > 0.62 ? "jet" : "spray");
            }
        }
        // Drops trail off under the lee side.
        for (int k = 0; k < 7; k++) {
            double a = turn + (c.chance(k, 0, 0, 274) - 0.5) * 2.4, d = 2.6 + c.chance(k, 1, 0, 274) * 2.4;
            int x = (int) Math.round(Math.cos(a) * d + wx), z = (int) Math.round(Math.sin(a) * d + wz), y = top - 1;
            while (y > 6 && !c.has(x, y, z)) y--;
            for (int n = 1 + (int) (c.chance(k, 2, 0, 274) * 5); n > 0 && c.has(x, y, z) && y > 4; n--) if (!c.has(x, --y, z)) c.set(x, y, z, "spray"); else n++;
        }
        // Stumps of the derrick, and the rest of it on its side along the back.
        for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) {
            int h = 2 + (int) (c.chance(x, 0, z, 276) * 5);
            for (int y = 0; y <= h; y++) c.set(x, y, z, y < 2 ? "rig_concrete" : "rig_girder_y");
            if (h > 3) c.set(x - Integer.signum(x), h, z, "rig_girder_x");
        }
        for (int x = -8; x <= 8; x++) {
            // Tapers towards the crown, where it broke.
            int h = x < 0 ? 4 : 3, step = Math.floorMod(x, 4);
            for (int y = 1; y <= h; y++) for (int w = 0; w < h; w++) {
                boolean ey = y == 1 || y == h, ez = w == 0 || w == h - 1;
                int z = -10 + w;
                if (x > 4 && c.chance(x, y, z, 277) < 0.2F * (x - 4)) continue;
                if (ey && ez) c.set(x, y, z, "rig_girder_x");
                else if (ez && h > 2 && step == 0) c.set(x, y, z, "rig_girder_y");
                else if (ez && h == 4 && step == y - 1) strut(x, y, z, Direction.EAST, "rig_brace");
                else if (ez && h == 3 && step == 2) c.facing(x, y, z, c.palette.nth("rig_cross", 0), Direction.EAST);
                else if (ey && y > 1 && step == 0) c.set(x, y, z, "rig_girder_z");
                else if (!ey && !ez) c.air(x, y, z);
            }
        }
        store(-5, 1, -8);
        c.under(-5, 0, -8, "rig_ground_edge");
        // Pipe that was meant to carry it off.
        for (int z = 2; z <= 10; z++) if (z != 7) c.set(0, 1, z, z == 5 ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_pipe_z", 0));
        c.set(0, 2, 5, "rig_trim");
        // The crew's hut, tarred on the side that faces the well.
        for (int x = 7; x <= 10; x++) for (int z = 2; z <= 6; z++) {
            boolean ex = x == 7 || x == 10, ez = z == 2 || z == 6;
            c.set(x, 0, z, "rig_concrete");
            for (int y = 1; y <= 3; y++) {
                if (x == 7 && y < 3 && z == 4) c.air(x, y, z);
                else if (ex || ez) c.set(x, y, z, ex && ez ? c.palette.nth("rig_steel_y", 0) : x == 7 && y < 2 + c.chance(x, 0, z, 279) * 1.6 ? c.palette.nth("tar", 0) : c.palette.nth("siding", 0));
                else c.air(x, y, z);
            }
            c.set(x, 4, z, ex || ez ? "rig_trim" : "tin_deck");
        }
        c.set(6, 0, 4, "rig_concrete");
        store(9, 1, 3);
        c.set(10, 2, 4, "window");
        c.attach(8, 3, 4, "bulb", Direction.DOWN);
        dress.room(8, 1, 3, 9, 3, 5, "garage", 0.6F, (x, y, z) -> x == 8 && z == 4);
        c.attach(6, 2, 5, "sign", Direction.WEST);
        for (int[] at : new int[][] {{-8, 5}, {5, 9}, {-9, 1}, {-5, 9}}) litter(at[0], at[1]);
        for (int x : new int[] {-3, 3}) {
            c.under(x, 0, 10, "rig_concrete");
            for (int y = 1; y <= 3; y++) c.set(x, y, 10, "rig_hazard");
            c.attach(x, 3, 11, "sign", Direction.SOUTH);
        }
    }

    /** Oil come up by itself, and the little still somebody built next to it. Its flare burns on: the smoke shows for miles. */
    void seep() {
        double turn = random.nextDouble() * 6;
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double px = x + 3, pz = z - 1, a = Math.atan2(pz, px), d = Math.hypot(px, pz), shore = 2.7 + Math.sin(a * 2 + turn) * 0.8;
            if (Math.hypot(x, z) > level) continue;
            if (d < shore) c.set(x, 0, z, "oil");
            else if (d < shore + 0.7 + c.chance(x >> 1, 0, z >> 1, 291) * 0.7) c.set(x, 0, z, "oily");
            else if (d < shore + 1.4 + Math.max(0, blot(x, z)) * 1.4) c.set(x, 0, z, "rig_ground_edge");
        }
        // Still: a fat banded tank with a dark cap, a firebox on its side and the flare on top.
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            double d = Math.hypot(x, z);
            if (d > 2.4) continue;
            c.set(3 + x, 0, z, "rig_concrete");
            for (int y = 1; y <= 4; y++) c.set(3 + x, y, z, y == 1 ? c.palette.nth("rig_hull", 1) : c.palette.nth(y == 3 ? "rig_trim" : "rig_white", 0));
            if (d < 1.6) c.set(3 + x, 5, z, c.palette.nth("rig_hull", 0));
        }
        for (int y = 6; y <= 9; y++) c.set(3, y, 0, "stack_iron");
        c.set(3, 0, 3, "rig_concrete");
        c.facing(3, 1, 3, Blocks.BLAST_FURNACE.defaultBlockState(), Direction.SOUTH);
        for (int y = 2; y <= 3; y++) c.set(3, y, 3, "stack_brick");
        // A pipe drinks from the pool.
        c.set(0, 1, 1, "rig_pipe_x");
        c.set(-1, 1, 1, "rig_pipe_x");
        c.set(-2, 0, 1, "rig_concrete");
        c.set(-2, 1, 1, "well_head");
        // Aerial, windbreak and what the owner left.
        c.set(6, 0, -2, "rig_concrete");
        for (int y = 1; y <= 7; y++) c.set(6, y, -2, y < 7 ? c.palette.nth("rig_lattice", 0) : c.palette.nth("rig_hull", 4));
        c.attach(6, 8, -2, "rig_lamp", Direction.UP);
        for (int x = 1; x <= 5; x++) { c.under(x, 0, -4, "path"); for (int y = 1; y <= 1 + (int) (c.chance(x, 0, 0, 292) * 2.4); y++) c.set(x, y, -4, x % 4 == 1 ? c.palette.nth("rig_girder_y", 0) : c.palette.nth("siding", x < 3 ? 1 : 0)); }
        c.set(6, 0, 1, "path");
        store(6, 1, 1);
        c.set(6, 0, 2, "path");
        c.set(6, 1, 2, "crate");
        c.attach(1, 3, 3, "sign", Direction.SOUTH);
        for (int[] at : new int[][] {{1, 4}, {5, 4}, {-5, -3}, {-4, 5}}) litter(at[0], at[1]);
    }

    /**
     * A drilling platform left standing where a sea used to be. One leg is hollow: a ladder leads up it to the machine hall,
     * a second one from there to the open deck with the crew's quarters, the cranes and a camp.
     */
    void rig() {
        int hall = 20, deck = 26;
        // Old sea bed under it, in broad patches that run into the sand.
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            double d = Math.hypot(x, z), patch = Math.sin(x * 0.33 + variant) + Math.sin(z * 0.41 - variant) + Math.sin((x + z) * 0.23);
            double depth = patch + c.chance(x, 0, z, 302) * 0.35 - 0.4 - d * 0.06;
            if (d <= level + 1 && depth > 0) c.set(x, 0, z, c.palette.nth("rig_ground", depth > 0.7 ? 0 : 1));
        }
        pool(0, 0, 3.8);
        pool(9, 8, 5);
        pool(-9, -8, 4.6);
        pool(15, -3, 2.6);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) leg(sx * 9, sz * 7, hall, sx < 0 && sz > 0);
        // Bracing: a belt round all four legs, and tubes from it to the hull. Below the belt it stays open.
        for (int z = -7; z <= 7; z += 14) {
            for (int x = -6; x <= 6; x++) { c.under(x, 9, z, "rig_girder_x"); c.under(x, hall - 1, z, "rig_girder_x"); }
            for (int k = 0; k <= 5; k++) { strut(k - 6, 13 + k, z, Direction.EAST, "rig_strut"); strut(6 - k, 13 + k, z, Direction.WEST, "rig_strut"); }
        }
        for (int x = -9; x <= 9; x += 18) {
            for (int z = -4; z <= 4; z++) { c.under(x, 9, z, "rig_girder_z"); c.under(x, hall - 1, z, "rig_girder_z"); }
            for (int k = 0; k <= 8; k++) if (k != 4) { strut(x, 10 + k, k - 4, Direction.SOUTH, "rig_strut"); strut(x, 10 + k, 4 - k, Direction.NORTH, "rig_strut"); }
            c.set(x, 14, 0, "rig_lattice");
        }
        // Riser from the wellhead, up through both decks.
        for (int y = 0; y <= deck + 4; y++) c.set(0, y, 0, "rig_pipe_y");
        for (int i = 0; i < 4; i++) { Direction d = Direction.from2DDataValue(i); c.set(d.getStepX(), 1, d.getStepZ(), c.palette.nth("rig_hull", 1)); }
        for (int x = 2; x <= 6; x++) c.set(x, 1, 0, "rig_pipe_x");

        hall(hall, deck);
        deck(deck);
        // It has bled down two of the legs, and a burst pipe under the hull still pours.
        for (int side = -1; side <= 1; side += 2) for (int k = -1; k <= 1; k++) {
            int run = k == 0 ? 13 + (int) (c.chance(side, k, 0, 318) * 5) : 2 + (int) (c.chance(side, k, 0, 318) * 8);
            for (int y = hall - 1; y > hall - 1 - run; y--) for (int out = 4; out >= 2; out--) {
                if (c.has(side * 9 + k, y, side * (7 + out))) { c.set(side * 9 + k, y, side * (7 + out), "tar"); break; }
            }
        }
        for (int x = 12; x <= 14; x++) c.set(x, hall - 1, -3, "rig_pipe_x");
        for (int y = hall - 3; y <= hall - 1; y++) c.set(15, y, -3, "rig_pipe_y");
        for (int y = 1; y <= hall - 4; y++) c.set(15, y, -3, "spray");

        // On the ground: a lifeboat that came down on its own, and what fell with it.
        boat(3, 1, 14, true);
        store(8, 1, 13);
        c.under(8, 0, 13, "path");
        for (int[] at : new int[][] {{-5, 13}, {-4, 14}, {13, 3}, {-14, -2}, {4, -12}}) litter(at[0], at[1]);
        rubble(13, -9, 2.6, 2);
        bank(-Math.PI / 2, 12, 5, 3);
    }

    /** A tube or thin brace that climbs one block for every block it goes towards {@code up}. */
    private void strut(int x, int y, int z, Direction up, String role) {
        if (!c.has(x, y, z)) c.facing(x, y, z, c.palette.nth(role, 0), up);
    }

    /** Oil with a ragged, scorched shore. Leaves whatever stands there alone. */
    private void pool(int cx, int cz, double r) {
        double turn = c.chance(cx, 0, cz, 320) * 6;
        int reach = (int) r + 3;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            double d = Math.hypot(x, z), a = Math.atan2(z, x), shore = r + Math.sin(a * 2 + turn) * r * 0.16 + Math.sin(a * 3 - turn) * r * 0.14;
            if (Math.hypot(cx + x, cz + z) > level) continue;
            if (d < shore) c.set(cx + x, 0, cz + z, "oil");
            else if (d < shore + 1 + c.chance(cx + x, 0, cz + z, 321) * 0.6) c.set(cx + x, 0, cz + z, "oily");
            else if (d < shore + 2 + c.chance(cx + x, 0, cz + z, 321) * 0.6) c.under(cx + x, 0, cz + z, "rig_ground_edge");
        }
    }

    /** Oily at the foot, then rust, then bare steel; the tones run into each other, and rust hangs down in streaks. */
    private void shade(int x, int y, int z, int height) {
        double at = (y + c.chance(x, y, z, 304) * 2 + c.chance(x, 0, z, 317) * 5 - 3.5) / height;
        c.set(x, y, z, c.palette.nth("rig_hull", (int) Math.max(0, Math.min(4, at * 5))));
    }

    private void leg(int cx, int cz, int height, boolean hollow) {
        for (int y = 0; y <= height; y++) for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            // Concrete footing, steel column with a collar where the braces meet it, and a head that spreads under the hull.
            double d = Math.hypot(x, z), r = y < 2 ? 3.9 : y == 2 ? 3.2 : y == 9 ? 2.9 : y >= height - 2 ? 2.4 + (y - height + 3) * 0.45 : 2.4;
            if (d > r) continue;
            if (hollow && y > 0 && d < 1.5) c.air(cx + x, y, cz + z);
            else if (y < 3) c.set(cx + x, y, cz + z, "rig_concrete");
            else if (y == 9 && d > 2.4) c.set(cx + x, y, cz + z, c.palette.nth("rig_hull", 3));
            else if ((y == 5 || y == 6) && d > 1.9) c.set(cx + x, y, cz + z, "rig_hazard");
            else shade(cx + x, y, cz + z, height);
        }
        if (!hollow) return;
        for (int y = 1; y <= 2; y++) for (int z = 2; z <= 3; z++) c.air(cx, y, cz + z);
        c.set(cx, 0, cz + 4, "rig_concrete");
        for (int x = -1; x <= 1; x++) { if (x != 0) for (int y = 1; y <= 2; y++) c.set(cx + x, y, cz + 3, "rig_hazard"); c.set(cx + x, 3, cz + 3, "rig_hazard"); }
        for (int y = 1; y <= height; y++) c.attach(cx, y, cz - 1, "rig_rungs", Direction.SOUTH);
        for (int y = 8; y < height - 2; y += 6) {
            c.set(cx + 2, y, cz, "window");
            // Somewhere to rest, clear of the ladder.
            for (int x = -1; x <= 1; x++) c.set(cx + x, y - 1, cz + 1, "rig_deck");
            c.attach(cx - 1, y, cz + 1, "waste", Direction.UP, Direction.EAST);
        }
        c.attach(cx + 1, 1, cz, "waste", Direction.UP, Direction.WEST);
        c.attach(cx - 1, 3, cz + 4, "sign", Direction.SOUTH);
    }

    private void rail(int x, int y, int z, int halfX, int halfZ) {
        BlockState rail = c.palette.nth("rig_rail", 0);
        if (Math.abs(x) == halfX) c.facing(x, y, z, rail, x > 0 ? Direction.EAST : Direction.WEST);
        else if (Math.abs(z) == halfZ) c.facing(x, y, z, rail, z > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** Machine hall between the legs' heads and the deck: girders outside, plating set back between them, and a walkway all round. */
    private void hall(int y0, int top) {
        for (int x = -14; x <= 14; x++) for (int z = -11; z <= 11; z++) {
            boolean ex = Math.abs(x) == 14, ez = Math.abs(z) == 11;
            if (Math.abs(x) <= 2 && Math.abs(z) <= 2 && !(x == 0 && z == 0) || x == -9 && z == 6) continue;
            boolean mouth = Math.abs(x) <= 3 && Math.abs(z) <= 3;
            c.set(x, y0, z, ex && ez ? "rig_lattice" : ex ? "rig_steel_z" : ez ? "rig_steel_x" : mouth ? "rig_hazard" : "rig_deck");
            // One stretch of the rail has gone.
            if (!(z == 11 && x > 8 && x < 12)) rail(x, y0 + 1, z, 14, 11);
        }
        for (int x = -12; x <= 12; x++) for (int z = -9; z <= 9; z++) {
            boolean fx = Math.abs(x) == 12, fz = Math.abs(z) == 9, px = Math.abs(x) == 11 && Math.abs(z) <= 8, pz = Math.abs(z) == 8 && Math.abs(x) <= 11;
            boolean post = fz && x % 4 == 0 || fx && (Math.abs(z) == 9 || Math.abs(z) == 5 || z == 0);
            for (int y = y0 + 1; y < top; y++) {
                int row = y - y0;
                if (fx || fz) {
                    if (post) c.set(x, y, z, "rig_girder_y");
                    else if (row == 5) c.set(x, y, z, fx ? "rig_girder_z" : "rig_girder_x");
                } else if (px || pz) {
                    // The corner towards the big crane has been torn open.
                    if (x > 5 && z > 3 && (x - 5) + (z - 3) > 4 + c.chance(x, y, z, 310) * 2 - row * 0.4) continue;
                    boolean pane = (row == 2 || row == 3) && (pz && Math.floorMod(x, 4) == 2 || px && (Math.abs(z) == 7 || z == 3));
                    int tone = row - 1 - (c.chance(x >> 1, y >> 1, z >> 1, 322) < 0.35F ? 1 : 0);
                    c.set(x, y, z, pane ? c.palette.nth("window", 0) : c.palette.nth("rig_hull", Math.max(0, tone)));
                } else c.air(x, y, z);
            }
        }
        for (int side = -1; side <= 1; side += 2) for (int y = y0 + 1; y <= y0 + 2; y++) { c.air(-6, y, side * 8); c.air(side * 11, y, -2); }
        // Rail round the well, with a gap where somebody has gone over.
        for (int i = -3; i <= 3; i++) for (int side = -3; side <= 3; side += 6) {
            BlockState rail = c.palette.nth("rig_rail", 0);
            if (side < 0 || i < 1) c.facing(i, y0 + 1, side, rail, side > 0 ? Direction.NORTH : Direction.SOUTH);
            if (Math.abs(i) < 3) c.facing(side, y0 + 1, i, rail, side > 0 ? Direction.WEST : Direction.EAST);
        }
        // Two engines along the back, each on a concrete bed with a flywheel and an exhaust.
        for (int cx = -5; cx <= 5; cx += 10) {
            for (int x = -2; x <= 2; x++) for (int z = -7; z <= -6; z++) c.set(cx + x, y0 + 1, z, "rig_concrete");
            for (int x = -1; x <= 1; x++) { for (int z = -7; z <= -6; z++) c.set(cx + x, y0 + 2, z, "rig_steel_x"); c.set(cx + x, y0 + 3, -7, c.palette.nth("rig_hull", 4)); }
            for (int y = 1; y <= 3; y++) for (int z = -1; z <= 1; z++) c.set(cx + 3, y0 + y, -6 + z, y == 2 && z == 0 ? "rig_pipe_x" : "rig_trim");
            for (int y = y0 + 4; y < top; y++) c.set(cx, y, -7, "rig_pipe_y");
        }
        // Way up to the deck.
        for (int y = y0 + 1; y <= top; y++) { c.set(10, y, -7, "rig_girder_y"); c.attach(10, y, -6, "rig_rungs", Direction.SOUTH); }
        store(-10, y0 + 1, -7);
        store(4, y0 + 1, 7);
        for (int[] at : new int[][] {{-6, 0}, {6, 0}, {0, 6}, {0, -5}}) c.attach(at[0], top - 1, at[1], "strip", Direction.DOWN);
        dress.room(-10, y0 + 1, -7, 10, top - 1, 7, "garage", 0.4F, (x, y, z) -> Math.abs(z) > 6 && Math.abs(x + 6) < 2 || Math.abs(x) > 9 && Math.abs(z + 2) < 2 || Math.hypot(x + 9, z - 6) < 2.5);
        // Struts from the frame out to the edge of the deck.
        for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 2; k++) {
            for (int x = -12; x <= 12; x += 8) strut(x, top - 2 + k, side * (10 + k), side > 0 ? Direction.SOUTH : Direction.NORTH, "rig_strut");
            for (int z = -5; z <= 5; z += 5) strut(side * (13 + k), top - 2 + k, z, side > 0 ? Direction.EAST : Direction.WEST, "rig_strut");
        }
    }

    private void deck(int y0) {
        for (int x = -15; x <= 15; x++) for (int z = -12; z <= 12; z++) {
            boolean ex = Math.abs(x) == 15, ez = Math.abs(z) == 12;
            if (x == 10 && z == -6 || Math.abs(x) <= 1 && Math.abs(z) <= 1 && !(x == 0 && z == 0)) continue;
            // Something heavy fell through between the camp and the crane, and bent the plates round the hole.
            double hole = Math.hypot(x - 6, z - 4) - c.chance(x, y0, z, 312) * 0.8;
            if (hole < 1.6) continue;
            c.set(x, y0, z, ex || ez ? c.palette.nth("rig_trim", 0) : hole < 2.6 ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_deck", 0));
            boolean davit = z == 12 && x > -7 && x < 1, stairs = x == 15 && z == -9;
            if (!davit && !stairs) rail(x, y0 + 1, z, 15, 12);
        }
        derrick(0, y0, 1, 4, 3, 3, 2);
        for (int y = 5; y <= 23; y++) c.set(0, y0 + y, 1, "rig_chain");
        derrick(0, y0, -8, 3, 2, 2);

        quarters(-14, -11, y0);
        helipad(-10, y0 + 11, -8);
        crane(11, y0, 8);
        // A smaller one on the other side has bent and hangs over the rail.
        for (int y = 1; y <= 5; y++) c.set(-13, y0 + y, 8, "rig_jib_y");
        for (int x = -16; x <= -14; x++) c.set(x, y0 + 5, 8, "rig_jib_x");
        for (int k = 0; k <= 3; k++) strut(-17 - k, y0 + 4 - k, 8, Direction.EAST, "rig_jib_strut");
        for (int y = y0 - 4; y <= y0; y++) c.set(-20, y, 8, "rig_chain");
        c.set(-20, y0 - 5, 8, "rig_hook");
        // Flare boom off the far corner, propped from the walkway; its stack still smokes.
        for (int x = 16; x <= 20; x++) c.set(x, y0, -9, "rig_steel_x");
        for (int k = 0; k <= 4; k++) strut(15 + k, y0 - 5 + k, -9, Direction.EAST, "rig_strut");
        for (int y = 1; y <= 7; y++) c.set(20, y0 + y, -9, "stack_iron");
        // Lifeboat still in its davits.
        boat(-3, y0 - 5, 15, false);
        for (int x = -5; x <= -1; x += 4) {
            for (int y = 1; y <= 3; y++) c.set(x, y0 + y, 12, "rig_steel_y");
            for (int z = 13; z <= 15; z++) c.set(x, y0 + 3, z, "rig_steel_z");
            for (int y = y0 - 2; y <= y0 + 2; y++) c.under(x, y, 15, "rig_chain");
        }
        c.origin(8, y0 + 1, -9);
        box(1 + (variant & 1), 0, 0, false);
        c.origin(9, y0 + 5, -9);
        box(0, 0, 0, false);
        c.origin(0, 0, 0);
        camp(-12, y0 + 1, 1);
        // Clutter keeps to the corners, so the middle of the deck stays clear.
        for (int[] at : new int[][] {{-13, 10}, {-12, 10}, {-13, 9}, {14, 0}, {14, -1}, {13, 0}, {6, -7}}) c.attach(at[0], y0 + 1, at[1], "roof", Direction.UP);
        for (int[] at : new int[][] {{14, -2}, {-11, 11}, {8, 10}}) c.attach(at[0], y0 + 1, at[1], "garage", Direction.UP);
    }

    /** Drilling tower in stages, each narrower than the last: girders at the corners, crossed braces between, a ring on top of each. */
    private void derrick(int cx, int y0, int cz, int... stages) {
        int y = y0 + 1;
        for (int s = 0; s < stages.length; s++) {
            int h = stages[s], open = 2 * h - 1;
            String steel = s * 2 < stages.length ? "rig_girder" : "rig_steel";
            for (int k = 0; k < open; k++) {
                for (int i = -h; i <= h; i += 2 * h) for (int j = -h; j <= h; j += 2 * h) c.set(cx + i, y + k, cz + j, steel + "_y");
                int a = k + 1 - h;
                for (int side = -h; side <= h; side += 2 * h) {
                    // The front of the lowest stage is left open to walk in.
                    boolean gate = s == 0 && side > 0 && k < h - 1;
                    // A lintel over that opening carries the braces above it.
                    boolean lintel = s == 0 && side > 0 && k == h - 1;
                    if (lintel) for (int i = 1 - h; i < h; i++) c.set(cx + i, y + k, cz + side, steel + "_x");
                    if (a == 0) { if (!lintel) c.facing(cx, y + k, cz + side, c.palette.nth("rig_cross", 0), Direction.EAST); c.facing(cx + side, y + k, cz, c.palette.nth("rig_cross", 0), Direction.NORTH); continue; }
                    if (!gate) { strut(cx + a, y + k, cz + side, Direction.EAST, "rig_brace"); strut(cx - a, y + k, cz + side, Direction.WEST, "rig_brace"); }
                    strut(cx + side, y + k, cz + a, Direction.SOUTH, "rig_brace");
                    strut(cx + side, y + k, cz - a, Direction.NORTH, "rig_brace");
                }
            }
            y += open;
            int inner = s + 1 < stages.length ? stages[s + 1] : 1;
            for (int i = -h; i <= h; i++) for (int j = -h; j <= h; j++) {
                boolean ex = Math.abs(i) == h, ez = Math.abs(j) == h;
                if (ex && ez) c.set(cx + i, y, cz + j, "rig_lattice");
                else if (ex || ez) c.set(cx + i, y, cz + j, steel + (ex ? "_z" : "_x"));
                else if (Math.max(Math.abs(i), Math.abs(j)) >= inner) c.set(cx + i, y, cz + j, "rig_deck");
            }
            y++;
        }
        for (int i = -1; i <= 1; i++) c.set(cx + i, y - 1, cz, "rig_steel_x");
        c.set(cx, y, cz, c.palette.nth("rig_hull", 4));
        c.attach(cx, y + 1, cz, "rig_lamp", Direction.UP);
    }

    /** Two floors of cabins in white paint gone rusty, with a ladder between them. */
    private void quarters(int x0, int z0, int y0) {
        int x1 = x0 + 8, z1 = z0 + 6;
        for (int f = 0; f < 2; f++) {
            int y = y0 + f * 5, inset = f;
            for (int x = x0; x <= x1 - inset; x++) for (int z = z0; z <= z1 - inset; z++) {
                boolean ex = x == x0 || x == x1 - inset, ez = z == z0 || z == z1 - inset;
                for (int k = 1; k <= 4; k++) {
                    if (!ex && !ez) c.air(x, y + k, z);
                    else if (ex && ez) c.set(x, y + k, z, "rig_steel_y");
                    else c.set(x, y + k, z, (k == 2 || k == 3) && (ex ? z - z0 : x - x0) % 3 == 1 ? c.palette.nth("window", 0) : k == 1 ? c.palette.nth("rig_hull", 3) : c.palette.nth("rig_white", 0));
                }
            }
            // Each roof sticks out a little, and the lower one makes a balcony.
            for (int x = x0 - 1; x <= x1 + 1 - inset; x++) for (int z = z0 - 1; z <= z1 + 1 - inset; z++) {
                boolean edge = x == x0 - 1 || x == x1 + 1 - inset || z == z0 - 1 || z == z1 + 1 - inset;
                c.set(x, y + 5, z, edge ? "rig_trim" : "rig_deck");
            }
        }
        // Rail along the front of the balcony.
        for (int x = x0 - 1; x <= x1 + 1; x++) c.facing(x, y0 + 6, z1 + 1, c.palette.nth("rig_rail", 0), Direction.SOUTH);
        int door = x0 + 5;
        for (int y = 1; y <= 2; y++) { c.air(door, y0 + y, z1); c.air(door, y0 + 5 + y, z1 - 1); }
        dress.awning(door - 1, door + 1, y0 + 3, z1 + 1, "tin_roof", 0, Direction.SOUTH);
        c.air(x0 + 2, y0 + 5, z0 + 1);
        for (int y = 1; y <= 5; y++) c.attach(x0 + 2, y0 + y, z0 + 1, "rig_rungs", Direction.SOUTH);
        if (!c.has(x0 + 2, y0 + 5, z0 + 1)) c.facing(x0 + 2, y0 + 5, z0 + 1, c.palette.nth("rig_rungs_wall", 0), Direction.SOUTH);
        store(x1 - 2, y0 + 6, z0 + 1);
        c.attach(x0 + 4, y0 + 4, z0 + 3, "strip", Direction.DOWN);
        c.attach(x0 + 4, y0 + 9, z0 + 3, "strip", Direction.DOWN);
        dress.room(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y0 + 4, z1 - 1, "office", 0.55F, (x, y, z) -> x == door && z > z0 + 2);
        dress.room(x0 + 1, y0 + 6, z0 + 1, x1 - 2, y0 + 9, z1 - 2, "office", 0.6F, (x, y, z) -> x == door && z > z0 + 2);
    }

    /** Standing on the quarters and sticking out past them. */
    private void helipad(int cx, int y, int cz) {
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            double d = Math.hypot(x, z);
            if (d > 6.2) continue;
            boolean mark = Math.abs(x) == 2 && Math.abs(z) <= 2 || z == 0 && Math.abs(x) < 2;
            c.set(cx + x, y, cz + z, d > 5.2 ? "rig_trim" : mark ? "rig_white" : "rig_green");
        }
        for (int x = -4; x <= 4; x++) if (x != 0) strut(cx + x, y - 1, cz + 5, Direction.SOUTH, "rig_strut");
        for (int side = -1; side <= 1; side += 2) c.attach(cx + side * 4, y + 1, cz + 3, "lamp", Direction.UP);
    }

    /** Pedestal crane with a trussed boom out over the side, its hook still hanging. */
    private void crane(int cx, int y0, int cz) {
        for (int y = 1; y <= 6; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (y < 2 || y == 6) c.set(cx + x, y0 + y, cz + z, c.palette.nth("rig_hull", 3));
            else if (Math.abs(x) + Math.abs(z) < 2) c.set(cx + x, y0 + y, cz + z, c.palette.nth("rig_hull", 4));
        }
        for (int x = -1; x <= 1; x++) for (int z = -3; z <= 1; z++) for (int y = 7; y <= 9; y++) {
            boolean glass = y == 8 && (z == 1 || z == 0 && x != 0);
            c.set(cx + x, y0 + y, cz + z, z == -3 ? c.palette.nth("rig_concrete", 0) : glass ? c.palette.nth("window", 0) : c.palette.nth("rig_yellow", 0));
        }
        for (int k = 0; k <= 8; k++) {
            strut(cx, y0 + 7 + k, cz + 2 + k, Direction.SOUTH, "rig_jib_strut");
            strut(cx, y0 + 8 + k, cz + 2 + k, Direction.NORTH, "rig_brace");
            strut(cx, y0 + 9 + k, cz + 2 + k, Direction.SOUTH, "rig_jib_strut");
        }
        for (int y = 16; y <= 18; y++) c.set(cx, y0 + y, cz + 11, "rig_jib_y");
        for (int y = 1; y <= 15; y++) c.set(cx, y0 + y, cz + 11, "rig_chain");
        c.set(cx, y0, cz + 11, "rig_hook");
    }

    /** Covered lifeboat lying along x, wheelhouse towards +x. A grounded one has sunk in to its keel, and its canopy has split open. */
    private void boat(int cx, int y0, int cz, boolean aground) {
        int y = aground ? y0 - 1 : y0;
        BlockState bilge = c.palette.nth("boat_bilge", 0), slope = c.palette.nth("boat_side", 0);
        for (int x = -4; x <= 4; x++) for (int z = -1; z <= 1; z++) {
            boolean tip = Math.abs(x) == 4, side = z != 0;
            if (tip && side) continue;
            // Towards the middle of the boat: every sloped piece has its high side there.
            Direction in = tip || Math.abs(x) == 3 && !side ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
            boolean split = aground && x >= -2 && x <= 0;
            if (tip || side) c.facing(cx + x, y, cz + z, bilge, in);
            else c.set(cx + x, y, cz, "boat_keel");
            if (split && !side) c.air(cx + x, y + 1, cz);
            else c.set(cx + x, y + 1, cz + z, "boat_keel");
            if (tip || split || Math.abs(x) == 3 && side) continue;
            boolean house = x == 1 || x == 2;
            if (house) {
                c.set(cx + x, y + 2, cz + z, side || x == 2 ? "boat_glass" : "boat");
                c.set(cx + x, y + 3, cz + z, "boat_roof");
            } else if (side || Math.abs(x) == 3) c.facing(cx + x, y + 2, cz + z, slope, in);
            else c.set(cx + x, y + 2, cz, "boat");
        }
        if (aground) c.attach(cx - 2, y + 1, cz, "waste", Direction.UP, Direction.EAST);
    }

    /**
     * A container ship aground with a broken back. The way in is the break itself: through the hold to a ladder that climbs
     * the whole deckhouse up to the bridge, or forward into the bow, which has been pushed up out of the sand.
     */
    void ship() {
        for (int x = -28; x <= 28; x++) for (int z = -28; z <= 28; z++) {
            double d = Math.hypot(x, z), depth = Math.sin(x * 0.27 + variant) + Math.sin(z * 0.38 - variant) + Math.sin((x - z) * 0.19) + c.chance(x, 0, z, 402) * 0.35 - 0.5 - Math.abs(z) * 0.05;
            // Not where sand is piled up: the heap takes its blocks from the ground under it.
            if (d <= level && depth > 0 && (z > -7 || x > -3 && x < 6)) c.set(x, 0, z, c.palette.nth("rig_ground", depth > 0.7 ? 0 : 1));
        }
        for (int x = -29; x <= 28; x++) for (int z = -7; z <= 7; z++) for (int y = -5; y <= 13; y++) {
            if (!afloat(x, y, z) || gone(x, y, z)) continue;
            int row = y - lift(x);
            boolean side = !afloat(x, y, z - 1) || !afloat(x, y, z + 1) || !afloat(x - 1, y, z) && x < 0 || !afloat(x + 1, y, z) && x > 0;
            boolean torn = gone(x - 1, y, z) || gone(x + 1, y, z);
            if (row == 7) c.set(x, y, z, side ? c.palette.nth("ship_trim", 0) : torn ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_deck", 0));
            else if (row == 8) { if (side && x > 16) c.set(x, y, z, "ship_hull"); }
            else if (side || !afloat(x, y - 1, z)) plate(x, y, z, row, torn);
            else if (row == 0) c.set(x, y, z, torn ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_deck", 0));
            // Ribs of the hull, seen from inside.
            else if (Math.floorMod(x, 4) == 0 && (!afloat(x, y, z - 2) || !afloat(x, y, z + 2))) c.set(x, y, z, "rig_girder_y");
            else if (row == 6 && Math.floorMod(x, 4) == 0) c.set(x, y, z, "rig_girder_z");
            else c.air(x, y, z);
        }
        // Rail round the open deck, and a fender along the straight part of the side.
        for (int x = -27; x <= 16; x++) for (int side = -1; side <= 1; side += 2) {
            int z = 7;
            while (z > 0 && !afloat(x, 7 + lift(x), z * side)) z--;
            if (gone(x, 7 + lift(x), z * side) || side < 0 && x > -18 && x < -9 || c.chance(x >> 2, 3, side, 403) < 0.15F) continue;
            c.facing(x, 8 + lift(x), z * side, c.palette.nth("rig_rail", 0), side > 0 ? Direction.SOUTH : Direction.NORTH);
            if (x > -20 && x < 9 && !gone(x, 5 + lift(x), 6 * side)) c.set(x, 5 + lift(x), 7 * side, "rig_steel_x");
        }
        // A wall across each end of the hold.
        for (int y = -4; y <= 6; y++) for (int z = -5; z <= 5; z++) if (y != 0) c.set(-23, y, z, c.palette.nth("rig_hull", y < 0 ? 1 : 3));
        for (int y = -4; y <= 9; y++) for (int z = -6; z <= 6; z++) if (afloat(17, y, z) && y != lift(17) && y != 7 + lift(17)) c.set(17, y, z, c.palette.nth("rig_hull", 2));
        for (int y = 1; y <= 2; y++) c.air(17, y + lift(17), 0);

        deckhouse();
        cargo();

        // Rudder and bronze propeller, dug in up to the hub.
        for (int y = -3; y <= 3; y++) for (int x = -29; x <= -28; x++) c.under(x, y, 0, "rig_trim");
        for (int[] at : new int[][] {{1, 0}, {2, 1}, {2, 2}, {1, 1}, {1, -1}, {0, -2}, {2, -2}}) c.under(-27, at[0], at[1], "copper");
        // Anchor, dropped too late to help.
        int hawse = 5 + lift(21);
        for (int y = 1; y <= hawse; y++) c.under(21, y, 7, "rig_chain");
        for (int z = 4; z <= 7; z++) c.under(21, hawse + 1, z, "rig_steel_z");
        for (int z = 6; z <= 8; z++) c.under(21, 1, z, "rig_steel_z");
        c.under(21, 2, 6, "rig_steel_y");
        c.under(21, 2, 8, "rig_steel_y");
        // Foremast with its light.
        for (int y = 8; y <= 14; y++) c.set(20, y + lift(20), 0, "rig_lattice");
        c.set(20, 15 + lift(20), 0, c.palette.nth("rig_hull", 4));
        c.attach(20, 16 + lift(20), 0, "rig_lamp", Direction.UP);

        // Somebody lives in the shelter of the break.
        c.attach(1, 1, 1, "fire", Direction.UP);
        for (int[] at : new int[][] {{1, 3}, {3, 2}, {0, -4}, {2, -5}, {-1, 9}, {5, 9}, {-20, 9}, {9, -10}}) litter(at[0], at[1]);
        rubble(2, -8, 2.4, 2);
        // Sand has piled up against one side, high enough to walk aboard.
        for (int x = -27; x <= 27; x++) for (int z = -24; z <= -4; z++) {
            if (Math.hypot(x, z) > level || x > -4 && x < 6) continue;
            // A long back that the wind has drawn out, steeper on one end, and gone before the level ground ends.
            double along = x + 13 + (z + 7) * 0.35, high = 8.6 * Math.exp(-Math.pow(along / (along < 0 ? 11.0 : 6.5), 2)) + 3.4 * Math.exp(-Math.pow((x - 16) / 7.0, 2));
            double down = Math.max(0, -z - 7), fall = high * Math.pow(Math.max(0, 1 - down / 17), 1.5);
            c.drift(x, z, (int) Math.round(Math.min(fall, (level - Math.hypot(x, z)) * 0.9) + Math.sin(x * 0.5 + z * 0.3) * 0.25));
        }
    }

    /** The bow half rides up by one block in every six. */
    private static int lift(int x) {
        return x > 4 ? (x - 3) / 6 : 0;
    }

    /** Whether the ship, before it broke, filled this place. */
    private static boolean afloat(int x, int y, int z) {
        int row = y - lift(x);
        if (row < -5 || row > (x > 16 ? 8 : 7)) return false;
        double half = 6;
        if (x < -19) {
            double t = (-19 - x) / (row < 2 ? 6.5 : 9.5);
            if (t > 1) return false;
            half = 6 * Math.sqrt(1 - t * t * 0.7);
        } else if (x > 10) {
            // The stem leans forward, so the bow flares out as it rises.
            double t = (x - 10) / (11 + (row + 5) * 0.5);
            if (t > 1) return false;
            half = 6 * (1 - Math.pow(t, 2.2));
        }
        return Math.abs(z) <= half + 0.3 - (row == -5 ? 1.5 : row == -4 ? 0.6 : 0);
    }

    /** The break: ragged, wider at the deck than at the keel. */
    private boolean gone(int x, int y, int z) {
        // Below ground it goes straight down, so that no sand is left hanging over the hold.
        int h = Math.max(y, 1);
        double open = 0.18 * h;
        return x > -2.5 - open + c.chance(0, h >> 1, z >> 1, 405) * 2.4 - 1.2 && x < 4.5 + open + c.chance(1, h >> 1, z >> 1, 406) * 2.4 - 1.2;
    }

    /** Red below the water line, blue above it, and rust running down from the deck. */
    private void plate(int x, int y, int z, int row, boolean torn) {
        double run = c.chance(x, 1, z, 407) < 0.14F ? c.chance(x, 2, z, 408) * 7 : 0;
        if (torn) c.set(x, y, z, c.palette.nth("rig_hull", 1));
        else if (row <= 1) c.set(x, y, z, row < -1 || c.chance(x >> 1, y, z, 409) < 0.2F ? c.palette.nth("rig_hull", 1) : c.palette.nth("rig_trim", 0));
        else if (row == 2) c.set(x, y, z, "rig_white");
        else c.set(x, y, z, 7 - row <= run ? c.palette.nth("rig_hull", row > 5 ? 2 : 1) : c.palette.nth("ship_hull", 0));
    }

    /** Four storeys over the stern, a ladder up the back of all of them, and the bridge with open wings on top. */
    private void deckhouse() {
        int x0 = -23, x1 = -16, w = 5;
        for (int f = 0; f < 4; f++) {
            int y = 7 + f * 4;
            boolean bridge = f == 3;
            for (int x = x0; x <= x1; x++) for (int z = -w; z <= w; z++) for (int k = 1; k <= 3; k++) {
                boolean ex = x == x0 || x == x1, ez = Math.abs(z) == w;
                boolean pane = k == 2 && x != x0 && (bridge ? !(ex && ez) : ez ? Math.floorMod(x, 3) == 0 : ex && z % 2 == 0 && z != 0);
                if (!ex && !ez) c.air(x, y + k, z);
                else if (ex && ez) c.set(x, y + k, z, "rig_steel_y");
                else if (pane) c.set(x, y + k, z, bridge ? "boat_glass" : "window");
                else c.set(x, y + k, z, k == 1 && c.chance(x, y, z, 410) < 0.3F ? c.palette.nth("rig_hull", 3) : c.palette.nth("rig_white", 0));
            }
            // Every floor sticks out a little; the front ones have a rail.
            for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = -w - 1; z <= w + 1; z++) {
                boolean edge = x == x0 - 1 || x == x1 + 1 || Math.abs(z) == w + 1;
                c.set(x, y + 4, z, edge ? "ship_trim" : "rig_deck");
                if (x == x1 + 1 && !bridge && Math.abs(z) <= w) c.facing(x, y + 5, z, c.palette.nth("rig_rail", 0), Direction.EAST);
            }
        }
        // Wings of the bridge, on struts.
        for (int side = -1; side <= 1; side += 2) {
            for (int x = -20; x <= -16; x++) for (int out = 6; out <= 8; out++) {
                c.set(x, 19, side * out, out == 8 || x == -20 || x == -16 ? "ship_trim" : "rig_deck");
                if (out == 8) c.facing(x, 20, side * out, c.palette.nth("rig_rail", 0), side > 0 ? Direction.SOUTH : Direction.NORTH);
                else if (x == -20 || x == -16) c.facing(x, 20, side * out, c.palette.nth("rig_rail", 0), x == -20 ? Direction.WEST : Direction.EAST);
            }
            for (int x = -19; x <= -17; x += 2) for (int k = 0; k < 2; k++) strut(x, 17 + k, side * (6 + k), side > 0 ? Direction.SOUTH : Direction.NORTH, "rig_strut");
            for (int y = 20; y <= 21; y++) c.air(-18, y, side * w);
        }
        for (int y = 8; y <= 9; y++) c.air(x1, y, 0);
        dress.awning(x1 + 1, x1 + 1, 10, 0, "tin_roof", 0, Direction.EAST);

        // One ladder from the bottom of the ship to the bridge.
        for (int y = -4; y <= 19; y++) {
            c.air(-22, y, 3);
            c.facing(-22, y, 3, c.palette.nth("rig_rungs_wall", 0), Direction.EAST);
        }
        // Helm, chart table and what the last watch left.
        for (int z = -3; z <= 3; z++) if (z != 0) c.set(-17, 20, z, c.palette.nth("rig_hull", 4));
        c.set(-18, 20, 0, "helm");
        for (int z = -3; z <= 3; z++) if (z != 0) c.attach(-17, 21, z, "office", Direction.UP, Direction.WEST);
        store(-22, 20, -4);
        store(-17, 12, 4);
        for (int f = 0; f < 4; f++) {
            int y = 7 + f * 4;
            c.attach(-19, y + 3, 0, "strip", Direction.DOWN);
            dress.room(-22, y + 1, -4, -17, y + 3, 4, f == 0 ? "waste" : "office", 0.5F, (x, h, z) -> x < -19 && z > 1 || x > -19 && Math.abs(z) < 2 || h > 19 && x > -20 && x < -16 && Math.abs(z) > 2 && x != -17);
        }

        // Funnel behind it, in the colours of the line.
        for (int y = 8; y <= 25; y++) for (int x = -26; x <= -24; x++) for (int z = -1; z <= 1; z++) {
            if (y > 24 && !(x == -25)) continue;
            if (y == 25) { if (z != 0) c.set(x, y, z, "stack_iron"); continue; }
            c.set(x, y, z, y == 24 ? c.palette.nth("rig_hull", 0) : y == 21 || y == 22 ? c.palette.nth("rig_white", 0) : y > 18 ? c.palette.nth("ship_hull", 0) : y < 11 && c.chance(x, y, z, 414) < 0.5F ? c.palette.nth("rig_hull", 3) : c.palette.nth("rig_white", 0));
        }
        // Radar mast on the roof.
        for (int y = 24; y <= 29; y++) c.set(-19, y, 0, "rig_lattice");
        for (int z = -2; z <= 2; z++) c.set(-19, 27, z, "rig_steel_z");
        c.set(-19, 30, 0, c.palette.nth("rig_hull", 4));
        c.attach(-19, 31, 0, "rig_lamp", Direction.UP);
        for (int side = -1; side <= 1; side += 2) c.attach(-17, 24, side * 3, "roof", Direction.UP);
    }

    /** Boxes: stacked on both decks, stowed in the hold, and thrown clear when the ship broke. */
    private void cargo() {
        for (int row = -1; row <= 1; row++) {
            int aft = 1 + (int) (c.chance(row, 0, 0, 411) * 3), fore = 1 + (int) (c.chance(row, 1, 0, 412) * 2);
            for (int k = 0; k < aft; k++) freight(-10, 8 + k * 4, row * 4, variant + row + k * 2);
            // The middle row forward has gone over the side.
            if (row != 0) for (int k = 0; k < fore; k++) freight(12, 8 + lift(9) + k * 4, row * 4, variant + row * 2 + k);
        }
        freight(-12, 1, -4, variant + 1);
        freight(-17, 1, -4, variant + 2);
        store(-20, 1, -3);
        for (int z = -4; z <= -3; z++) c.under(-21, 1, z, "crate");
        for (int[] at : new int[][] {{-9, 4}, {-10, 4}, {-9, 3}, {-15, 4}}) c.under(at[0], 1, at[1], "crate");
        c.under(-9, 2, 4, "crate");
        store(-6, -4, -2);
        for (int x = -18; x <= -8; x += 5) { c.attach(x, 5, 0, "strip", Direction.DOWN); c.attach(x, -1, 0, "bulb", Direction.DOWN); }
        dress.room(-22, 1, -5, -5, 5, 5, "waste", 0.25F, (x, y, z) -> Math.abs(z) < 2 || x < -19 && z > 1);
        dress.room(-22, -4, -5, -5, -1, 5, "waste", 0.35F, (x, y, z) -> Math.abs(z) < 2 || x < -19 && z > 1);
        // Bosun's store in the bow.
        int floor = lift(20);
        store(20, floor + 1, 0);
        c.attach(19, floor + 5, 0, "bulb", Direction.DOWN);
        dress.room(18, floor + 1, -4, 23, floor + 5, 4, "roof", 0.6F, (x, y, z) -> z == 0 && x < 21);
        dress.room(8, 2, -5, 16, 7, 5, "waste", 0.3F, (x, y, z) -> Math.abs(z) < 2);

        // On the sand: one burst open, one half buried.
        c.origin(4, 1, 13);
        box(variant, 0, 0, true);
        c.origin(0, 0, 0);
        for (int x = 1; x <= 7; x++) for (int z = 12; z <= 14; z++) c.under(x, 0, z, "path");
        freight(-13, -1, 12, variant + 2);
        freight(-11, 3, 12, variant);
    }

    private void freight(int x, int y, int z, int colour) {
        c.origin(x, y, z);
        box(colour, 0, 0, false);
        c.origin(0, 0, 0);
    }

    /** A dead pylon. Four legs wide enough to drive through, three pairs of arms, and wires that no longer lead anywhere. */
    void pylon() {
        int state = (int) (c.chance(0, 0, 0, 423) * 4);
        boolean snapped = state == 1;
        for (int x = -4; x <= 4; x += 8) for (int z = -4; z <= 4; z += 8) {
            c.feet.add(new BlockPos(x, 0, z));
        }
        int y = 1;
        for (int h : new int[] {4, 3, 2, 2}) y = stage(y, h);
        int top = snapped ? y + 3 : y + 13;
        for (int k = y; k <= top; k++) {
            boolean arm = (k - y) % 4 == 1;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                boolean ex = x != 0, ez = z != 0;
                if (!ex && !ez || snapped && k > y && c.chance(x, k, z, 420) < (k - y) * 0.22F) continue;
                if (ex && ez) c.set(x, k, z, "rig_steel_y");
                else if (arm || k == top) c.set(x, k, z, ez ? "rig_steel_x" : "rig_steel_z");
                else c.facing(x, k, z, c.palette.nth("rig_cross", 0), ez ? Direction.EAST : Direction.NORTH);
            }
        }
        if (!snapped) {
            c.set(0, top, 0, c.palette.nth("rig_hull", 4));
            for (int k = 1; k <= 3; k++) c.set(0, top + k, 0, "rig_lattice");
            c.attach(0, top + 4, 0, "rig_lamp", Direction.UP);
        }
        int[] reach = {6, 8, 5};
        for (int a = 0; a < (snapped ? 1 : 3); a++) for (int side = -1; side <= 1; side += 2) {
            boolean gone = state == 2 && (a == 1 ? side > 0 : a == 2 && side < 0) || snapped && side < 0;
            arm(y + 1 + a * 4, reach[a], side, gone);
        }
        if (snapped) wreck(-6, 6);
    }

    /** One storey of a square lattice tower: legs, a big cross on every side and a ring on top. Returns the first free row. */
    private int stage(int y, int h) {
        int open = 2 * h - 1;
        for (int k = 0; k < open; k++) {
            for (int i = -h; i <= h; i += 2 * h) for (int j = -h; j <= h; j += 2 * h) if (!c.has(i, y + k, j)) c.set(i, y + k, j, "rig_steel_y");
            int a = k + 1 - h;
            for (int side = -h; side <= h; side += 2 * h) {
                if (a == 0) {
                    c.facing(0, y + k, side, c.palette.nth("rig_cross", 0), Direction.EAST);
                    c.facing(side, y + k, 0, c.palette.nth("rig_cross", 0), Direction.NORTH);
                    continue;
                }
                strut(a, y + k, side, Direction.EAST, "rig_brace");
                strut(-a, y + k, side, Direction.WEST, "rig_brace");
                strut(side, y + k, a, Direction.SOUTH, "rig_brace");
                strut(side, y + k, -a, Direction.NORTH, "rig_brace");
            }
        }
        for (int i = -h; i <= h; i++) for (int side = -h; side <= h; side += 2 * h) {
            c.set(i, y + open, side, "rig_steel_x");
            if (Math.abs(i) < h) c.set(side, y + open, i, "rig_steel_z");
        }
        return y + open + 1;
    }

    private void arm(int y, int reach, int side, boolean gone) {
        int end = gone ? 2 : reach;
        for (int x = 2; x <= end; x++) {
            c.set(side * x, y, 0, "rig_steel_x");
            if (x <= reach / 2 && !gone) for (int z = -1; z <= 1; z += 2) c.set(side * x, y, z, "rig_steel_x");
        }
        if (gone) return;
        // A tie from the shaft down to the arm.
        strut(side * 2, y + 1, 0, side > 0 ? Direction.WEST : Direction.EAST, "rig_brace");
        for (int k = 1; k <= 2; k++) c.set(side * reach, y - k, 0, "insulator_y");
        int slack = (int) (c.chance(side, y, 0, 421) * 9) - 1;
        // Not through a longer arm below.
        for (int k = 0; k < slack && !c.has(side * reach, y - 4 - k, 0); k++) c.set(side * reach, y - 3 - k, 0, "wire_y");
    }

    /** The missing top, where it came down. */
    private void wreck(int x0, int z0) {
        c.lay(rest(x0 + 5, z0 + 1, 4, 1, 1));
        for (int x = 0; x <= 10; x++) for (int k = 0; k <= 2; k++) for (int j = 0; j <= 2; j++) {
            if (Math.hypot(x0 + x, z0 + j) > level || x > 7 && c.chance(x, k, j, 422) < 0.5F) continue;
            boolean ek = k != 1, ej = j != 1;
            if (ek && ej) c.set(x0 + x, 1 + k, z0 + j, "rig_girder_x");
            else if (x % 4 == 0) c.set(x0 + x, 1 + k, z0 + j, ej ? "rig_girder_y" : "rig_girder_z");
        }
        for (int k = 4; k <= 6; k++) c.set(x0 + 4, k, z0 + 1, "rig_girder_y");
        c.set(x0 + 4, 7, z0 + 1, "insulator_y");
        store(x0 + 1, 2, z0 + 1);
        c.lay(null);
        c.settle();
    }

    /** A switchyard: the line comes in over two gantries, down to the transformers, and somebody used to mind it from the hut. */
    void substation() {
        int w = 13, d = 10;
        for (int x = -w; x <= w; x++) for (int z = -d; z <= d; z++) {
            boolean kerb = Math.abs(x) == w || Math.abs(z) == d, walk = x >= 8 && x <= 10 && z > -4 || z == 5 && x < 8 && x > -11;
            c.set(x, 0, z, kerb || walk ? "rig_concrete" : c.chance(x >> 1, 0, z >> 1, 430) < 0.2F ? "rig_ground_edge" : "path");
        }
        yardFence(w, d);
        int[] phases = {-9, -7, -5, -1, 1, 3};
        gantry(-6);
        gantry(3);
        for (int x : phases) {
            // The bar each phase runs along, hung from both gantries and propped in the middle. Some have come down.
            boolean down = c.chance(x, 0, 0, 431) < 0.35F;
            for (int z = -6; z <= 3; z++) if (!down || z < -3) c.set(x, 8, z, "rig_pipe_z");
            for (int z = -6; z <= 3; z += 9) if (!down || z < 0) for (int y = 9; y <= 10; y++) c.set(x, y, z, "insulator_y");
            if (down) for (int y = 5; y <= 7; y++) c.set(x, y, -4, "wire_y");
            c.set(x, 1, -1, "rig_concrete");
            c.set(x, 2, -1, "rig_steel_y");
            for (int y = 3; y <= (down ? 5 : 7); y++) c.set(x, y, -1, "insulator_y");
        }
        for (int x = -10; x <= 4; x++) if (x < -4 || x > -2) c.set(x, 2, -1, "rig_steel_x");
        transformer(-7, 8, true);
        transformer(1, 8, false);
        hut();
        c.set(-11, 1, -8, "crate");
        c.set(-10, 1, -8, "crate");
        c.set(-11, 2, -8, "crate");
        store(-9, 1, -8);
        for (int[] at : new int[][] {{6, 1}, {-11, 2}, {11, 5}, {7, 8}, {-3, -8}, {1, -8}, {2, 13}, {-6, 13}}) litter(at[0], at[1]);
        // Sand has come over one side of the fence.
        for (int x = -17; x <= -10; x++) for (int z = -12; z <= 12; z++) {
            if (Math.hypot(x, z) > level) continue;
            double high = 2.6 * Math.exp(-Math.pow((z + 1) / 6.0, 2)) - Math.abs(x + w) * 0.6;
            c.drift(x, z, (int) Math.round(high + Math.sin(z * 0.8) * 0.3));
        }
    }

    private void yardFence(int w, int d) {
        for (int x = -w; x <= w; x++) for (int z = -d; z <= d; z++) {
            boolean ex = Math.abs(x) == w, ez = Math.abs(z) == d;
            if (!ex && !ez || z == d && x >= 8 && x <= 10) continue;
            boolean post = ex && ez || ez && (x + w) % 4 == 0 || ex && (z + d) % 4 == 0 || z == d && (x == 7 || x == 11);
            // Two places where it has been pushed over.
            boolean torn = z == -d && x > -4 && x < 1 || x == -w && z > -4 && z < 1;
            if (post) for (int y = 1; y <= 3; y++) c.set(x, y, z, "rig_steel_y");
            else if (!torn) for (int y = 1; y <= 3; y++) if (y < 3 || c.chance(x, y, z, 432) > 0.15F) c.set(x, y, z, "fence");
        }
        for (int x = 7; x <= 11; x++) c.set(x, 4, d, "rig_steel_x");
        c.attach(7, 2, d + 1, "sign", Direction.SOUTH);
        c.attach(11, 2, d + 1, "sign", Direction.SOUTH);
        c.attach(-1, 2, d + 1, "sign", Direction.SOUTH);
        for (int x = 7; x <= 11; x += 4) c.attach(x, 5, d, "rig_lamp", Direction.UP);
    }

    /** Three columns carrying a trussed beam. */
    private void gantry(int z) {
        for (int x = -11; x <= 5; x += 8) {
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) c.set(x + i, 1, z + j, "rig_concrete");
            for (int y = 2; y <= 10; y++) c.set(x, y, z, "rig_steel_y");
            for (int side = -1; side <= 1; side += 2) if (x + side > -12 && x + side < 6) strut(x + side, 10, z, side > 0 ? Direction.EAST : Direction.WEST, "rig_strut");
            for (int y = 14; y <= (x == -3 ? 18 : 16); y++) c.set(x, y, z, "rig_lattice");
        }
        c.attach(-3, 19, z, "rig_lamp", Direction.UP);
        for (int x = -11; x <= 5; x++) {
            c.set(x, 11, z, "rig_steel_x");
            c.set(x, 13, z, "rig_steel_x");
            if (Math.floorMod(x + 11, 8) == 0) c.set(x, 12, z, "rig_steel_y");
            else strut(x, 12, z, Math.floorMod(x, 2) == 0 ? Direction.EAST : Direction.WEST, "rig_brace");
        }
    }

    /** Steel tank with cooling fins, three bushings and an oil drum lying on top. The burnt one has emptied itself over the yard. */
    private void transformer(int cx, int cz, boolean burnt) {
        for (int x = -3; x <= 3; x++) for (int z = -1; z <= 1; z++) {
            c.set(cx + x, 0, cz + z, "rig_concrete");
            if (Math.abs(x) == 3) { if (z != 0) for (int y = 1; y <= 3; y++) c.set(cx + x, y, cz + z, burnt ? "rig_girder_y" : "rig_steel_y"); continue; }
            for (int y = 1; y <= 4; y++) {
                boolean hole = burnt && z == -1 && x > -2 && x < 1 && (y == 2 || y == 3);
                if (hole) c.air(cx + x, y, cz + z);
                else c.set(cx + x, y, cz + z, burnt ? c.palette.nth("rig_hull", c.chance(x, y, z, 433) < 0.6F ? 0 : 1) : y == 1 ? c.palette.nth("rig_hull", 2) : c.palette.nth("rig_green", 0));
            }
        }
        for (int x = -2; x <= 2; x += 2) for (int y = 5; y <= (burnt && x == 0 ? 5 : 7); y++) c.set(cx + x, y, cz - 1, "insulator_y");
        for (int x = -2; x <= 2; x += 4) c.set(cx + x, 5, cz + 1, "rig_steel_y");
        for (int x = -2; x <= 2; x++) c.set(cx + x, 6, cz + 1, "rig_pipe_x");
        if (burnt) pool(cx - 1, cz - 4, 1.7);
        else c.attach(cx, 2, cz - 2, "sign", Direction.NORTH);
    }

    private void hut() {
        int x0 = 6, x1 = 12, z0 = -9, z1 = -4;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            c.set(x, 0, z, ex || ez ? "rig_concrete" : "rig_deck");
            for (int y = 1; y <= 4; y++) {
                boolean pane = y > 1 && y < 4 && (z == z1 && (x == 7 || x == 11) || x == x1 && (z == -7 || z == -6));
                if (!ex && !ez) c.air(x, y, z);
                else if (ex && ez) c.set(x, y, z, "rig_steel_y");
                else c.set(x, y, z, pane ? "window" : y == 4 ? "rig_white" : "rig_concrete");
            }
        }
        for (int y = 1; y <= 2; y++) c.air(9, y, z1);
        for (int x = x0 - 1; x <= x1; x++) for (int z = z0; z <= z1 + 1; z++) c.set(x, 5, z, x == x0 - 1 || z == z1 + 1 ? "rig_trim" : "rig_white");
        // Up to the roof on the outside.
        c.air(5, 5, -7);
        for (int y = 1; y <= 5; y++) c.facing(5, y, -7, c.palette.nth("rig_rungs_wall", 0), Direction.WEST);
        c.attach(9, 3, z1 + 1, "lamp", Direction.SOUTH);
        c.attach(10, 2, z1 + 1, "sign", Direction.SOUTH);
        // Switchboard along the back wall.
        for (int x = 8; x <= 11; x++) c.set(x, 1, -8, c.palette.nth("rig_hull", 4));
        for (int x = 8; x <= 11; x++) c.attach(x, 2, -8, "office", Direction.UP, Direction.SOUTH);
        store(7, 1, -8);
        c.attach(9, 4, -6, "strip", Direction.DOWN);
        dress.room(7, 1, -8, 11, 4, -5, "office", 0.6F, (x, y, z) -> x == 9 || y == 1 && z == -6);
        store(11, 6, -8);
        c.set(8, 6, -8, c.palette.nth("rig_hull", 4));
        for (int y = 7; y <= 10; y++) c.set(8, y, -8, "rig_lattice");
        c.attach(8, 11, -8, "beacon", Direction.UP);
    }

    /** Something daft and big to make people stop: a cactus in a hat, a doughnut, or the bones of a sand whale. */
    private void attraction(int cx, int cz, int which) {
        if (which == 0) {
            String[] cactus = {"..hhh..", "..bbb..", "hhhhhhh", "..ccc..", "..oco..", "c.ccc.c", "c.ccc.c", "ccccccc", "..ccc..", "..ccc.."};
            for (int row = 0; row < cactus.length; row++) for (int i = 0; i < 7; i++) {
                char part = cactus[row].charAt(i);
                if (part == '.') continue;
                boolean trunk = i >= 2 && i <= 4;
                int deep = part == 'h' && row == 2 ? 2 : trunk ? 1 : 0;
                for (int z = -deep; z <= deep; z++) {
                    if (deep == 2 && Math.abs(z) == 2 && Math.abs(i - 3) > 2) continue;
                    c.set(cx + i - 3, cactus.length - row, cz + z, part == 'h' ? "hat" : part == 'b' ? "hat_band" : part == 'o' && z == 1 ? "eye" : "cactus_skin");
                }
            }
            c.attach(cx, 5, cz + 2, "sign", Direction.SOUTH);
        } else if (which == 1) {
            for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) {
                double d = Math.hypot(x, y);
                if (d < 1.6 || d > 4.3) continue;
                boolean icing = d > 1.9 && d < 3.6 + c.chance(x, y, 0, 251) * 0.8;
                c.set(cx + x, 6 + y, cz, "dough");
                if (d < 3.9) c.set(cx + x, 6 + y, cz - 1, "dough");
                if (icing) c.set(cx + x, 6 + y, cz + 1, c.chance(x, y, 1, 252) < 0.22F ? "sprinkle" : "icing");
            }
            for (int x = -2; x <= 2; x++) for (int z = -1; z <= 1; z++) c.set(cx + x, 1, cz + z, "concrete");
        } else {
            // Backbone arching down into a tail, with ribs that bow out and curl back in.
            int[] back = {1, 1, 2, 3, 4, 5, 5, 5, 5, 5, 4};
            for (int i = 0; i < back.length; i++) {
                int x = cx - 7 + i;
                c.set(x, back[i], cz, "bone_long");
                if (i < 3 || i > 9 || i % 2 == 0) continue;
                for (int side = -1; side <= 1; side += 2) {
                    c.set(x, back[i], cz + side, "bone_side");
                    // One rib has broken off short.
                    int low = i == 5 && side > 0 ? back[i] - 1 : 2;
                    for (int y = back[i]; y >= low; y--) c.set(x, y, cz + side * (y == back[i] ? 2 : 3), "bone_up");
                    if (low == 2) for (int y = 1; y >= 0; y--) c.set(x, y, cz + side * 2, "bone_up");
                }
            }
            c.set(cx - 7, 2, cz - 1, "bone_side");
            c.set(cx - 7, 2, cz + 1, "bone_side");
            // Skull with an open jaw.
            for (int x = 4; x <= 8; x++) for (int z = -1; z <= 1; z++) {
                c.set(cx + x, 1, cz + z, x == 4 || x < 8 || z == 0 ? "bone_long" : "path");
                if (x == 4) c.set(cx + x, 2, cz + z, "bone_up");
                c.set(cx + x, 3, cz + z, "bone_long");
                if (x < 7) c.set(cx + x, 4, cz + z, x == 5 && z != 0 ? "eye" : "bone_long");
                if (x == 5 && z == 0) c.set(cx + x, 5, cz, "bone_long");
            }
            c.attach(cx - 2, 1, cz, "waste", Direction.UP);
        }
    }

    /** Awning, fire, seats and a trader, on any floor at {@code y - 1}. Takes 8 by 5 blocks from the given corner. */
    private void camp(int x0, int y, int z0) {
        for (int x = 0; x <= 3; x += 3) for (int z = 0; z <= 3; z += 3) for (int up = 0; up <= 1; up++) c.set(x0 + x, y + up, z0 + z, "pole");
        for (int x = 0; x <= 3; x++) for (int z = 0; z <= 3; z++) c.set(x0 + x, y + 2, z0 + z, "awning");
        store(x0 + 1, y, z0);
        c.set(x0 + 2, y, z0, "crate");
        c.attach(x0 + 6, y, z0 + 2, "fire", Direction.UP);
        for (int x = 0; x <= 3; x++) { dress.awning(x0 + x, x0 + x, y + 2, z0 + 4, "burlap_awning", 0, Direction.SOUTH); dress.awning(x0 + x, x0 + x, y + 2, z0 - 1, "burlap_awning", 0, Direction.NORTH); }
        c.attach(x0 + 2, y + 1, z0, "goods", Direction.UP);
        c.attach(x0 + 1, y, z0 + 1, "rug", Direction.UP);
        c.attach(x0, y, z0 + 1, "waste", Direction.UP, Direction.EAST);
        c.attach(x0, y, z0 + 2, "waste", Direction.UP, Direction.EAST);
        c.attach(x0 + 3, y, z0 + 1, "waste", Direction.UP, Direction.WEST);
        c.attach(x0 + 7, y, z0 + 3, "kitchen", Direction.UP, Direction.WEST);
        c.attach(x0 + 7, y, z0 + 1, "kitchen", Direction.UP, Direction.WEST);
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
        // Junk against the inside of the ring, wire along the top of it, and a counter for the trader.
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double d = Math.hypot(x, z);
            if (d > 6.6 && d <= 7.7 && !(Math.abs(x) <= 2 && z > 0) && c.chance(x, 1, z, 242) < 0.4F) c.attach(x, 1, z, "waste", Direction.UP, Direction.getApproximateNearest(-x, 0, -z));
        }
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) if (c.has(x, 2, z) && !c.has(x, 3, z) && Math.hypot(x, z) > 7.9 && c.chance(x >> 1, 3, z >> 1, 243) < 0.5F) c.attach(x, 3, z, "wire", Direction.UP);
        for (int x = -2; x <= 2; x += 4) c.attach(x, 3, 9, "sign", Direction.SOUTH);
        bank(Math.PI, 9.5, 3, 2);
    }

    /** Something dropped on open ground. */
    private void litter(int x, int z) {
        if (c.has(x, 1, z) || c.has(x, 2, z)) return;
        c.under(x, 0, z, "path");
        c.attach(x, 1, z, "waste", Direction.UP, Direction.from2DDataValue((int) (c.hash(x, 0, z, 244) & 3)));
    }

    private void lip(int x, int y, int z, Direction out) {
        if (!c.has(x, y, z)) c.facing(x, y, z, c.palette.nth("lip", 0), out);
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
