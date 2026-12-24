package com.kragnoth.windcatcher.build;

import com.kragnoth.windcatcher.WindcatcherVillages;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Every building the generator knows. {@code pad} is the flat radius it needs, {@code height} the most it can rise. */
public enum Kind implements StringRepresentable {
    STEPWELL("stepwell", "windcatcher_village", 10, 9),
    WIND_LANDMARK("wind_landmark", "windcatcher_village", 14, 36),
    WIND_TOWER("wind_tower", "windcatcher_village", 7, 32),
    WIND_HUT("wind_hut", "windcatcher_village", 6, 16),
    WASTE_STACK("waste_stack", "leaning_stack", 14, 58),
    WASTE_TOWER("waste_tower", "gutted_tower", 18, 46),
    WASTE_MAST("waste_mast", "relay_mast", 14, 60),
    WASTE_CONTAINER("waste_container", "lost_containers", 11, 14),
    WASTE_SCRAP("waste_scrap", "scrap_heap", 11, 14),
    WASTE_GARAGE("waste_garage", "roadside_garage", 16, 18),
    WASTE_CAMP("waste_camp", "trader_camp", 12, 14),
    WASTE_ODDITY("waste_oddity", "roadside_oddity", 9, 13),
    WASTE_PUMP("waste_pump", "lost_pumping_station", 15, 46),
    WASTE_SPOUT("waste_spout", "oil_spout", 14, 26),
    WASTE_SEEP("waste_seep", "oil_seep", 9, 13),
    WASTE_RIG("waste_rig", "stranded_rig", 19, 54),
    WASTE_SHIP("waste_ship", "stranded_ship", 27, 33),
    WASTE_PYLON("waste_pylon", "dead_pylon", 10, 44),
    WASTE_SUBSTATION("waste_substation", "substation", 17, 22);

    public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

    private final String name;
    private final String home;
    public final int pad;
    public final int height;

    Kind(String name, String home, int pad, int height) {
        this.name = name;
        this.home = home;
        this.pad = pad;
        this.height = height;
    }

    /** Whether the landscape stays as it is, so that the building sticks out of whatever dune or slope it stands in. */
    public boolean wild() {
        return this == WASTE_PYLON || this == WASTE_CONTAINER || this == WASTE_SCRAP;
    }

    /** Loot table for this building's containers. */
    public String store() {
        return name.startsWith("waste_") ? "chests/wasteland_cache" : "chests/village_store";
    }

    /** The structure whose palette this building uses by default. */
    public ResourceKey<Structure> home() {
        return ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(WindcatcherVillages.ID, home));
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
