package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Building {
    final Card type;
    final int x, y;
    int remaining = TREE_PERIOD;

    Building(Side side, int slot, Card type) {
        this.type = type;
        x = side.x + (slot < 2 ? -69 : 69);
        y = side.y + (slot % 2 == 0 ? -22 : 22);
    }
}
