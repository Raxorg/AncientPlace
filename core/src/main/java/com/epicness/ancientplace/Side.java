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

    boolean creaturePlacementArea(float px, float py) {
        float dx = px - x, dy = py - y;
        float in = dx * forwardX + dy * forwardY;
        float across = dx * forwardY - dy * forwardX;
        return in >= 0 ? placementArea(px, py) : in >= -BASE_RADIUS && Math.abs(across) <= BASE_RADIUS;
    }

    double angle(float sector) {
        return Math.atan2(forwardY, forwardX) + (sector - 1) * Math.PI / 3;
    }

    float gateX(Side to) {
        int direction = destination(1) == to ? forwardX : x == 0 ? Integer.signum(to.x) : 0;
        return x + Rules.BASE_RADIUS * direction;
    }

    float gateY(Side to) {
        int direction = destination(1) == to ? forwardY : y == 0 ? Integer.signum(to.y) : 0;
        return y + Rules.BASE_RADIUS * direction;
    }
}
