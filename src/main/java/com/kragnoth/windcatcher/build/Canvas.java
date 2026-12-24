package com.kragnoth.windcatcher.build;

import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A building in local space: x/z centred on the plot, y 0 is the floor block, +z is the front.
 * Built in full from the piece's seed each time a chunk needs it, so every chunk sees the same building.
 */
public final class Canvas {
    public final Palette palette;
    public final long seed;
    public final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    public final Set<BlockPos> loot = new HashSet<>();
    /** Cells filled with whatever the ground is made of here. */
    public final Set<BlockPos> drift = new java.util.LinkedHashSet<>();
    /** Legs of a building that stands in untouched ground: each goes down as far as it has to. */
    public final List<BlockPos> feet = new java.util.ArrayList<>();
    /** Where something lies: on the lowest natural ground under these places, {@code sunk} blocks into it. */
    public record Rest(List<BlockPos> under, int sunk) {}
    /** Parts of such a building that lie by themselves. Their own height 1 is the first block above ground. */
    public final Map<BlockPos, Rest> loose = new java.util.HashMap<>();
    private Rest rest;
    private Rotation turn = Rotation.NONE;
    public BlockPos resident;
    /** Where a wandering trader has set up shop. */
    public BlockPos trader;
    private int ox, oy, oz;

    public Canvas(Palette palette, long seed) {
        this.palette = palette;
        this.seed = seed;
    }

    /** Everything drawn from now on lies there; null goes back to standing on the building's own level. */
    public void lay(Rest where) {
        rest = where;
    }

    /** Draws around this place and turned, until the next call. */
    public void origin(int x, int y, int z, Rotation turned) {
        origin(x, y, z);
        turn = turned;
    }

    public void origin(int x, int y, int z) {
        turn = Rotation.NONE;
        ox = x;
        oy = y;
        oz = z;
    }

    private BlockPos at(int x, int y, int z) {
        return turn == Rotation.NONE ? new BlockPos(x + ox, y + oy, z + oz) : new BlockPos(x, y, z).rotate(turn).offset(ox, oy, oz);
    }

    private void put(BlockPos p, BlockState state) {
        blocks.put(p, turn == Rotation.NONE ? state : state.rotate(turn));
        if (rest != null) loose.put(p, rest);
    }

    public void set(int x, int y, int z, BlockState state) {
        put(at(x, y, z), state);
    }

    public void set(int x, int y, int z, String role) {
        BlockPos p = at(x, y, z);
        put(p, palette.pick(role, hash(p.getX(), p.getY(), p.getZ(), role.hashCode())));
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

    /** Local ground piled {@code height} high, wherever nothing solid has been drawn. */
    public void drift(int x, int z, int height) {
        for (int y = 1; y <= height && !has(x, y, z); y++) {
            BlockState below = blocks.get(at(x, y - 1, z));
            // Neither over a hole nor into a room.
            if (below != null && below.isAir() || open(x, y, z)) return;
            blocks.remove(at(x, y, z));
            drift.add(at(x, y, z));
        }
    }

    /**
     * Something fixed to a surface. {@code away} points from that surface to the block, as when a player clicks it.
     * Roles are {@code role_up}, {@code role_down} and {@code role_wall}. Draws nothing without a full block to hold it.
     */
    public boolean attach(int x, int y, int z, String role, Direction away) {
        return attach(x, y, z, role, away, Direction.SOUTH);
    }

    /** {@code front} is the way it looks when it stands on a floor or hangs from a ceiling. */
    public boolean attach(int x, int y, int z, String role, Direction away, Direction front) {
        if (!holds(x - away.getStepX(), y - away.getStepY(), z - away.getStepZ(), away) || has(x, y, z) || drift.contains(at(x, y, z))) return false;
        BlockPos p = at(x, y, z);
        String side = away == Direction.UP ? "_up" : away == Direction.DOWN ? "_down" : "_wall";
        BlockState state = palette.pick(role + side, hash(p.getX(), p.getY(), p.getZ(), role.hashCode()));
        if (state.hasProperty(BlockStateProperties.FACING)) state = state.setValue(BlockStateProperties.FACING, away);
        else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, away.getAxis().isHorizontal() ? away : front);
        put(p, state);
        return true;
    }

    /** Whether something can be fixed to that side of what has been drawn here. Stairs and walls still change shape, so they never count. */
    public boolean holds(int x, int y, int z, Direction side) {
        BlockState s = get(x, y, z);
        return s != null && !(s.getBlock() instanceof StairBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof LeavesBlock)
            && s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, turn.rotate(side));
    }

    public BlockState get(int x, int y, int z) {
        return blocks.get(at(x, y, z));
    }

    /** Cleared on purpose, so part of a room. */
    public boolean open(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && s.isAir() && !drift.contains(at(x, y, z));
    }

    /** A block with a front, turned the given way. */
    public void facing(int x, int y, int z, BlockState state, Direction front) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, front);
        set(x, y, z, state);
    }

    public void loot(int x, int y, int z, BlockState container) {
        set(x, y, z, container);
        loot.add(at(x, y, z));
    }

    public void resident(int x, int y, int z) {
        resident = at(x, y, z);
    }

    /** Drops whatever has no connection to the ground, not even by a corner. For ruins, where pieces are knocked out at random. */
    public void settle() {
        Set<BlockPos> held = new HashSet<>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        blocks.forEach((p, s) -> { if (p.getY() <= 1 && !s.isAir() && held.add(p)) queue.add(p); });
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (int i = 0; i < 27; i++) {
                BlockPos q = p.offset(i % 3 - 1, i / 3 % 3 - 1, i / 9 - 1);
                BlockState s = blocks.get(q);
                if (s != null && !s.isAir() && held.add(q)) queue.add(q);
            }
        }
        blocks.entrySet().removeIf(e -> !e.getValue().isAir() && !held.contains(e.getKey()));
        loot.retainAll(held);
    }

    /** Containers know their neighbours from the start: the game only settles chunks a player comes close to. */
    public void join() {
        blocks.replaceAll((p, s) -> com.kragnoth.windcatcher.block.ContainerBlock.joined(s, d -> blocks.get(p.relative(d))));
    }

    public void trader(int x, int y, int z) {
        trader = at(x, y, z);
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
