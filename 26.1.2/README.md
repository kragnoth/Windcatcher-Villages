# Windcatcher Villages

Minecraft 26.1.2, NeoForge 26.1.2 (Java 25). The 1.21.1 version is on the `main` branch. Adds two village types and a scatter of ruins that generate as chunks load.

| Structure | Biomes | Centre |
|---|---|---|
| `windcatcher_villages:windcatcher_village` | desert, badlands, Basins tan basin | copper stepwell |
| `windcatcher_villages:capwood_hollow` | swamp, old growth taigas, mushroom fields, Umber Fen (Banded Basins) | glowing pond |

Ruins, in desert, badlands and the dry Banded Basins biomes. They keep clear of villages and of each other.

| Structure | What it is |
|---|---|
| `leaning_stack` | leaning chimney, steps round the outside to a store under the rim |
| `gutted_tower` | block of floors with a corner sheared off, stairs inside |
| `relay_mast` | lattice mast with a ladder, and a camp at its foot |
| `lost_containers` | half-sunk shipping containers |
| `scrap_heap` | bent plating, a fallen beam and drums |
| `roadside_garage` | filling station with a workshop, and a trader camping on the canopy |
| `trader_camp` | walled camp with a trader, a fire and a container |
| `open_quarry` | pit about 110 blocks across, down to deepslate, with ore veins in the walls, a ramp all the way down and ladders |

The three tall ones come about every 320 blocks, wrecks every 130, garages and camps every 420, quarries every 1,000, less often
where the ground does not suit. With
[Rust & Rebar](https://github.com/kragnoth/rust-and-rebar) installed they are built from its blocks, without it from vanilla ones.

## Try it

- `/locate structure windcatcher_villages:windcatcher_village`
- `/windcatcher build wind_tower [seed]` builds one design where you stand
- `/windcatcher gallery [seed]` builds four of every design in rows (about 140 by 550 blocks)

## Change it

- Colours, blocks, distances and biomes: edit `tools/gen_data.py`, then run it.
- Building shapes: `build/WindBuilder.java`, `build/CapBuilder.java`, `build/WasteBuilder.java`.
- Blocks from another mod: give a palette entry a `prefer` block; `state` is used when that mod is missing.
- Village layout: `world/VillageStructure.java`. Terrain blending: `world/BuildingPiece.java`.

## Check it without opening the game

    ./gradlew runWorldcheck -Pseed=9
    ./gradlew runWorldcheck -Pcheck=gallery
    cd build/worldcheck && python3 ../../tools/render.py windcatcher_village.vox.gz out.png --scale 5
    python3 ../../tools/check_doors.py gallery.vox.gz

Add `-Pcheck=windcatcher_villages:capwood_hollow` to check one village type. Building: `./gradlew build`, jar in `build/libs`.

`-Pbasins` checks villages inside the companion biome mod's world (`-Pbasins=<folder>` for one kept elsewhere). It expects that project next to this one, as
`../biomes` ([Banded Basins](https://github.com/kragnoth/Banded-Basins), its `26.1.2` branch), already built. Nothing else here depends on it.

`-Pcheck=many` builds twelve of every ruin and checks each block: held up, joined to its neighbours, lights and ladders on a
surface, nothing floating, every barrel within reach. `many` plus a name, such as `manystack`, does one kind.
`-Prust=<path to jar>` runs any check with Rust & Rebar installed.

Pictures are in `docs/renders`. They were drawn from the 1.21.1 version; the buildings are the same.
