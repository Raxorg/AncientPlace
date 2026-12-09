package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Site {
    final int sector;
    final float x, y;
    Card type;
    int remaining = PRODUCTION_PERIOD;
    int cooldown;

    float productionProgress() {
        return 1 - remaining / (float)PRODUCTION_PERIOD;
    }

    boolean produces() { return type != null && type.producer(); }
    int defenseDamage() { return type == null ? 0 : type.defenseDamage(); }

    Site(Side side, int index) {
        sector = index / SITES_PER_SECTOR;
        int slot = index % SITES_PER_SECTOR;
        // Two inner plots and three outer plots leave room for the wall and gate.
        float radius = BASE_RADIUS * (slot < 2 ? .46f : .76f);
        double angle = side.angle(sector) + Math.toRadians(slot < 2 ? slot * 30 - 15 : (slot - 3) * 19);
        x = side.x + radius * (float)Math.cos(angle);
        y = side.y + radius * (float)Math.sin(angle);
    }
}
