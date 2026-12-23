package com.kragnoth.windcatcher.check;

import com.mojang.logging.LogUtils;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * Generates real terrain headlessly, finds one village, checks it, and writes its blocks to a file for
 * tools/render.py. Run: ./gradlew runWorldcheck -Pcheck=windcatcher_villages:capwood_hollow -Pseed=5  (or -Pcheck=gallery)
 */
@Mod("windcatcher_check")
public class WorldCheck {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();

    public WorldCheck() {
        NeoForge.EVENT_BUS.addListener(this::prepare);
        NeoForge.EVENT_BUS.addListener(this::run);
    }

    private void prepare(ServerAboutToStartEvent event) {
        try {
            // The seed is fixed by the test server, so swap it before any level exists.
            var field = MinecraftServer.class.getDeclaredField("worldGenSettings");
            field.setAccessible(true);
            var old = event.getServer().getWorldGenSettings();
            field.set(event.getServer(), new WorldGenSettings(new WorldOptions(Long.getLong("windcatcher.seed", 1), true, false), old.dimensions()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void run(ServerStartingEvent event) {
        int code = 0;
        try {
            String what = System.getProperty("windcatcher.check");
            for (String one : what.split(",")) {
                if (one.equals("gallery")) gallery(event.getServer());
                else if (one.startsWith("many")) many(event.getServer(), one.substring(4));
                else village(event.getServer(), one);
            }
        } catch (Throwable t) {
            LOG.error("CHECK failed", t);
            code = 1;
        }
        Runtime.getRuntime().halt(code);
    }

    private static void gallery(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -20; x <= 124; x++) {
            for (int z = -20; z <= 545; z++) {
                for (int y = 236; y <= 240; y++) level.setBlock(p.set(x, y, z), (z < 134 || z > 246 ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState(), 2 | 16);
            }
        }
        var source = server.createCommandSourceStack().withPosition(new Vec3(0, 241, 0));
        var command = server.getCommands().getDispatcher().getRoot().getChild("windcatcher");
        LOG.info("CHECK command for operators {}, for everyone {}", command.canUse(source), command.canUse(source.withPermission(PermissionSet.NO_PERMISSIONS)));
        server.getCommands().performPrefixedCommand(source, "windcatcher gallery " + Long.getLong("windcatcher.seed", 1));
        dump(level, new BlockPos(-20, 234, -20), new BlockPos(124, 303, 545), "gallery");
        LOG.info("CHECK gallery done");
    }

    /** A dozen of every ruin on level sand, each audited: shapes the few in one world would never show. */
    private static void many(MinecraftServer server, String only) {
        ServerLevel level = server.overworld();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int row = 0;
        for (var kind : com.kragnoth.windcatcher.build.Kind.values()) {
            if (!kind.getSerializedName().startsWith("waste_" + only)) continue;
            for (int i = 0; i < 12; i++) {
                int cx = 2000 + i * 48, cz = 2000 + kind.ordinal() * 48;
                for (int x = cx - 23; x <= cx + 23; x++) for (int z = cz - 23; z <= cz + 23; z++) for (int y = 224; y <= 232; y++) {
                    level.setBlock(p.set(x, y, z), (y < 230 ? Blocks.STONE : Blocks.SAND).defaultBlockState(), 2 | 16);
                }
                long seed = Long.getLong("windcatcher.seed", 1) * 1000 + row * 100 + i;
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPosition(new Vec3(cx, 233, cz)).withSuppressedOutput(),
                    "windcatcher build " + kind.getSerializedName() + " " + seed);
                int r = kind.pad + 4;
                Audit.run(level, new net.minecraft.world.level.levelgen.structure.BoundingBox(cx - r, 225, cz - r, cx + r, 232 + kind.height, cz + r), kind.getSerializedName() + "#" + seed);
            }
            row++;
        }
    }

    private static void village(MinecraftServer server, String id) throws Exception {
        ServerLevel level = server.overworld();
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var holder = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(id)));
        long t = System.nanoTime();
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), BlockPos.ZERO, 40, false);
        LOG.info("CHECK locate {} -> {} in {} ms", id, found == null ? null : found.getFirst(), (System.nanoTime() - t) / 1_000_000);
        if (found == null) { LOG.info("CHECK bad: no {} found nearby", id); return; }
        int cx = found.getFirst().getX() >> 4, cz = found.getFirst().getZ() >> 4;
        t = System.nanoTime();
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz - 5; z <= cz + 5; z++) level.getChunk(x, z);
        LOG.info("CHECK generated 121 chunks in {} ms", (System.nanoTime() - t) / 1_000_000);

        // What the game does when a chunk first comes near a player: fences, bars and girders join up.
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = cz - 4; z <= cz + 4; z++) level.getChunk(x, z).postProcessGeneration(level);

        StructureStart start = level.getChunk(cx, cz).getStartForStructure(holder.value());
        var pieces = start.getPieces();
        LOG.info("CHECK pieces {}, box {}", pieces.size(), start.getBoundingBox());

        // Saving and reloading must give back exactly the same pieces.
        var context = StructurePieceSerializationContext.fromLevel(level);
        CompoundTag saved = start.createTag(context, start.getChunkPos());
        StructureStart loaded = StructureStart.loadStaticStart(context, saved, level.getSeed());
        boolean same = loaded != null && saved.equals(loaded.createTag(context, loaded.getChunkPos()));
        LOG.info("CHECK save round trip {} ({} bytes)", same ? "OK" : "MISMATCH", saved.sizeInBytes());

        var box = start.getBoundingBox();
        int villagers = level.getEntitiesOfClass(Villager.class, AABB.of(box).inflate(8)).size();
        int buried = 0, loot = 0, stocked = 0;
        for (Villager v : level.getEntitiesOfClass(Villager.class, AABB.of(box).inflate(8))) {
            LOG.info("CHECK villager {} {}", v.getVillagerData().type().getRegisteredName(), v.getVillagerData().profession().getRegisteredName());
            if (!level.noCollision(v)) { buried++; LOG.info("CHECK villager stuck at {}", v.blockPosition()); }
        }
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!level.getBlockState(p).is(Blocks.BARREL)) continue;
            loot++;
            if (level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity barrel) {
                barrel.unpackLootTable(null);
                if (!barrel.isEmpty()) stocked++;
            }
        }
        LOG.info("CHECK villagers {}, stuck {}, barrels {}, with loot {}", villagers, buried, loot, stocked);
        LOG.info("CHECK allowed biomes {}", holder.value().biomes().stream().map(b -> b.getRegisteredName()).toList());
        for (var piece : pieces) {
            if (piece instanceof com.kragnoth.windcatcher.world.QuarryPiece q) Audit.quarry(level, q);
            if (piece instanceof com.kragnoth.windcatcher.world.BuildingPiece) Audit.run(level, piece.getBoundingBox(), id.substring(id.indexOf(':') + 1));
            if (piece instanceof com.kragnoth.windcatcher.world.StreamPiece s) streams(level, s);
        }
        var c = start.getBoundingBox().getCenter();
        dump(level, new BlockPos(c.getX() - 66, box.minY() + 4, c.getZ() - 66), new BlockPos(c.getX() + 66, box.maxY(), c.getZ() + 66), id.substring(id.indexOf(':') + 1));
    }

    /** Every still water block needs something under it, and beside it either a wall or a drop onto more water. */
    private static void streams(ServerLevel level, com.kragnoth.windcatcher.world.StreamPiece piece) {
        var b = piece.getBoundingBox();
        int water = 0, leaks = 0, planks = 0, cane = 0;
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.DARK_OAK_SLAB)) planks++;
            if (s.is(Blocks.SUGAR_CANE)) cane++;
            if (!s.is(Blocks.WATER) && !s.is(Blocks.SEAGRASS)) continue;
            water++;
            boolean leak = open(level, p.below());
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos side = p.relative(d);
                if (!open(level, side)) continue;
                BlockPos down = side.below();
                while (open(level, down) && p.getY() - down.getY() < 6) down = down.below();
                if (level.getFluidState(down).isEmpty()) leak = true;
            }
            if (leak && leaks++ < 8) LOG.info("CHECK leak at {}", p.toShortString());
        }
        LOG.info("CHECK streams {}, water {}, leaks {}, crossing slabs {}, cane {}, box {}", piece.arms(), water, leaks, planks, cane, b);
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getFluidState().isEmpty() && s.canBeReplaced(net.minecraft.world.level.material.Fluids.WATER);
    }

    private static void dump(ServerLevel level, BlockPos a, BlockPos b, String name) throws Exception {
        Map<BlockState, Integer> ids = new LinkedHashMap<>();
        List<String> names = new ArrayList<>();
        Path out = Path.of(name + ".vox.gz");
        Path raw = Path.of(name + ".raw");
        try (var data = new DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(raw)))) {
            for (BlockPos p : BlockPos.betweenClosed(a, b)) {
                BlockState s = level.getBlockState(p);
                Integer id = ids.get(s);
                if (id == null) {
                    ids.put(s, id = ids.size());
                    names.add(s.toString().replace("Block{", "").replace("}", ""));
                }
                data.writeShort(id);
            }
        }
        try (var gz = new GZIPOutputStream(Files.newOutputStream(out))) {
            String head = (b.getX() - a.getX() + 1) + " " + (b.getY() - a.getY() + 1) + " " + (b.getZ() - a.getZ() + 1)
                + " " + a.getX() + " " + a.getY() + " " + a.getZ() + "\n" + String.join("\t", names) + "\n";
            gz.write(head.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            Files.copy(raw, gz);
        }
        Files.delete(raw);
        LOG.info("CHECK wrote {}", out.toAbsolutePath());
    }
}
