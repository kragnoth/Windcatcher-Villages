package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Buildings;
import com.kragnoth.windcatcher.build.Canvas;
import com.kragnoth.windcatcher.build.Kind;
import com.kragnoth.windcatcher.build.Palette;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * One building and the ground it stands on. A piece is drawn once per chunk it touches, so its shape comes only
 * from the saved seed and settings, never from the random source handed to {@link #postProcess}.
 */
public class BuildingPiece extends StructurePiece {
    /** Width of the stepped mound that blends the pad into the terrain. */
    public static final int SKIRT = 4;
    private static final int BELOW = 14;

    private final Kind kind;
    private final long seed;
    private final int variant;
    private final Identifier village;
    private final BlockPos centre;
    private final Direction front;
    private final Direction wind;

    /** @param centre the floor block in the middle of the plot */
    public BuildingPiece(Kind kind, long seed, int variant, Identifier village, BlockPos centre, Direction front, Direction wind) {
        super(WindcatcherVillages.BUILDING.get(), 0, bounds(kind, centre));
        this.kind = kind;
        this.seed = seed;
        this.variant = variant;
        this.village = village;
        this.centre = centre;
        this.front = front;
        this.wind = wind;
    }

    public BuildingPiece(CompoundTag tag) {
        super(WindcatcherVillages.BUILDING.get(), tag);
        this.kind = Kind.CODEC.parse(NbtOps.INSTANCE, tag.get("Kind")).getOrThrow();
        this.seed = tag.getLongOr("Seed", 0);
        this.variant = tag.getIntOr("Variant", 0);
        this.village = Identifier.parse(tag.getString("Village").orElseThrow());
        this.centre = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0));
        this.front = Direction.from2DDataValue(tag.getIntOr("Front", 0));
        this.wind = Direction.from2DDataValue(tag.getIntOr("Wind", 0));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("Kind", Kind.CODEC.encodeStart(NbtOps.INSTANCE, kind).getOrThrow());
        tag.putLong("Seed", seed);
        tag.putInt("Variant", variant);
        tag.putString("Village", village.toString());
        tag.putInt("X", centre.getX());
        tag.putInt("Y", centre.getY());
        tag.putInt("Z", centre.getZ());
        tag.putInt("Front", front.get2DDataValue());
        tag.putInt("Wind", wind.get2DDataValue());
    }

    private static BoundingBox bounds(Kind kind, BlockPos c) {
        int r = kind.pad + SKIRT;
        return new BoundingBox(c.getX() - r, c.getY() - BELOW, c.getZ() - r, c.getX() + r, c.getY() + kind.height, c.getZ() + r);
    }

    /** Buildings are drawn facing south. */
    private static Rotation fromSouth(Direction to) {
        return switch (to) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private static Rotation inverse(Rotation r) {
        return switch (r) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> r;
        };
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunk, BlockPos pos) {
        Rotation rotation = fromSouth(front);
        // The build command places into finished chunks, which keep different heightmaps and need no fix-up pass.
        boolean generating = level instanceof WorldGenRegion;
        Palette palette = VillageStructure.palette(level.registryAccess(), village);
        Heightmap.Types surface = generating ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.OCEAN_FLOOR;
        if (!kind.wild()) ground(level, box, palette, surface);

        Canvas canvas = Buildings.draw(kind, seed, variant, palette, inverse(rotation).rotate(wind));
        for (BlockPos local : canvas.drift) {
            BlockPos at = centre.offset(local.rotate(rotation));
            if (!box.isInside(at) || !boundingBox.isInside(at)) continue;
            BlockState soil = level.getBlockState(at.atY(centre.getY()));
            // Bare clay does not blow about; what lies here came from the desert next door.
            if (soil.is(net.minecraft.tags.BlockTags.TERRACOTTA)) soil = net.minecraft.world.level.block.Blocks.SAND.defaultBlockState();
            level.setBlock(at, soil.canOcclude() ? soil : palette.pick("ground", 0), 2);
        }
        List<BlockPos> joins = new ArrayList<>();
        Map<Canvas.Rest, Integer> rests = new java.util.HashMap<>();
        for (Canvas.Rest rest : new HashSet<>(canvas.loose.values())) rests.put(rest, lift(level, generator, rest, rotation, surface));
        if (kind.wild()) feet(level, box, canvas, palette, rotation, surface);
        for (Map.Entry<BlockPos, BlockState> e : canvas.blocks.entrySet()) {
            BlockPos at = centre.offset(e.getKey().rotate(rotation));
            if (canvas.loose.containsKey(e.getKey())) at = at.above(rests.get(canvas.loose.get(e.getKey())));
            if (!box.isInside(at) || !boundingBox.isInside(at)) continue;
            BlockState state = e.getValue().rotate(rotation);
            if (kind.wild() && !canvas.loot.contains(e.getKey())) {
                int top = top(level, surface, at);
                // Ground fills rooms and swallows small things. Walls and steel go on below, for those who dig.
                boolean solid = state.canOcclude() && state.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                if (state.isAir() || at.getY() <= top && !solid && (at.getY() == top || !(state.getBlock() instanceof net.minecraft.world.level.block.RotatedPillarBlock))) continue;
            }
            level.setBlock(at, state, 2);
            if (!state.getFluidState().isEmpty()) {
                level.scheduleTick(at, state.getFluidState().getType(), 0);
            }
            if (joins(state)) joins.add(at);
        }
        uproot(level, box);
        prop(level, box);
        steady(level, box, boundingBox, centre.getY() - 4, centre.getY() + 14);
        // Blocks that change shape with their neighbours: the game settles them once the chunks around are done.
        joins.sort((a, b) -> b.getY() - a.getY());
        for (BlockPos at : joins) {
            if (generating) level.getChunk(at).markPosForPostprocessing(at);
            else {
                // By command the chunks are done one by one, so what holds a ladder or a sign may still be missing. It will come.
                BlockState joined = Block.updateFromNeighbourShapes(level.getBlockState(at), level, at);
                if (!joined.isAir()) level.setBlock(at, joined, 2);
            }
        }
        if (generating) settle(level, box, canvas, rotation);
        for (BlockPos local : canvas.loot) {
            BlockPos at = centre.offset(local.rotate(rotation));
            if (canvas.loose.containsKey(local)) at = at.above(rests.get(canvas.loose.get(local)));
            if (box.isInside(at)) {
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(Canvas.mix(seed, local.getX(), local.getY(), local.getZ(), 77)), at,
                    ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(WindcatcherVillages.ID, kind.store())));
            }
        }
        if (canvas.resident != null) {
            BlockPos at = centre.offset(canvas.resident.rotate(rotation));
            if (box.isInside(at)) settle(level, at);
        }
        if (canvas.trader != null) {
            BlockPos at = centre.offset(canvas.trader.rotate(rotation));
            if (box.isInside(at)) openShop(level, at);
        }
    }

    /**
     * The game settles chunk sections from the bottom up, so a wall just under a section line would miss what the wall above it
     * turns into. Settling from the top down first avoids that. Reaches one block next door, where a part may have waited for this chunk.
     */
    private void settle(WorldGenLevel level, BoundingBox box, Canvas canvas, Rotation rotation) {
        BoundingBox around = box.inflatedBy(1);
        List<BlockPos> walls = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : canvas.blocks.entrySet()) {
            Block block = e.getValue().getBlock();
            if (!(block instanceof WallBlock || block instanceof StairBlock || block instanceof CrossCollisionBlock)) continue;
            BlockPos at = centre.offset(e.getKey().rotate(rotation));
            if (around.isInside(at) && boundingBox.isInside(at) && level.getBlockState(at).is(block)) walls.add(at);
        }
        walls.sort((a, b) -> b.getY() - a.getY());
        for (BlockPos at : walls) level.setBlock(at, Block.updateFromNeighbourShapes(level.getBlockState(at), level, at), 2);
    }

    /** Loose gravel and sand with a cave or a gap under it would drop at the first touch. Its solid counterpart takes its place. */
    private void prop(WorldGenLevel level, BoundingBox box) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                for (int y = centre.getY() - 2; y <= boundingBox.maxY(); y++) {
                    BlockState state = level.getBlockState(p.set(x, y, z));
                    if (!(state.getBlock() instanceof FallingBlock) || !FallingBlock.isFree(level.getBlockState(p.set(x, y - 1, z)))) continue;
                    Block solid = state.is(Blocks.GRAVEL) ? y > centre.getY() ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT
                        : state.is(Blocks.SAND) ? Blocks.SANDSTONE : state.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE : null;
                    if (solid != null) level.setBlock(p.set(x, y, z), solid.defaultBlockState(), 2);
                }
            }
        }
    }

    /** A chunk next door may already have grown plants here, on soil this building has since replaced. */
    private void uproot(WorldGenLevel level, BoundingBox box) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                uproot(level, p, x, z, centre.getY() - 8, centre.getY() + 10);
                // Streams keep cane that still waits for their water, so only buildings clear it.
                for (int y = centre.getY() - 8; y <= centre.getY() + 10; y++) {
                    if (level.getBlockState(p.set(x, y, z)).is(Blocks.SUGAR_CANE) && !level.getBlockState(p).canSurvive(level, p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Clears plants in one column that have lost the soil under them. */
    static void uproot(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int from, int to) {
        for (int y = from; y <= to; y++) {
            BlockState state = level.getBlockState(p.set(x, y, z));
            boolean plant = state.canBeReplaced() || state.getBlock() instanceof VegetationBlock || state.is(Blocks.CACTUS);
            // Water itself is replaceable too, but seagrass is a plant standing in it.
            if (!state.isAir() && plant && !(state.getBlock() instanceof LiquidBlock) && !state.canSurvive(level, p)) {
                level.setBlock(p, state.getFluidState().createLegacyBlock(), 2);
            }
        }
    }

    /** Trees from the chunk next door whose footing is gone: a short gap is closed by a longer trunk, otherwise the whole tree goes. */
    static void steady(WorldGenLevel level, BoundingBox box, BoundingBox piece, int from, int to) {
        BoundingBox reach = new BoundingBox(box.minX() - 12, from - 4, box.minZ() - 12, box.maxX() + 12, to + 16, box.maxZ() + 12);
        Set<BlockPos> done = new HashSet<>();
        for (int x = Math.max(box.minX(), piece.minX()); x <= Math.min(box.maxX(), piece.maxX()); x++) {
            for (int z = Math.max(box.minZ(), piece.minZ()); z <= Math.min(box.maxZ(), piece.maxZ()); z++) {
                for (int y = from; y <= to; y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (!done.contains(at) && level.getBlockState(at).is(BlockTags.LOGS)) steady(level, reach, at, done);
                }
            }
        }
    }

    private static void steady(WorldGenLevel level, BoundingBox reach, BlockPos start, Set<BlockPos> done) {
        List<BlockPos> tree = new ArrayList<>(List.of(start));
        done.add(start);
        boolean held = false;
        BlockPos foot = start;
        for (int i = 0; i < tree.size(); i++) {
            BlockPos p = tree.get(i);
            if (p.getY() < foot.getY()) foot = p;
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                // What cannot be seen from here is taken to stand.
                if (!reach.isInside(q)) { held = true; continue; }
                BlockState there = level.getBlockState(q);
                if (there.is(BlockTags.LOGS)) {
                    BlockPos log = q.immutable();
                    if (done.add(log)) tree.add(log);
                } else if (!there.canBeReplaced() && there.isCollisionShapeFullBlock(level, q) && !there.is(BlockTags.LEAVES)) held = true;
            }
        }
        if (held) return;
        for (int gap = 1; gap <= 4; gap++) {
            BlockPos under = foot.below(gap);
            BlockState there = level.getBlockState(under);
            if (there.isCollisionShapeFullBlock(level, under)) {
                for (int k = 1; k < gap; k++) level.setBlock(foot.below(k), level.getBlockState(foot), 2);
                return;
            }
            if (!there.isAir() && !there.canBeReplaced()) break;
        }
        for (BlockPos p : tree) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
    }

    private void openShop(WorldGenLevel level, BlockPos at) {
        var trader = EntityType.WANDERING_TRADER.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (trader == null) return;
        trader.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        trader.setPersistenceRequired();
        trader.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
        // No leaving after two days, unlike the ones that walk in on their own.
        trader.setDespawnDelay(0);
        level.addFreshEntityWithPassengers(trader);
    }

    private static boolean joins(BlockState state) {
        Block block = state.getBlock();
        return block instanceof WallBlock || block instanceof StairBlock || block instanceof CrossCollisionBlock
            || !block.getStateDefinition().getProperties().isEmpty() && !BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft");
    }

    private void settle(WorldGenLevel level, BlockPos at) {
        var villager = EntityType.VILLAGER.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (villager == null) return;
        villager.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        villager.setPersistenceRequired();
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
        level.addFreshEntityWithPassengers(villager);
    }

    /** Height of the natural ground. The world's own record of it, so it is the same before and after building. */
    private static int top(WorldGenLevel level, Heightmap.Types surface, BlockPos at) {
        int y = level.getHeight(surface, at.getX(), at.getZ()) - 1;
        if (surface == Heightmap.Types.OCEAN_FLOOR_WG) return y;
        // By command there is only the present height, which counts what has just been built.
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(at.getX(), y, at.getZ());
        while (p.getY() > level.getMinY() && (level.getBlockState(p).isAir() || level.getBlockState(p).is(Blocks.BARREL)
            || BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).getNamespace().equals(WindcatcherVillages.ID) && !level.getBlockState(p).canOcclude())) p.move(Direction.DOWN);
        return p.getY();
    }

    /** How far to move something from the building's own level to where it lies. Must come out the same for every chunk, also those too far off to look at. */
    private int lift(WorldGenLevel level, ChunkGenerator generator, Canvas.Rest rest, Rotation rotation, Heightmap.Types surface) {
        int low = Integer.MAX_VALUE;
        for (BlockPos p : rest.under()) {
            BlockPos at = centre.offset(p.rotate(rotation));
            low = Math.min(low, surface != Heightmap.Types.OCEAN_FLOOR_WG ? centre.getY()
                : generator.getBaseHeight(at.getX(), at.getZ(), surface, level, level.getLevel().getChunkSource().randomState()) - 1);
        }
        return low - centre.getY() - rest.sunk();
    }

    /** Runs each leg down to the ground, onto a concrete footing. Legs that start below ground need neither. */
    private void feet(WorldGenLevel level, BoundingBox box, Canvas canvas, Palette palette, Rotation rotation, Heightmap.Types surface) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (BlockPos foot : canvas.feet) {
            BlockPos at = centre.offset(foot.rotate(rotation));
            // Heights are only known for the chunks next door.
            if (at.getX() < box.minX() - 1 || at.getX() > box.maxX() + 1 || at.getZ() < box.minZ() - 1 || at.getZ() > box.maxZ() + 1) continue;
            int top = top(level, surface, at);
            if (top > at.getY()) continue;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                // Where the slope drops away, the footing shows its side instead of hanging in the air.
                p.set(at.getX() + x, top, at.getZ() + z);
                if (!box.isInside(p)) continue;
                int low = Math.max(top(level, surface, p), top - 3);
                for (int y = Math.min(low, top); y <= top; y++) level.setBlock(p.setY(y), palette.pick("rig_concrete", 0), 2);
            }
            for (int y = top + 1; y <= at.getY(); y++) if (box.isInside(p.set(at.getX(), y, at.getZ()))) level.setBlock(p, palette.pick("rig_steel_y", 0), 2);
        }
    }

    /** Levels the pad, then steps the surroundings up or down to meet the natural surface. */
    private void ground(WorldGenLevel level, BoundingBox box, Palette palette, Heightmap.Types surface) {
        int reach = kind.pad + SKIRT;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), centre.getX() - reach); x <= Math.min(box.maxX(), centre.getX() + reach); x++) {
            for (int z = Math.max(box.minZ(), centre.getZ() - reach); z <= Math.min(box.maxZ(), centre.getZ() + reach); z++) {
                int dx = x - centre.getX(), dz = z - centre.getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                // Lobed, uneven outline; the noise is in 2-block steps so the edge looks worn, not fuzzy.
                double wobble = Canvas.unit(Canvas.mix(seed, dx >> 1, 0, dz >> 1, 91)) * 1.6
                    + Math.sin(Math.atan2(dz, dx) * 3 + (seed & 7)) * 0.7;
                double past = d + wobble - kind.pad - 0.5;
                if (past > SKIRT) continue;
                int step = past <= 0 ? 0 : (int) Math.ceil(past);
                int natural = level.getHeight(surface, x, z) - 1;
                int floor = centre.getY();
                int target = Math.max(floor - step, Math.min(floor + step, natural));
                // Past the last step, a leftover drop is a cliff the mound cannot hide, so leave it natural.
                if (step == SKIRT && Math.abs(natural - target) > 3) continue;

                // Mounds are made of whatever is already here, so they match sand, red sand, terracotta or grass alike.
                BlockState skin = level.getBlockState(p.set(x, natural, z));
                BlockState body = level.getBlockState(p.set(x, natural - 1, z));
                if (!skin.isSolidRender()) skin = palette.pick("ground", 0);
                if (!body.isSolidRender()) body = palette.pick("fill", 0);

                for (int y = Math.min(natural, centre.getY() + kind.height); y > target; y--) {
                    level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
                for (int y = target - 1; y > natural - 1 && y >= centre.getY() - BELOW; y--) {
                    level.setBlock(p.set(x, y, z), body, 2);
                }
                // Loose clusters with ragged edges rather than squares.
                boolean worn = Canvas.unit(Canvas.mix(seed, dx + (dz >> 2 & 1) >> 2, 1, dz >> 2, 93)) < 0.22F && Canvas.unit(Canvas.mix(seed, dx, 1, dz, 95)) < 0.5F;
                if (worn) skin = palette.pick("ground", Canvas.mix(seed, dx >> 1, 2, dz >> 1, 94));
                if (worn || target != natural) {
                    level.setBlock(p.set(x, target, z), skin, 2);
                }
                // Over a cave the ground may be a thin sheet of sand that would drop at the first touch, so hold it up.
                for (int y = target; y > centre.getY() - BELOW; y--) {
                    if (!(level.getBlockState(p.set(x, y, z)).getBlock() instanceof FallingBlock)) continue;
                    if (!FallingBlock.isFree(level.getBlockState(p.set(x, y - 1, z)))) continue;
                    // The surface keeps its look and gets a block underneath; anything lower is swapped for solid ground.
                    level.setBlock(p.set(x, y == target ? y - 1 : y, z), palette.pick("fill", 0), 2);
                }
            }
        }
    }
}
