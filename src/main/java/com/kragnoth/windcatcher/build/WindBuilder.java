package com.kragnoth.windcatcher.build;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Clay towers with slotted wind vents, and the stepwell they gather around. See docs/DESIGN_RULES.md section 2. */
final class WindBuilder {
    private final Canvas c;
    private final RandomSource random;
    private final int variant;
    /** The village-wide wind direction, already turned into this building's local space. */
    private final Direction wind;

    WindBuilder(Canvas canvas, RandomSource random, int variant, Direction wind) {
        this.c = canvas;
        this.random = random;
        this.variant = variant;
        this.wind = wind;
    }

    void tower() {
        int r = 3 + random.nextInt(3);
        int w = r * 2 + 1;
        int height = Math.round(w * (1.4F + random.nextFloat() * 0.5F));
        shaft(r, Math.min(height, 20), 3, 3 + random.nextInt(3));
        front(r, false);
        room(r);
        yard(r);
    }

    void hut() {
        int r = 2 + random.nextInt(2);
        int height = Math.max(4, Math.round((r * 2 + 1) * (0.7F + random.nextFloat() * 0.3F)));
        shaft(r, height, r - 1, 2);
        front(r, true);
        room(r);
        yard(r);
    }

    /** Two joined shafts with a bridge. */
    void landmark() {
        int tall = 20 + random.nextInt(4);
        int low = tall - 6;
        int bridge = 9;
        c.origin(6, 0, 0);
        shaft(4, low, 3, 4);
        front(4, false);
        room(4);
        c.origin(-6, 0, 0);
        shaft(5, tall, 3, 5);
        front(5, false);
        room(5);
        c.origin(0, 0, 0);

        // Loft floors at bridge height, each reached by a ladder on the back wall.
        loft(-6, 5, bridge);
        loft(6, 4, bridge);
        for (int x = -2; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                c.set(x, bridge, z, "wall");
                boolean side = Math.abs(z) == 2;
                for (int y = 1; y <= 3; y++) {
                    if (side && y == 1) c.set(x, bridge + y, z, "wall");
                    else if (side && (x == 0 || x == 1) && y < 3) c.air(x, bridge + y, z);
                    else if (side) c.set(x, bridge + y, z, "trim_wall");
                    else c.air(x, bridge + y, z);
                }
                c.set(x, bridge + 4, z, c.palette.nth("band", variant));
            }
        }
        for (int y = 1; y <= 2; y++) {
            for (int x = -4; x <= -1; x++) c.air(x, bridge + y, 0);
            for (int x = 2; x <= 4; x++) c.air(x, bridge + y, 0);
        }
        yard(5);
    }

    private void loft(int cx, int r, int y) {
        c.origin(cx, 0, 0);
        int cut = cut(r);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (inside(x, z, r - 1, cut) && !(x == 0 && z == 1 - r)) c.set(x, y, z, "floor_wood");
            }
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int i = 1; i <= y; i++) c.set(0, i, 1 - r, ladder);
        c.set(r - 2, y + 1, 0 - 1, Blocks.LANTERN.defaultBlockState());
        c.origin(0, 0, 0);
    }

    private static int cut(int r) {
        return r <= 2 ? 1 : r - 2;
    }

    private static boolean inside(int x, int z, int r, int cut) {
        return Math.abs(x) <= r && Math.abs(z) <= r && Math.abs(x) + Math.abs(z) <= 2 * r - cut;
    }

    private static boolean edge(int x, int z, int r, int cut) {
        return inside(x, z, r, cut)
            && !(inside(x + 1, z, r, cut) && inside(x - 1, z, r, cut) && inside(x, z + 1, r, cut) && inside(x, z - 1, r, cut));
    }

    private void shaft(int r, int height, int shoulder, int vent) {
        int cut = cut(r);
        int bandAt = Math.round(height * (0.45F + random.nextFloat() * 0.2F));
        int bandTall = height > 9 ? 2 : 1;
        int phase = random.nextInt(3);
        BlockState band = c.palette.nth("band", variant);

        for (int x = -r - 1; x <= r + 1; x++) {
            for (int z = -r - 1; z <= r + 1; z++) {
                boolean in = inside(x, z, r, cut);
                boolean wall = edge(x, z, r, cut);
                boolean rib = !in && rib(x, z, r, cut, phase);
                if (!in && !rib) continue;
                c.set(x, 0, z, in && !wall ? "floor" : "base");
                int top = rib ? height - 1 - (int) Math.floorMod(c.hash(x, 0, z, 11), 4L) : height;
                for (int y = 1; y <= top; y++) {
                    if (in && !wall) c.air(x, y, z);
                    else if (y >= bandAt && y < bandAt + bandTall) c.set(x, y, z, band);
                    else wall(x, y, z, y > height - 3);
                }
            }
        }
        // Shoulder: one block in per layer.
        int y = height;
        int size = r;
        for (int k = 0; k < shoulder && size > 1; k++) {
            y++;
            int ringCut = cut(size);
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) {
                    if (!inside(x, z, size, ringCut)) continue;
                    boolean open = inside(x, z, size - 1, cut(size - 1)) && !edge(x, z, size - 1, cut(size - 1));
                    if (open) c.air(x, y, z);
                    else c.set(x, y, z, "crown");
                }
            }
            size--;
        }
        size = Math.max(1, size);
        windcatcher(size, y, vent, band);
    }

    /** Corner posts, slats on the two sides facing the wind, solid sides, and a wide flat cap. */
    private void windcatcher(int size, int from, int vent, BlockState band) {
        for (int y = from + 1; y <= from + vent; y++) {
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) {
                    boolean onX = Math.abs(x) == size, onZ = Math.abs(z) == size;
                    if (!onX && !onZ) {
                        c.air(x, y, z);
                    } else if (onX && onZ) {
                        c.set(x, y, z, "crown");
                    } else {
                        boolean windward = wind.getAxis() == Direction.Axis.X ? onX : onZ;
                        int along = onX ? z : x;
                        boolean slot = windward && y > from + 1 && (along + size) % 2 == 1;
                        if (slot) c.air(x, y, z);
                        else c.set(x, y, z, "wall");
                    }
                }
            }
        }
        int cap = from + vent + 1;
        BlockState slab = c.palette.nth("cap_slab", 0).setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = -size - 1; x <= size + 1; x++) {
            for (int z = -size - 1; z <= size + 1; z++) {
                boolean rim = Math.abs(x) > size || Math.abs(z) > size;
                if (Math.abs(x) > size && Math.abs(z) > size) continue;
                if (rim) c.set(x, cap, z, slab);
                else c.set(x, cap, z, band);
            }
        }
        // Lantern on a chain, hanging into the room below.
        int drop = Math.max(2, Math.min(from - 3, 7));
        for (int i = 0; i < drop; i++) {
            c.set(0, cap - 1 - i, 0, Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        c.set(0, cap - 1 - drop, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static boolean rib(int x, int z, int r, int cut, int phase) {
        if (z == r + 1 && Math.abs(x) <= 2) return false;
        boolean onX = Math.abs(x) == r + 1 && inside(x > 0 ? r : -r, z, r, cut);
        boolean onZ = Math.abs(z) == r + 1 && inside(x, z > 0 ? r : -r, r, cut);
        int along = onX ? z : x;
        return (onX || onZ) && Math.floorMod(along + phase, 3) == 0;
    }

    /** Mostly plain; rough patches come in clumps, and thicken near the ground and the top. */
    private void wall(int x, int y, int z, boolean nearTop) {
        float patch = c.chance(Math.floorDiv(x, 2), Math.floorDiv(y, 2), Math.floorDiv(z, 2), 5);
        float limit = y <= 2 ? 0.30F : nearTop ? 0.45F : 0.08F;
        c.set(x, y, z, patch < limit ? "texture" : "wall");
    }

    private void front(int r, boolean small) {
        int half = small ? 0 : 1;
        for (int x = -half; x <= half; x++) {
            for (int y = 1; y <= 2; y++) c.air(x, y, r);
            c.set(x, 0, r + 1, "base");
        }
        if (!small) c.air(0, 3, r);
        BlockState shutter = c.palette.nth("shutter", 0).setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        for (int side : new int[] {-half - 1, half + 1}) {
            if (inside(side, r, r, cut(r))) {
                c.set(side, 1, r + 1, shutter);
                c.set(side, 2, r + 1, shutter);
            }
        }
        int awning = small ? 3 : 4;
        BlockState slab = c.palette.nth("awning", variant).setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = -half - 1; x <= half + 1; x++) {
            c.set(x, awning, r + 1, slab);
        }
    }

    private void room(int r) {
        int in = r - 1;
        int back = -in;
        // A bed along the back wall, if there is room for one.
        BlockState bed = c.palette.nth("bed", variant).setValue(HorizontalDirectionalBlock.FACING, Direction.WEST);
        int bx = r <= 2 ? 0 : -1;
        if (r > 2) {
            c.set(bx - 1, 1, back + (r > 3 ? 0 : 1), bed.setValue(BedBlock.PART, BedPart.HEAD));
            c.set(bx, 1, back + (r > 3 ? 0 : 1), bed.setValue(BedBlock.PART, BedPart.FOOT));
        }
        c.set(-in, 1, 1, c.palette.nth("workstation", variant));
        c.loot(in, 1, 0, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (r > 2) c.set(in, 1, 1, "pot");
        c.resident(0, 1, 1);
    }

    /** Pots and a lamp beside the door. */
    private void yard(int r) {
        int side = random.nextBoolean() ? 1 : -1;
        int z = r + 2;
        c.set(side * 3, 1, z - 1 + (r <= 2 ? 0 : 1), "pot");
        if (random.nextInt(3) > 0) c.set(side * 2, 1, z, "pot");
        c.set(-side * 3, 1, z, "post");
        c.set(-side * 3, 2, z, Blocks.LANTERN.defaultBlockState());
    }

    /** A square pit stepping down to water, with a shaded gantry over it. */
    void stepwell() {
        int rim = 8;
        int depth = 5;
        for (int x = -rim; x <= rim; x++) {
            for (int z = -rim; z <= rim; z++) {
                int d = Math.max(Math.abs(x), Math.abs(z));
                int level = d == rim ? 0 : -Math.min(depth, rim - d);
                for (int y = level + 1; y <= 0; y++) c.air(x, y, z);
                boolean axis = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                if (d <= 2) {
                    c.set(x, -depth, z, Blocks.WATER.defaultBlockState());
                    c.set(x, -depth - 1, z, "well");
                    c.set(x, -depth - 2, z, "well");
                } else if (axis && d < rim) {
                    Direction up = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH);
                    c.set(x, level, z, "well");
                    c.set(x, level + 1, z, c.palette.nth("well_stair", 0).setValue(StairBlock.FACING, up));
                } else {
                    c.set(x, level, z, d == rim || (rim - d) % 2 == 0 ? "well_accent" : "well");
                }
                for (int y = level - 1; y >= level - 2; y--) c.under(x, y, z, "well");
            }
        }
        // Gantry: four copper posts, two beams, cloth between them.
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                for (int y = 1; y <= 5; y++) c.set(sx * rim, y, sz * 4, "well_accent");
                c.set(sx * rim, 1, sz * rim, "well");
                c.set(sx * rim, 2, sz * rim, Blocks.LANTERN.defaultBlockState());
            }
        }
        for (int x = -rim; x <= rim; x++) {
            c.set(x, 6, -4, "beam");
            c.set(x, 6, 4, "beam");
            for (int z = -3; z <= 3; z++) {
                if (Math.floorMod(x, 4) < 2) c.set(x, 6, z, "cloth");
            }
        }
        for (int y = 5; y >= 2; y--) {
            c.set(0, y, 0, Blocks.IRON_CHAIN.defaultBlockState());
        }
        c.set(0, 6, 0, "beam");
        c.set(0, 1, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }
}
