package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Faction {
    final Side side;
    int hp = WALL, gold = INCOME, incoming;

    Faction(Side side) {
        this.side = side;
    }

    boolean alive() {
        return hp > 0;
    }

    int score() {
        return hp;
    }
}
