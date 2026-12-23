package com.kragnoth.windcatcher;

import com.kragnoth.windcatcher.build.Kind;
import com.kragnoth.windcatcher.world.BuildingPiece;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /windcatcher build &lt;kind&gt; [seed] and /windcatcher gallery [seed], for trying designs without hunting for a village. */
final class BuildCommand {
    static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("windcatcher").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        var build = Commands.literal("build");
        for (Kind kind : Kind.values()) {
            build.then(Commands.literal(kind.getSerializedName())
                .executes(c -> one(c.getSource(), kind, c.getSource().getLevel().getRandom().nextLong()))
                .then(Commands.argument("seed", LongArgumentType.longArg())
                    .executes(c -> one(c.getSource(), kind, LongArgumentType.getLong(c, "seed")))));
        }
        root.then(build);
        root.then(Commands.literal("gallery")
            .executes(c -> gallery(c.getSource(), c.getSource().getLevel().getRandom().nextLong()))
            .then(Commands.argument("seed", LongArgumentType.longArg())
                .executes(c -> gallery(c.getSource(), LongArgumentType.getLong(c, "seed")))));
        event.getDispatcher().register(root);
    }

    private static int one(CommandSourceStack source, Kind kind, long seed) {
        place(source.getLevel(), kind, seed, 0, BlockPos.containing(source.getPosition()));
        source.sendSuccess(() -> Component.literal("Built " + kind.getSerializedName() + ", seed " + seed), true);
        return 1;
    }

    /** One row per kind, four variants each, all facing south. */
    private static int gallery(CommandSourceStack source, long seed) {
        BlockPos at = BlockPos.containing(source.getPosition());
        int row = 0;
        for (Kind kind : Kind.values()) {
            for (int i = 0; i < 4; i++) {
                place(source.getLevel(), kind, seed + i * 7919L + row * 104729L, i, at.offset(i * 34, 0, row * 38));
            }
            row++;
        }
        source.sendSuccess(() -> Component.literal("Built gallery, seed " + seed), true);
        return row * 4;
    }

    private static void place(ServerLevel level, Kind kind, long seed, int variant, BlockPos at) {
        level.getChunk(at);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
        var piece = new BuildingPiece(kind, seed, variant, kind.home().identifier(), at.atY(ground), Direction.SOUTH, Direction.WEST);
        BoundingBox all = piece.getBoundingBox();
        for (int cx = all.minX() >> 4; cx <= all.maxX() >> 4; cx++) {
            for (int cz = all.minZ() >> 4; cz <= all.maxZ() >> 4; cz++) {
                level.getChunk(cx, cz);
                ChunkPos chunk = new ChunkPos(cx, cz);
                BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(),
                    chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ());
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box, chunk, at);
            }
        }
    }

    private BuildCommand() {}
}
