package com.kragnoth.windcatcher.build;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

public final class Buildings {
    /** Draws a whole building. Everything random comes from {@code seed}. */
    public static Canvas draw(Kind kind, long seed, int variant, Palette palette, Direction localWind) {
        Canvas canvas = new Canvas(palette, seed);
        RandomSource random = RandomSource.create(seed);
        WindBuilder wind = new WindBuilder(canvas, random, variant, localWind);
        CapBuilder cap = new CapBuilder(canvas, random, variant);
        switch (kind) {
            case STEPWELL -> wind.stepwell();
            case WIND_LANDMARK -> wind.landmark();
            case WIND_TOWER -> wind.tower();
            case WIND_HUT -> wind.hut();
            case CAP_POND -> cap.pond();
            case CAP_GREAT -> cap.great();
            case CAP_HOUSE -> cap.house();
        }
        return canvas;
    }

    private Buildings() {}
}
