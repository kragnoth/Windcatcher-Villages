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
    CAP_POND("cap_pond", "capwood_hollow", 9, 22),
    CAP_GREAT("cap_great", "capwood_hollow", 14, 22),
    CAP_HOUSE("cap_house", "capwood_hollow", 12, 18),
    WASTE_STACK("waste_stack", "leaning_stack", 14, 58),
    WASTE_TOWER("waste_tower", "gutted_tower", 13, 48),
    WASTE_MAST("waste_mast", "relay_mast", 14, 60),
    WASTE_CONTAINER("waste_container", "lost_containers", 9, 9),
    WASTE_SCRAP("waste_scrap", "scrap_heap", 8, 10),
    WASTE_GARAGE("waste_garage", "roadside_garage", 16, 18),
    WASTE_CAMP("waste_camp", "trader_camp", 12, 14);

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
