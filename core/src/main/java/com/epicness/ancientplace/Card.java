package com.epicness.ancientplace;

/** Provisional gold prices. */
enum Card {
    BIRD(2), FISH(2), FROG(1);

    final int cost;

    Card(int cost) {
        this.cost = cost;
    }
}
