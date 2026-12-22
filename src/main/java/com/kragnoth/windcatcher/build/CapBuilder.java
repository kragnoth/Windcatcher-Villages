package com.kragnoth.windcatcher.build;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Low mushroom caps over sunken, muddy bowls. See docs/DESIGN_RULES.md section 7b. */
final class CapBuilder {
    private static final int RIM = 2;
    private final Canvas c;
    private final RandomSource random;
    private final int variant;

    CapBuilder(Canvas canvas, RandomSource random, int variant) {
        this.c = canvas;
        this.random = random;
        this.variant = variant;
    }

    void house() {
        int r = 5 + random.nextInt(3);
        bowl(r);
        cap(0, 0, r, RIM, Math.round(r * (0.65F + random.nextFloat() * 0.15F)), true);
        stem(0, 0, -3, r);
        home(r, false);
        companions(r, 1 + random.nextInt(2));
    }

    void great() {
        int r = 9;
        bowl(r);
        cap(0, 0, r, RIM, 8, true);
        stem(0, 0, -3, r);
        home(r, true);
        companions(r, 2);
    }

    /** The meeting place: a glowing pond under one tall lamp-cap. */
    void pond() {
        int r = 6;
        for (int x = -r - 1; x <= r + 1; x++) {
            for (int z = -r - 1; z <= r + 1; z++) {
                double d = Math.sqrt(x * x + z * z) + c.chance(x, 0, z, 3) * 0.8;
                if (d > r + 1) continue;
                c.air(x, 1, z);
                if (d > r) {
                    c.set(x, 0, z, "bowl_rim");
                    continue;
                }
                int depth = d < r - 2.5 ? 2 : 1;
                for (int y = 0; y > -depth; y--) c.set(x, y, z, Blocks.WATER.defaultBlockState());
                c.set(x, -depth, z, "bowl_floor");
                c.set(x, -depth - 1, z, "bowl_floor");
                float roll = c.chance(x, 1, z, 4);
                if (roll < 0.14F) c.set(x, 1, z, Blocks.LILY_PAD.defaultBlockState());
                if (roll > 0.93F) c.set(x, -depth, z, "glow");
            }
        }
        // Solid sides, so the pond never drains into lower ground.
        for (int x = -r - 2; x <= r + 2; x++) {
            for (int z = -r - 2; z <= r + 2; z++) {
                for (int y = 0; y >= -2; y--) {
                    if (x * x + z * z <= (r + 2) * (r + 2)) c.under(x, y, z, "bowl_wall");
                }
            }
        }
        int top = 9 + random.nextInt(3);
        cap(0, 0, 5, top, 4, false);
        for (int y = -2; y <= top + 2; y++) c.set(0, y, 0, "stem");
        for (int[] o : new int[][] {{3, 0}, {-3, 1}, {0, -3}}) {
            int len = 2 + random.nextInt(3);
            hang(o[0], capUnderside(o[0], o[1], 5, top, 4), o[1], len);
        }
    }

    private void bowl(int r) {
        int out = r + 1;
        for (int x = -out; x <= out; x++) {
            for (int z = -out; z <= out; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > out + 0.4) continue;
                int depth = d > r - 1.5 ? 1 : d > r - 3 ? 2 : 3;
                for (int y = -depth + 1; y <= RIM; y++) c.air(x, y, z);
                String role = depth == 1 ? "bowl_rim" : depth == 2 ? "bowl_wall" : "bowl_floor";
                c.set(x, -depth, z, role);
                c.set(x, -depth - 1, z, "bowl_wall");
                c.set(x, -depth - 2, z, "bowl_wall");
                if (depth < 3 && c.chance(x, 1, z, 21) < 0.16F) c.set(x, -depth + 1, z, "plant");
            }
        }
        // A small pool on the front side of the stem, fully enclosed by the bowl floor.
        for (int x = -1; x <= 1; x++) {
            c.set(x, -3, 1, Blocks.WATER.defaultBlockState());
        }
        c.set(1, -2, 1, Blocks.LILY_PAD.defaultBlockState());
    }

    private static double dome(double dx, double dz, int r, int h) {
        double d = (dx * dx + dz * dz) / ((r + 0.5) * (r + 0.5));
        return d >= 1 ? -1 : h * Math.sqrt(1 - d);
    }

    private static boolean solid(int x, int y, int z, int r, int h) {
        return y >= 0 && y <= dome(x, z, r, h);
    }

    /** Height of the free cell just below the cap's inner surface at this column. */
    private static int capUnderside(int x, int z, int r, int rim, int h) {
        int y = 0;
        while (solid(x, y, z, r, h) && !shell(x, y, z, r, h)) y++;
        return rim + y - 1;
    }

    private static boolean shell(int x, int y, int z, int r, int h) {
        return solid(x, y, z, r, h)
            && !(solid(x + 1, y, z, r, h) && solid(x - 1, y, z, r, h) && solid(x, y, z + 1, r, h) && solid(x, y, z - 1, r, h)
                && solid(x, y + 1, z, r, h));
    }

    private void cap(int cx, int cz, int r, int rim, int h, boolean hollow) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int y = 0; y <= h; y++) {
                    if (!solid(x, y, z, r, h)) continue;
                    int wx = cx + x, wy = rim + y, wz = cz + z;
                    if (shell(x, y, z, r, h)) {
                        boolean lit = y == 0 && c.chance(wx, wy, wz, 31) < 0.13F;
                        if (!c.has(wx, wy, wz)) c.set(wx, wy, wz, lit ? "glow" : spot(wx, wy, wz) ? "cap_spot" : "cap");
                    } else if (hollow) {
                        c.air(wx, wy, wz);
                    }
                }
            }
        }
    }

    /** One 1x1 or 2x2 spot per 4-block cell, kept off the cell edges so spots never touch. */
    private boolean spot(int x, int y, int z) {
        int gx = Math.floorDiv(x, 4), gy = Math.floorDiv(y, 4), gz = Math.floorDiv(z, 4);
        long h = c.hash(gx, gy, gz, 41);
        if (Canvas.unit(h) > 0.75F) return false;
        int size = (h & 3) == 0 ? 1 : 2;
        int sx = (int) (h >> 3 & 1), sy = (int) (h >> 4 & 1), sz = (int) (h >> 5 & 1);
        int lx = Math.floorMod(x, 4) - sx, ly = Math.floorMod(y, 4) - sy, lz = Math.floorMod(z, 4) - sz;
        return lx >= 0 && lx < size && ly >= 0 && ly < size && lz >= 0 && lz < size;
    }

    private void stem(int x, int z, int from, int r) {
        int top = from;
        while (top < 40 && !c.has(x, top + 1, z)) {
            top++;
            c.set(x, top, z, "stem");
        }
        c.set(x, from, z, "stem");
        if (r > 6) {
            c.set(x - 1, from + 1, z, "stem");
            c.set(x, from + 1, z - 1, "stem");
        }
    }

    /** Someone lives here: a cooking corner, storage and light. The great cap also gets a loft. */
    private void home(int r, boolean loft) {
        int fx = -(r - 3), fz = -1;
        BlockState fire = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, Direction.SOUTH);
        int floor = floorAt(fx, fz, r);
        c.set(fx, floor + 1, fz, fire);
        // Smoke gap: open every cap block above the fire.
        for (int y = RIM; y <= RIM + 12; y++) {
            if (c.has(fx, y, fz)) c.air(fx, y, fz);
        }
        int bx = r - 3;
        c.loot(bx, floorAt(bx, -1, r) + 1, -1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        c.set(bx, floorAt(bx, 0, r) + 1, 0, c.palette.nth("workstation", variant));
        c.set(0, floorAt(0, -(r - 2), r) + 1, -(r - 2), "seat");
        c.air(0, floorAt(0, 3, r) + 1, 3);
        c.resident(0, floorAt(0, 3, r) + 1, 3);
        if (loft) {
            int y = RIM + 2;
            for (int x = 1; x <= r - 3; x++) {
                for (int z = -4; z <= 2; z++) {
                    if (!c.has(x, y, z) && !(x == 1 && z == 0)) c.set(x, y, z, "floor_wood");
                }
            }
            for (int ly = -2; ly <= y; ly++) {
                c.set(1, ly, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            }
            c.loot(4, y + 1, -3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            c.set(3, y + 1, -3, "seat");
            c.set(4, y + 1, 1, Blocks.LANTERN.defaultBlockState());
        } else {
            int y = RIM;
            while (y < 30 && !c.has(1, y + 1, -2)) y++;
            hang(1, y, -2, 1);
        }
    }

    private static int floorAt(int x, int z, int r) {
        double d = Math.sqrt(x * x + z * z);
        return -(d > r - 1.5 ? 1 : d > r - 3 ? 2 : 3);
    }

    /** Chains ending in a lantern, below the block above (x, top, z). */
    private void hang(int x, int top, int z, int chains) {
        for (int i = 0; i < chains; i++) c.set(x, top - i, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, top - chains, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Smaller, taller caps leaning in over the main one, never in front of it. */
    private void companions(int r, int count) {
        double angle = Math.PI * (1.15 + random.nextDouble() * 0.2);
        for (int i = 0; i < count; i++) {
            int size = 2 + random.nextInt(2);
            int x = (int) Math.round(Math.cos(angle) * (r + 1.6));
            int z = (int) Math.round(Math.sin(angle) * (r + 1.6));
            int rim = 6 + random.nextInt(3) + i * 2;
            cap(x, z, size, rim, 2, false);
            // Up through the hollow of the cap to its roof, or a wide cap would hang in the air.
            for (int y = -2; y < rim || y < rim + 2 && !c.has(x, y, z); y++) c.set(x, y, z, "stem");
            angle += Math.PI * (0.3 + random.nextDouble() * 0.15);
        }
    }
}
