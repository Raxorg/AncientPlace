package com.epicness.ancientplace;

/** Compass positions in world units. South is the temporary player faction. */
enum Side {
    SOUTH(0, -210), WEST(-495, 0), NORTH(0, 210), EAST(495, 0);

    static final Side[] ALL = values();
    static final int HALF_WIDTH = 100, HALF_HEIGHT = 46;
    final int x, y;

    Side(int x, int y) {
        this.x = x;
        this.y = y;
    }

    float gateDistance(Side other) {
        float dx = other.x - x, dy = other.y - y;
        return (float)Math.sqrt(dx * dx + dy * dy)
            / Math.max(Math.abs(dx) / HALF_WIDTH, Math.abs(dy) / HALF_HEIGHT);
    }
}
