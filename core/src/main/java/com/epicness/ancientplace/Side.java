package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

/** Four corners of a square centered on the market. */
enum Side {
    SOUTH(0, -BASE_DISTANCE), WEST(-BASE_DISTANCE, 0), NORTH(0, BASE_DISTANCE), EAST(BASE_DISTANCE, 0);

    static final Side[] ALL = values();
    final int x, y, forwardX, forwardY;

    Side(int x, int y) {
        this.x = x;
        this.y = y;
        forwardX = -Integer.signum(x);
        forwardY = -Integer.signum(y);
    }

    // Sectors run counterclockwise from the right edge when facing the market.
    Side destination(int sector) {
        return ALL[(ordinal() + 3 - sector) % 4];
    }

    int sector(Side to) {
        return (ordinal() + 3 - to.ordinal()) & 3;
    }

    int sector(float px, float py) {
        float across = (px - x) * forwardY - (py - y) * forwardX;
        float in = Math.max(0, (px - x) * forwardX + (py - y) * forwardY);
        if (Math.abs(across) * Math.sqrt(3) <= in) return 1;
        return across > 0 ? 0 : 2;
    }

    boolean inDefenceArea(float px, float py) {
        float dx = px - x, dy = py - y;
        int outer = Rules.BASE_RADIUS + Rules.WALL_MARGIN;
        return dx * forwardX + dy * forwardY >= 0 && dx * dx + dy * dy <= outer * outer;
    }

    boolean placementArea(float px, float py) {
        float dx = px - x, dy = py - y;
        return dx * forwardX + dy * forwardY >= 0 && dx * dx + dy * dy <= Rules.BASE_RADIUS * Rules.BASE_RADIUS;
    }

    int wallSector(float px, float py) {
        float dx = px - x, dy = py - y;
        int inner = Rules.BASE_RADIUS - Rules.WALL_MARGIN;
        return inDefenceArea(px, py) && dx * dx + dy * dy >= inner * inner ? sector(px, py) : -1;
    }

    boolean blocksCampfire(float px, float py) {
        if (Campfire.overlaps(px, py, x, y, 55 * MAP_SCALE)) return true;
        float dx = px - x, dy = py - y;
        float in = dx * forwardX + dy * forwardY;
        float across = dx * forwardY - dy * forwardX;
        if (in >= 0 && Math.abs(Math.sqrt(dx * dx + dy * dy) - BASE_RADIUS) < CAMP_SOLID + 2) return true;
        if (Campfire.overlaps(px, py, x + BASE_RADIUS * forwardY, y - BASE_RADIUS * forwardX, 2)
            || Campfire.overlaps(px, py, x - BASE_RADIUS * forwardY, y + BASE_RADIUS * forwardX, 2)) return true;
        if (in < CAMP_SOLID && in > -BASE_RADIUS - CAMP_SOLID
            && Math.abs(Math.abs(across) - BASE_RADIUS) < CAMP_SOLID + 2) return true;
        if (Math.abs(in + BASE_RADIUS) < CAMP_SOLID + 2 && Math.abs(across) < BASE_RADIUS + CAMP_SOLID) return true;
        for (int sector = 0; sector < 3; sector++) {
            Side to = destination(sector);
            if (Campfire.overlaps(px, py, gateX(to), gateY(to), ROAD_HALF + FOOTPRINT)) return true;
        }
        return false;
    }

    double angle(float sector) {
        return Math.atan2(forwardY, forwardX) + (sector - 1) * Math.PI / 3;
    }

    float gateX(Side to) {
        return x + Rules.BASE_RADIUS * (float)Math.cos(angle(sector(to)));
    }

    float gateY(Side to) {
        return y + Rules.BASE_RADIUS * (float)Math.sin(angle(sector(to)));
    }
}
