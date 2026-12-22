package com.kragnoth.windcatcher.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Named material roles, each a weighted list of blocks. Lives in the structure's JSON. */
public record Palette(Map<String, List<Palette.Entry>> roles) {
    public record Entry(BlockState state, int weight) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(Entry::state),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Entry::weight)
        ).apply(i, Entry::new));
    }

    public static final Codec<Palette> CODEC =
        Codec.unboundedMap(Codec.STRING, ExtraCodecs.nonEmptyList(Entry.CODEC.listOf())).xmap(Palette::new, Palette::roles);

    public static final Palette EMPTY = new Palette(Map.of());

    /** Weighted choice; {@code roll} is any hash, so the same cell always gets the same block. */
    public BlockState pick(String role, long roll) {
        List<Entry> entries = roles.get(role);
        if (entries == null) return Blocks.TERRACOTTA.defaultBlockState();
        int total = 0;
        for (Entry e : entries) total += e.weight;
        int r = (int) Math.floorMod(roll, (long) total);
        for (Entry e : entries) {
            r -= e.weight;
            if (r < 0) return e.state;
        }
        return entries.getFirst().state;
    }

    /** Entry by position in the list, for things like one band colour per building. */
    public BlockState nth(String role, int index) {
        List<Entry> entries = roles.get(role);
        return entries == null ? Blocks.TERRACOTTA.defaultBlockState() : entries.get(Math.floorMod(index, entries.size())).state;
    }
}
