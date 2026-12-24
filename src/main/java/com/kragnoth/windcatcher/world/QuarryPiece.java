package com.kragnoth.windcatcher.world;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.build.Canvas;
import com.kragnoth.windcatcher.build.Palette;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * An open pit. Its floor height at any column is a plain formula ({@link #level}), so each chunk digs its own share
 * without knowing about the rest. The benches are one long ramp: a full turn round the pit comes out one bench lower.
 */
public class QuarryPiece extends StructurePiece {
    public static final int FLOOR = 12, BENCH = 5, REACH = 70;
    private static final int WIDTH = 3;
    /** How far into the wall ore and patching go. */
    private static final int SKIN = 9;

    private final BlockPos bottom;
    private final long seed;
    private final ResourceLocation id;
    private final List<Vein> veins;

    /** {@code depth} runs from 0 at the rim to 1 at the bottom. */
    private record Vein(int x, int y, int z, double r, String ore) {}

    /** @param bottom the floor block in the middle */
    public QuarryPiece(BlockPos bottom, int rim, long seed, ResourceLocation id) {
        super(WindcatcherVillages.QUARRY_PIECE.get(), 0, new BoundingBox(bottom.getX() - REACH, bottom.getY() - 12, bottom.getZ() - REACH,
            bottom.getX() + REACH, rim + 34, bottom.getZ() + REACH));
        this.bottom = bottom;
        this.seed = seed;
        this.id = id;
        this.veins = veins(rim);
    }

    public QuarryPiece(CompoundTag tag) {
        super(WindcatcherVillages.QUARRY_PIECE.get(), tag);
        this.bottom = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
        this.seed = tag.getLong("Seed");
        this.id = ResourceLocation.parse(tag.getString("Village"));
        this.veins = veins(boundingBox.maxY() - 34);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", bottom.getX());
        tag.putInt("Y", bottom.getY());
        tag.putInt("Z", bottom.getZ());
        tag.putLong("Seed", seed);
        tag.putString("Village", id.toString());
    }

    /** Top solid block of the pit at this column, were the ground above it endless. */
    public int level(int x, int z) {
        double dx = x - bottom.getX(), dz = z - bottom.getZ(), angle = Math.atan2(dz, dx);
        double p = (seed & 63) / 10.0, q = (seed >> 6 & 63) / 10.0;
        double r = Math.hypot(dx, dz) / (1 + 0.08 * Math.sin(2 * angle + p) + 0.05 * Math.sin(3 * angle + q));
        if (r <= FLOOR) return bottom.getY();
        double turn = (angle + Math.PI) / (Math.PI * 2);
        return bottom.getY() + (int) Math.round(BENCH * (Math.floor((r - FLOOR) / WIDTH + turn) + 1 - turn));
    }

    private List<Vein> veins(int rim) {
        RandomSource random = RandomSource.create(seed);
        List<Vein> out = new ArrayList<>();
        String[][] by = {{"coal", "copper", "coal", "iron"}, {"iron", "copper", "iron", "gold", "coal"}, {"redstone", "gold", "lapis", "diamond", "iron"}};
        int deep = rim - bottom.getY();
        for (int band = 0; band < 3; band++) {
            for (String ore : by[band]) {
                double angle = random.nextDouble() * Math.PI * 2, share = 1 - (band + 0.15 + random.nextDouble() * 0.7) / 3;
                double r = FLOOR + share * deep / BENCH * WIDTH;
                int x = bottom.getX() + (int) (Math.cos(angle) * r), z = bottom.getZ() + (int) (Math.sin(angle) * r);
                double size = ore.equals("diamond") ? 3.5 : ore.equals("lapis") || ore.equals("gold") ? 4.5 : 6 + random.nextDouble() * 3;
                out.add(new Vein(x, level(x, z), z, size, ore));
            }
        }
        return out;
    }

    /** Lava in three shallow hollows of the floor, never against its edge. */
    private boolean lava(int x, int z) {
        for (int i = 0; i < 3; i++) {
            double angle = (seed >> 12 & 63) / 10.0 + i * 2.1;
            double dx = x - bottom.getX() - Math.cos(angle) * 7, dz = z - bottom.getZ() - Math.sin(angle) * 7;
            if (Math.hypot(dx, dz) + Canvas.unit(Canvas.mix(seed, x, 0, z, 81)) * 0.8 < 2.8 - i * 0.5) return true;
        }
        return false;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource ignored,
                            BoundingBox box, ChunkPos chunk, BlockPos pos) {
        Palette palette = VillageStructure.palette(level.registryAccess(), id);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x0 = Math.max(box.minX(), boundingBox.minX()), x1 = Math.min(box.maxX(), boundingBox.maxX());
        int z0 = Math.max(box.minZ(), boundingBox.minZ()), z1 = Math.min(box.maxZ(), boundingBox.maxZ());
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) dig(level, palette, p, x, z);
        BuildingPiece.steady(level, box, boundingBox, bottom.getY(), boundingBox.maxY());
        furnish(level, palette, box);
    }

    private void dig(WorldGenLevel level, Palette palette, BlockPos.MutableBlockPos p, int x, int z) {
        double out = Math.hypot(x - bottom.getX(), z - bottom.getZ());
        if (out > REACH - 2) return;
        int natural = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        int floor = level(x, z), beside = floor;
        for (Direction d : Direction.Plane.HORIZONTAL) beside = Math.min(beside, level(x + d.getStepX(), z + d.getStepZ()));
        if (beside >= natural) return;
        boolean dug = floor < natural;
        int top = Math.min(floor, natural);
        if (dug) {
            int sky = Math.min(boundingBox.maxY(), Math.max(natural, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)));
            for (int y = sky; y > top; y--) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        // Everything a neighbouring step lays bare has to be solid: no caves broken into, no springs let loose.
        int low = Math.min(top - SKIN, beside - 3);
        for (int y = top; y >= low; y--) {
            BlockState there = level.getBlockState(p.set(x, y, z));
            BlockState rock = y < 5 + (Canvas.mix(seed, x, y, z, 82) & 3) ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
            boolean loose = there.getBlock() instanceof FallingBlock;
            BlockState put = null;
            if (!there.isSolidRender(level, p) || loose && y == low || there.is(BlockTags.LEAVES) || there.is(BlockTags.LOGS)) put = rock;
            if (dug && y > top - 2 && Canvas.unit(Canvas.mix(seed, x >> 1, y >> 1, z >> 1, 83)) < 0.10F) put = palette.pick("spoil", Canvas.mix(seed, x, y, z, 84));
            String ore = ore(x, y, z);
            if (ore != null) put = palette.pick(ore + (rock.is(Blocks.DEEPSLATE) ? "_deep" : "_ore"), Canvas.mix(seed, x, y, z, 85));
            if (put != null) level.setBlock(p, put, 2);
        }
        if (out < FLOOR && floor == bottom.getY() && lava(x, z)) level.setBlock(p.set(x, floor, z), Blocks.LAVA.defaultBlockState(), 2);
        ladder(level, p, x, z, top, dug);
    }

    private String ore(int x, int y, int z) {
        for (Vein v : veins) {
            if (Math.abs(y - v.y) > v.r) continue;
            double d = Math.sqrt((x - v.x) * (x - v.x) + (y - v.y) * (y - v.y) + (z - v.z) * (z - v.z));
            double rich = 1.15 - d / v.r + (Canvas.unit(Canvas.mix(seed, x >> 1, y >> 1, z >> 1, 86)) - 0.5) * 0.5;
            if (rich > 0.25 && Canvas.unit(Canvas.mix(seed, x, y, z, 87)) < rich) return v.ore;
        }
        return null;
    }

    /** Ladders up every step along two lines from the middle, east and west. */
    private void ladder(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int top, boolean dug) {
        if (!dug || z != bottom.getZ() || Math.abs(x - bottom.getX()) < FLOOR - 3) return;
        Direction outward = x > bottom.getX() ? Direction.EAST : Direction.WEST;
        int nx = x + outward.getStepX();
        int next = Math.min(level(nx, z), level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, nx, z) - 1);
        if (next - top < 2) return;
        BlockState rung = palette(level).pick("ladder_wall", 0);
        if (rung.hasProperty(LadderBlock.FACING)) rung = rung.setValue(LadderBlock.FACING, outward.getOpposite());
        for (int y = top + 1; y <= next; y++) level.setBlock(p.set(x, y, z), rung, 2);
    }

    private Palette palette(WorldGenLevel level) {
        return VillageStructure.palette(level.registryAccess(), id);
    }

    /** What the last crew left in the middle: a shelter with the good loot, and whatever moved into it. */
    private void furnish(WorldGenLevel level, Palette palette, BoundingBox box) {
        int y = bottom.getY();
        BlockState side = palette.nth("container", (int) (seed >> 20 & 3));
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) for (int up = 0; up <= 4; up++) {
            BlockPos at = bottom.offset(x, up, z);
            if (!box.isInside(at)) continue;
            BlockState state = up == 0 ? palette.pick("floor", Canvas.mix(seed, x, 0, z, 88)) : shell(x, up, z) ? joined(side, x, up, z) : Blocks.AIR.defaultBlockState();
            level.setBlock(at, state, 2);
        }
        for (int z = -1; z <= 1; z += 2) {
            BlockPos at = bottom.offset(-2, 1, z);
            if (!box.isInside(at)) continue;
            level.setBlock(at, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 2);
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed + z), at,
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(WindcatcherVillages.ID, "chests/quarry_cache")));
        }
        BlockPos nest = bottom.offset(-2, 1, 0);
        if (box.isInside(nest)) {
            level.setBlock(nest, Blocks.SPAWNER.defaultBlockState(), 2);
            if (level.getBlockEntity(nest) instanceof SpawnerBlockEntity spawner) spawner.setEntityId(EntityType.HUSK, RandomSource.create(seed));
        }
    }

    /** Walls, roof and closed back of the shelter, relative to the middle of the floor. */
    private static boolean shell(int x, int y, int z) {
        return x >= -3 && x <= 3 && y >= 1 && y <= 4 && Math.abs(z) <= 2 && (y == 4 || Math.abs(z) == 2 || x == -3);
    }

    /** Container steel that already knows its neighbours: nothing updates blocks placed while the world is generated. */
    private static BlockState joined(BlockState side, int x, int y, int z) {
        for (Direction d : Direction.values()) {
            var on = PipeBlock.PROPERTY_BY_DIRECTION.get(d);
            if (side.hasProperty(on)) side = side.setValue(on, shell(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ()));
        }
        return side;
    }
}
