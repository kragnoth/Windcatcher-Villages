# Windcatcher Villages

Minecraft 26.1.2, NeoForge 26.1.2 (Java 25). The 1.21.1 version is on the `main` branch. Adds two village types that generate as chunks load.

| Structure | Biomes | Centre |
|---|---|---|
| `windcatcher_villages:windcatcher_village` | desert, badlands, Basins tan basin | copper stepwell |
| `windcatcher_villages:capwood_hollow` | swamp, old growth taigas, mushroom fields, Umber Fen (Banded Basins) | glowing pond |

## Try it

- `/locate structure windcatcher_villages:windcatcher_village`
- `/windcatcher build wind_tower [seed]` builds one design where you stand
- `/windcatcher gallery [seed]` builds four of every design in rows (about 140 by 250 blocks)

## Change it

- Colours, blocks, distances and biomes: edit `tools/gen_data.py`, then run it.
- Building shapes: `build/WindBuilder.java`, `build/CapBuilder.java`.
- Village layout: `world/VillageStructure.java`. Terrain blending: `world/BuildingPiece.java`.

## Check it without opening the game

    ./gradlew runWorldcheck -Pseed=9
    ./gradlew runWorldcheck -Pcheck=gallery
    cd build/worldcheck && python3 ../../tools/render.py windcatcher_village.vox.gz out.png --scale 5
    python3 ../../tools/check_doors.py gallery.vox.gz

Add `-Pcheck=windcatcher_villages:capwood_hollow` to check one village type. Building: `./gradlew build`, jar in `build/libs`.

`-Pbasins` checks villages inside the companion biome mod's world. It expects that project next to this one, as
`../biomes` ([Banded Basins](https://github.com/kragnoth/Banded-Basins), its `26.1.2` branch), already built. Nothing else here depends on it.

Pictures are in `docs/renders`. They were drawn from the 1.21.1 version; the buildings are the same.
