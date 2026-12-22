# MadJeff villages

Minecraft 1.21.1, NeoForge 21.1. Adds two village types that generate as chunks load.

| Structure | Biomes | Centre |
|---|---|---|
| `madjeff:windcatcher_village` | desert, badlands, Basins tan basin | copper stepwell |
| `madjeff:capwood_hollow` | swamp, old growth taigas, mushroom fields | glowing pond |

## Try it

- `/locate structure madjeff:windcatcher_village`
- `/madjeff build wind_tower [seed]` builds one design where you stand
- `/madjeff gallery [seed]` builds four of every design in rows (about 140 by 250 blocks)

## Change it

- Colours, blocks, distances and biomes: edit `tools/gen_data.py`, then run it.
- Building shapes: `build/WindBuilder.java`, `build/CapBuilder.java`.
- Village layout: `world/VillageStructure.java`. Terrain blending: `world/BuildingPiece.java`.

## Check it without opening the game

    ./gradlew runWorldcheck -Pseed=9
    ./gradlew runWorldcheck -Pcheck=gallery
    cd build/worldcheck && python3 ../../tools/render.py windcatcher_village.vox.gz out.png --scale 5
    python3 ../../tools/check_doors.py gallery.vox.gz

Add `-Pcheck=madjeff:capwood_hollow` to check one village type. Building: `./gradlew build`, jar in `build/libs`.

`-Pbasins` checks villages inside the companion biome mod's world. It expects that project next to this one, as
`../biomes`, already built. Nothing else here depends on it.

Pictures are in `docs/renders`.
