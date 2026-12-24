package com.kragnoth.windcatcher.build;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The lived-in layer: clutter at the foot of walls, things on the walls, things hung from ceilings. Every theme has roles ending in _up, _wall and _down. */
final class Dressing {
    private final Canvas c;

    Dressing(Canvas canvas) {
        this.c = canvas;
    }

    /** Cells that have to stay clear, such as the way in. */
    interface Keep { boolean clear(int x, int y, int z); }

    /** Fills the edges of a hollow. {@code much} is the share of free wall cells that get something. */
    void room(int x0, int y0, int z0, int x1, int y1, int z1, String theme, float much, Keep keep) {
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!c.open(x, y, z) || keep.clear(x, y, z) || byLadder(x, y, z)) continue;
            Direction wall = wall(x, y, z);
            boolean floor = c.holds(x, y - 1, z, Direction.UP), standing = !floor && c.holds(x, y - 2, z, Direction.UP);
            float roll = c.chance(x, y, z, 201);
            if (wall != null && floor && roll < much) c.attach(x, y, z, theme, Direction.UP, wall.getOpposite());
            else if (wall != null && standing && roll < much * 0.75F) c.attach(x, y, z, theme, wall.getOpposite());
            else if (!floor && !standing && y > y0 + 1 && c.holds(x, y + 1, z, Direction.DOWN) && roll < much * 0.3F) c.attach(x, y, z, theme, Direction.DOWN, Direction.from2DDataValue(x + z & 3));
        }
    }

    /** Things left on open ground in front of a building. */
    boolean outside(int x, int z, String theme, Direction front) {
        if (c.has(x, 1, z) || c.has(x, 2, z)) return false;
        c.under(x, 0, z, "base");
        return c.attach(x, 1, z, theme, Direction.UP, front);
    }

    /** A counter five wide under a two-sided cloth roof. */
    void stall(int x, int z, String cloth, int colour, String goods) {
        for (int i = -2; i <= 2; i++) {
            for (int k = -1; k <= 1; k++) { c.set(x + i, 0, z + k, "base"); for (int y = 1; y <= 3; y++) c.air(x + i, y, z + k); }
            c.set(x + i, 3, z, "stall_wood");
            for (Direction side : new Direction[] {Direction.SOUTH, Direction.NORTH}) c.facing(x + i, 3, z + side.getStepZ(), c.palette.nth(cloth, colour), side);
            if (Math.abs(i) == 2) for (int y = 1; y <= 2; y++) c.set(x + i, y, z, "stall_post");
            else {
                c.set(x + i, 1, z, "stall_counter");
                c.attach(x + i, 2, z, goods, Direction.UP, Direction.SOUTH);
            }
        }
    }

    /** A cloth or tin roof edge along a row of cells, hanging away from the wall behind it. */
    void awning(int x0, int x1, int y, int z, String role, int colour, Direction away) {
        for (int x = x0; x <= x1; x++) if (!c.has(x, y, z)) c.facing(x, y, z, c.palette.nth(role, colour), away);
    }

    private Direction wall(int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            if (c.holds(x + d.getStepX(), y, z + d.getStepZ(), d.getOpposite())) return d;
        }
        return null;
    }

    private boolean byLadder(int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 0; dy++) {
            BlockState s = c.get(x + dx, y + dy, z + dz);
            if (s != null && s.getBlock() instanceof LadderBlock) return true;
        }
        return false;
    }
}
