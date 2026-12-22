package com.kragnoth.windcatcher.build;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A building in local space: x/z centred on the plot, y 0 is the floor block, +z is the front.
 * Built in full from the piece's seed each time a chunk needs it, so every chunk sees the same building.
 */
public final class Canvas {
    public final Palette palette;
    public final long seed;
    public final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    public final Set<BlockPos> loot = new HashSet<>();
    public BlockPos resident;
    private int ox, oy, oz;

    public Canvas(Palette palette, long seed) {
        this.palette = palette;
        this.seed = seed;
    }

    public void origin(int x, int y, int z) {
        ox = x;
        oy = y;
        oz = z;
    }

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(x + ox, y + oy, z + oz);
    }

    public void set(int x, int y, int z, BlockState state) {
        blocks.put(at(x, y, z), state);
    }

    public void set(int x, int y, int z, String role) {
        BlockPos p = at(x, y, z);
        blocks.put(p, palette.pick(role, hash(p.getX(), p.getY(), p.getZ(), role.hashCode())));
    }

    /** Only where nothing has been drawn yet. */
    public void under(int x, int y, int z, String role) {
        if (!blocks.containsKey(at(x, y, z))) set(x, y, z, role);
    }

    public void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    public boolean has(int x, int y, int z) {
        BlockState s = blocks.get(at(x, y, z));
        return s != null && !s.isAir();
    }

    public void loot(int x, int y, int z, BlockState container) {
        set(x, y, z, container);
        loot.add(at(x, y, z));
    }

    public void resident(int x, int y, int z) {
        resident = at(x, y, z);
    }

    public long hash(int x, int y, int z, int salt) {
        return mix(seed, x, y, z, salt);
    }

    public float chance(int x, int y, int z, int salt) {
        return unit(hash(x, y, z, salt));
    }

    public static float unit(long hash) {
        return (hash >>> 40) / (float) (1 << 24);
    }

    public static long mix(long seed, int x, int y, int z, int salt) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L ^ salt * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }
}
