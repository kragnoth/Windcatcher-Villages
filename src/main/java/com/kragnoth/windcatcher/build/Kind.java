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
    CAP_HOUSE("cap_house", "capwood_hollow", 12, 18);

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

    /** The structure whose palette this building uses by default. */
    public ResourceKey<Structure> home() {
        return ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(WindcatcherVillages.ID, home));
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
