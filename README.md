# Windcatcher Villages

Minecraft 26.1.2, NeoForge 26.1.2 (Java 25). The 1.21.1 version is on the `main` branch. Adds windcatcher villages, their furniture and building blocks, and a wasteland of ruins that generate as
chunks load.

`windcatcher_villages:windcatcher_village` stands in deserts, badlands and the Tan Basin of Banded Basins, around a copper stepwell.

Ruins, in desert, badlands and the dry Banded Basins biomes. They keep clear of villages and of each other.

| Structure | What it is |
|---|---|
| `stranded_ship` | container ship with a broken back, open from the hold up to the bridge |
| `stranded_rig` | oil platform that the sea has left behind |
| `lost_pumping_station` | derrick over a well, with its shed and tanks |
| `leaning_stack` | leaning chimney, steps round the outside to a store under the rim |
| `gutted_tower` | grand old hotel whose back has fallen in, with sand in the lobby, painted rooms and stairs inside |
| `relay_mast` | lattice mast with a ladder, and a camp at its foot |
| `dead_pylon`, `substation` | power lines that run on across the country, a pylon every 48 blocks |
| `oil_spout`, `oil_seep` | oil coming up by itself |
| `roadside_garage` | workshop with roller doors, a pit and two pumps |
| `trader_camp` | walled camp with a trader, a fire and a container |
| `roadside_oddity` | something silly to stop for |
| `lost_containers` | shipping containers going under in the sand |
| `scrap_heap` | ribs of a hall, a burst tank or a piece of crane |
| `open_quarry` | pit about 110 blocks across, down to deepslate, with ore veins in the walls, a ramp all the way down and ladders |

Everything is built from blocks that come with the mod. With [Rust & Rebar](https://github.com/kragnoth/rust-and-rebar) installed some
details use its blocks as well.

## Try it

- `/locate structure windcatcher_villages:windcatcher_village`
- `/windcatcher build wind_tower [seed]` builds one design where you stand
- `/windcatcher gallery [seed]` builds four of every design in rows (about 140 by 700 blocks)

## Change it

- Colours, blocks, distances and biomes: edit `tools/gen_data.py`, then run it.
- Building shapes: `build/WindBuilder.java`, `build/WasteBuilder.java`, furnishings `build/Dressing.java`.
- Blocks that come with the mod: `block/Decor.java` and `tools/gen_blocks.py`.
- Recipes for the plain building blocks: `python3 tools/gen_recipes.py <minecraft version>`; `-Pcheck=recipes` tells whether the game loads them all. Everything without a recipe is only found in ruins and villages.
- Blocks from another mod: give a palette entry a `prefer` block; `state` is used when that mod is missing.
- Village layout: `world/VillageStructure.java`. Power lines: `world/LinePlacement.java`. Terrain blending: `world/BuildingPiece.java`.

## Check it without opening the game

    ./gradlew runWorldcheck -Pseed=9
    ./gradlew runWorldcheck -Pcheck=gallery
    cd build/worldcheck && python3 ../../tools/render.py windcatcher_village.vox.gz out.png --scale 5
    python3 ../../tools/check_doors.py gallery.vox.gz

Add `-Pcheck=windcatcher_villages:stranded_ship` to check one structure. Building: `./gradlew build`, jar in `build/libs`.

`-Pbasins` checks villages inside the companion biome mod's world (`-Pbasins=<folder>` for one kept elsewhere). It expects that project next to this one, as
`../biomes` ([Banded Basins](https://github.com/kragnoth/Banded-Basins), its `26.1.2` branch), already built. Nothing else here depends on it.

`-Pcheck=many` builds twelve of every ruin and checks each block: held up, joined to its neighbours, lights and ladders on a
surface, nothing floating, every barrel within reach. `many` plus a name, such as `manystack`, does one kind.
`-Prust=<path to jar>` runs any check with Rust & Rebar installed.

`-Pcheck=line` prints the power lines round the middle of the world, `-Pcheck=findsscrap_heap` audits six of one structure where they generated.

## Credits

Furniture, clutter and several building blocks come from [Dusty Decorations](https://github.com/Mhaks02/DustyDecorations) by Flint Mischiff,
Redkoopa and Mhaks, used under the MIT License (`DUSTY_DECORATIONS_LICENSE.txt` in the jar). Containers and steel are from Rust & Rebar.
