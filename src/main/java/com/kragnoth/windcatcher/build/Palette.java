package com.kragnoth.windcatcher.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Named material roles, each a weighted list of blocks. Lives in the structure's JSON. */
public record Palette(Map<String, List<Palette.Entry>> roles) {
    /** A block from a mod that may not be installed, kept as plain names so the JSON loads either way. */
    public record Modded(ResourceLocation block, Map<String, String> properties) {
        static final Codec<Modded> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("Name").forGetter(Modded::block),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("Properties", Map.of()).forGetter(Modded::properties)
        ).apply(i, Modded::new));

        Optional<BlockState> find() {
            return BuiltInRegistries.BLOCK.getOptional(block).map(b -> {
                BlockState state = b.defaultBlockState();
                for (var e : properties.entrySet()) state = with(b, state, e.getKey(), e.getValue());
                return state;
            });
        }

        private static BlockState with(Block block, BlockState state, String name, String value) {
            Property<?> property = block.getStateDefinition().getProperty(name);
            return property == null ? state : set(state, property, value);
        }

        private static <T extends Comparable<T>> BlockState set(BlockState state, Property<T> property, String value) {
            return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
        }
    }

    /** {@code prefer} names blocks of other mods; the first one installed is used, otherwise {@code state}. */
    public record Entry(BlockState state, int weight, List<Modded> prefer) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(Entry::state),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Entry::weight),
            Codec.withAlternative(Modded.CODEC.listOf(), Modded.CODEC, List::of).optionalFieldOf("prefer", List.of()).forGetter(Entry::prefer)
        ).apply(i, Entry::new));

        BlockState use() {
            return prefer.stream().flatMap(m -> m.find().stream()).findFirst().orElse(state);
        }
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
            if (r < 0) return e.use();
        }
        return entries.getFirst().use();
    }

    /** Entry by position in the list, for things like one band colour per building. */
    public BlockState nth(String role, int index) {
        List<Entry> entries = roles.get(role);
        return entries == null ? Blocks.TERRACOTTA.defaultBlockState() : entries.get(Math.floorMod(index, entries.size())).use();
    }
}
