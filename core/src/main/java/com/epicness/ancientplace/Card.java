package com.epicness.ancientplace;

/** Playtest stats in gold, units per second, ticks per attack and damage per wall hit. */
enum Card {
    BIRD(2, 61, 26, 2), FISH(2, 46, 30, 3), FROG(2, 51, 28, 1),
    HOUSE(1, 0, 0, 0), TREE(3, 0, 0, 0);

    final int cost, speed, interval, siege;

    Card(int cost, int speed, int interval, int siege) {
        this.cost = cost;
        this.speed = speed;
        this.interval = interval;
        this.siege = siege;
    }

    boolean building() {
        return this == HOUSE || this == TREE;
    }

    boolean beats(Card other) {
        return this == BIRD && other == FISH || this == FISH && other == FROG || this == FROG && other == BIRD;
    }
}
