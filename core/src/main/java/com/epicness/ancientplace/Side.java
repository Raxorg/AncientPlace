package com.epicness.ancientplace;

/** Compass positions in world units. South is the temporary player faction. */
enum Side {
    SOUTH(0, -630), WEST(-1485, 0), NORTH(0, 630), EAST(1485, 0);

    static final Side[] ALL = values();
    static final int HALF_WIDTH = 100, HALF_HEIGHT = 46;
    final int x, y;

    Side(int x, int y) {
        this.x = x;
        this.y = y;
    }
}
