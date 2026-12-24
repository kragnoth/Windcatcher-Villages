package com.kragnoth.windcatcher.block;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.kragnoth.windcatcher.block.DecorBlock.Mount;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Clutter for the buildings. Models and pictures are from Dusty Decorations (MIT licence, in the jar), turned into plain blocks of our own,
 * and the shipping containers from Rust & Rebar;
 * tools/gen_blocks.py writes their JSON and must list the same names.
 */
public final class Decor {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(WindcatcherVillages.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(WindcatcherVillages.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WindcatcherVillages.ID);
    private static final List<DeferredItem<?>> TAB = new ArrayList<>();

    static {
        for (String n : new String[] {"scattered_papers", "gold_coins", "cowhide_rug", "burlap_cloth"}) add(n, Mount.FLOOR, flat(SoundType.WOOL), 1, 0, 1, 15, 1, 15);
        floor("paper_stack", SoundType.WOOL, 4, 14);
        floor("book_stack", SoundType.WOOL, 2, 15);
        add("books", Mount.FLOOR, small(SoundType.WOOD), 0, 0, 8, 16, 12, 16);
        floor("jars", SoundType.GLASS, 2, 10);
        floor("burlap_sack", SoundType.WOOL, 2, 8);
        floor("burlap_sacks", SoundType.WOOL, 1, 15);
        floor("coiled_rope", SoundType.WOOL, 2, 8);
        for (String n : new String[] {"wicker_basket", "fish_basket", "produce_basket"}) floor(n, SoundType.BAMBOO, 1, 9);
        floor("wooden_bowl", SoundType.WOOD, 2, 4);
        floor("cutting_board", SoundType.WOOD, 2, 2);
        floor("pots_and_pans", SoundType.LANTERN, 2, 8);
        floor("cooking_pot", SoundType.LANTERN, 2, 8);
        floor("open_barrel", SoundType.WOOD, 0, 16);
        floor("clay_pot", SoundType.DECORATED_POT, 4.5, 8);
        floor("clay_pots", SoundType.DECORATED_POT, 1, 10);
        floor("glazed_pots", SoundType.DECORATED_POT, 1, 10);
        floor("cattle_skull", SoundType.BONE_BLOCK, 2, 8);
        floor("wrapped_meat", SoundType.WOOL, 2, 8);
        floor("gourds", SoundType.WOOD, 2, 8);
        floor("honey_jars", SoundType.GLASS, 3, 7);
        floor("old_globe", SoundType.WOOD, 4, 14);
        for (String n : new String[] {"posters", "wall_map", "fishing_lures"}) add(n, Mount.WALL, flat(SoundType.WOOL), 1, 1, 15, 15, 15, 16);
        for (String n : new String[] {"small_shelf", "book_shelf"}) add(n, Mount.WALL, small(SoundType.WOOD), 0, 0, 8, 16, 14, 16);
        add("hanging_knives", Mount.WALL, flat(SoundType.LANTERN), 0, 2, 14, 16, 15, 16);
        add("crossed_oars", Mount.WALL, flat(SoundType.WOOD), 0, 0, 13, 16, 16, 16);
        add("string_lights", Mount.WALL, flat(SoundType.GLASS).lightLevel(s -> 7), 0, 7, 14, 16, 16, 16);
        for (String n : new String[] {"hanging_sausages", "hanging_gourds", "hanging_fish"}) add(n, Mount.CEILING, flat(SoundType.WOOL), 2, 0, 5, 14, 16, 11);
        add("copper_light", Mount.CEILING, small(SoundType.LANTERN).lightLevel(s -> 13), 2, 8, 2, 14, 16, 14);
        for (String n : new String[] {"burlap", "white", "red", "orange", "cyan", "brown"}) add(n + "_awning", Mount.FREE, small(SoundType.WOOL), 0, 8, 1, 16, 14, 16);
        for (String n : new String[] {"metal_roofing", "rusted_metal_roofing"}) add(n, Mount.FREE, metal(MapColor.METAL), 0, 6, 0, 16, 16, 16);
        add("plank_shelf", Mount.FREE, small(SoundType.WOOD), 0, 12, 0, 16, 16, 16);
        floor("tyre_stack", SoundType.WOOL, 1, 15);
        floor("tyre", SoundType.WOOL, 1, 5);
        add("wheel", Mount.WALL, small(SoundType.WOOL), 1, 1, 11, 15, 15, 16);
        add("roller_door", Mount.FREE, metal(MapColor.METAL).noOcclusion(), 0, 0, 12, 16, 16, 14);
        add("roller_box", Mount.FREE, metal(MapColor.METAL).noOcclusion(), 0, 2, 5, 16, 16, 16);
        add("tool_board", Mount.WALL, flat(SoundType.WOOD), 0, 0, 15, 16, 16, 16);
        add("tool_chest", Mount.FLOOR, metal(MapColor.COLOR_RED).noOcclusion(), 1, 0, 4, 15, 15, 16);
        add("fuel_pump", Mount.FLOOR, metal(MapColor.COLOR_RED).noOcclusion(), 2, 0, 4, 14, 16, 12);
        add("fuel_pump_head", Mount.FLOOR, metal(MapColor.QUARTZ).noOcclusion(), 1, 0, 3, 15, 16, 13);
        block("riveted_smokestack", SmokestackBlock::new, metal(MapColor.METAL).noOcclusion());
        block("brick_smokestack", SmokestackBlock::new, Properties.of().mapColor(MapColor.COLOR_RED).strength(2, 6).requiresCorrectToolForDrops().noOcclusion());
        cube("tar", Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.6F).sound(SoundType.HONEY_BLOCK).speedFactor(0.45F).jumpFactor(0.6F));
        for (boolean up : new boolean[] {true, false}) block(up ? "oil_jet" : "oil_spray", p -> new GusherBlock(p, up), Properties.of().mapColor(MapColor.COLOR_BLACK).noCollision().strength(0.2F).sound(SoundType.HONEY_BLOCK).noOcclusion());
        cube("corrugated_metal", metal(MapColor.METAL));
        cube("rusted_corrugated_metal", metal(MapColor.TERRACOTTA_ORANGE));
        cube("red_corrugated_metal", metal(MapColor.TERRACOTTA_RED));
        cube("blue_corrugated_metal", metal(MapColor.TERRACOTTA_CYAN));
        cube("green_corrugated_metal", metal(MapColor.TERRACOTTA_GREEN));
        cube("rusted_metal_grate", metal(MapColor.TERRACOTTA_ORANGE).noOcclusion());
        cube("clay_shingles", Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.25F, 4.2F).requiresCorrectToolForDrops());
        for (String colour : new String[] {"red", "blue", "green"}) {
            block(colour + "_container_wall", p -> new ContainerBlock(p, colour), metal(MapColor.METAL));
            block(colour + "_container_doors", p -> new ContainerBlock.Doors(p, colour), metal(MapColor.METAL));
        }
        for (String n : new String[] {"sooty_plating", "deep_rusted_plating", "rusted_plating", "worn_plating", "riveted_steel_plating", "tread_plate", "red_oxide_plating", "hazard_plating", "white_painted_plating", "yellow_painted_plating", "green_deck_plate", "industrial_blue_plating"}) cube(n, metal(MapColor.METAL));
        for (String n : new String[] {"rebar_concrete", "breeze_block", "cream_plaster", "peeling_plaster", "plaster_brick", "faded_blue_plaster", "faded_green_plaster", "bleached_concrete"}) cube(n, Properties.of().mapColor(MapColor.STONE).strength(2, 6).requiresCorrectToolForDrops());
        cube("weathered_concrete", Properties.of().mapColor(MapColor.STONE).strength(2, 6).requiresCorrectToolForDrops());
        for (String n : new String[] {"rusted_girder", "steel_girder", "yellow_girder", "steel_pipe"}) block(n, RotatedPillarBlock::new, metal(MapColor.METAL).noOcclusion());
        for (String n : new String[] {"steel_strut", "yellow_strut"}) add(n, Mount.FREE, metal(MapColor.METAL).noOcclusion(), 4, 0, 0, 12, 16, 16);
        block("ceramic_insulator", RotatedPillarBlock::new, metal(MapColor.TERRACOTTA_BROWN).noOcclusion());
        block("power_cable", RotatedPillarBlock::new, metal(MapColor.COLOR_BLACK).noOcclusion().noCollision());
        for (String n : new String[] {"steel_bracing", "steel_cross_bracing"}) add(n, Mount.FREE, metal(MapColor.METAL).noOcclusion(), 6.5, 0, 0, 9.5, 16, 16);
        add("steel_guardrail", Mount.FREE, metal(MapColor.METAL).noOcclusion(), 0, 0, 0, 16, 16, 2);
        add("crane_hook", Mount.CEILING, metal(MapColor.METAL).noOcclusion(), 3, 1, 6, 11, 16, 10);
        add("warning_lamp", Mount.FLOOR, metal(MapColor.METAL).noOcclusion().lightLevel(s -> 9), 0, 0, 0, 16, 15, 16);
        block("rung_ladder", Rungs::new, metal(MapColor.METAL).noOcclusion());
        cube("steel_lattice", metal(MapColor.METAL).noOcclusion());
        for (String n : new String[] {"orange_hull", "white_hull"}) {
            Properties hull = Properties.of().mapColor(n.startsWith("o") ? MapColor.COLOR_ORANGE : MapColor.QUARTZ).strength(1.5F, 3).sound(SoundType.WOOD);
            cube(n, hull);
            block(n + "_stairs", p -> new StairBlock(Blocks.STONE.defaultBlockState(), p), hull);
            block(n + "_slab", SlabBlock::new, hull);
        }
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + WindcatcherVillages.ID))
            .icon(() -> new ItemStack(TAB.get(9).get())).displayItems((where, out) -> TAB.forEach(i -> out.accept(i.get()))).build());
    }

    /** An ordinary ladder in steel. */
    private static final class Rungs extends LadderBlock {
        Rungs(Properties properties) {
            super(properties);
        }
    }

    private static void floor(String name, SoundType sound, double inset, double height) {
        add(name, Mount.FLOOR, small(sound), inset, 0, inset, 16 - inset, height, 16 - inset);
    }

    private static void add(String name, Mount mount, Properties properties, double x0, double y0, double z0, double x1, double y1, double z1) {
        block(name, p -> new DecorBlock(p, mount, x0, y0, z0, x1, y1, z1), properties);
    }

    private static void cube(String name, Properties properties) {
        block(name, Block::new, properties);
    }

    private static void block(String name, Function<Properties, Block> make, Properties properties) {
        TAB.add(ITEMS.registerSimpleBlockItem(name, BLOCKS.registerBlock(name, make, () -> properties)));
    }

    private static BlockBehaviour.Properties small(SoundType sound) {
        return Properties.of().strength(0.4F).sound(sound).noOcclusion();
    }

    private static BlockBehaviour.Properties flat(SoundType sound) {
        return Properties.of().noCollision().strength(0.1F).sound(sound).noOcclusion();
    }

    private static BlockBehaviour.Properties metal(MapColor colour) {
        return Properties.of().mapColor(colour).strength(2.5F, 6).sound(SoundType.COPPER).requiresCorrectToolForDrops();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    private Decor() {}
}
