package com.kragnoth.windcatcher.build;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

public final class Buildings {
    /** Draws a whole building. Everything random comes from {@code seed}. */
    public static Canvas draw(Kind kind, long seed, int variant, Palette palette, Direction localWind) {
        Canvas canvas = new Canvas(palette, seed);
        RandomSource random = RandomSource.create(seed);
        WindBuilder wind = new WindBuilder(canvas, random, variant, localWind);
        WasteBuilder waste = new WasteBuilder(canvas, random, variant, kind.pad);
        switch (kind) {
            case STEPWELL -> wind.stepwell();
            case WIND_LANDMARK -> wind.landmark();
            case WIND_TOWER -> wind.tower();
            case WIND_HUT -> wind.hut();
            case WASTE_STACK -> waste.stack();
            case WASTE_TOWER -> waste.tower();
            case WASTE_MAST -> waste.mast();
            case WASTE_CONTAINER -> waste.containers();
            case WASTE_SCRAP -> waste.scrap();
            case WASTE_GARAGE -> waste.garage();
            case WASTE_CAMP -> waste.traderCamp();
            case WASTE_ODDITY -> waste.oddity();
            case WASTE_PUMP -> waste.pumpingStation();
            case WASTE_SPOUT -> waste.spout();
            case WASTE_SHIP -> waste.ship();
            case WASTE_PYLON -> waste.pylon();
            case WASTE_SUBSTATION -> waste.substation();
            case WASTE_RIG -> waste.rig();
            case WASTE_SEEP -> waste.seep();
        }
        if (kind.getSerializedName().startsWith("waste_")) canvas.settle();
        canvas.join();
        return canvas;
    }

    private Buildings() {}
}
