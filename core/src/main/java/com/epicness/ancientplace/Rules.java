package com.epicness.ancientplace;

/** Confirmed rules first. Keep experimental values below them. */
final class Rules {
    static final int HZ = 30;
    static final int CYCLE = 24 * HZ, LIMIT = 25 * CYCLE;
    static final int WALL = 100, INCOME = 4;
    static final int HAND = 4, REDRAWS = 2;

    // Playtest values
    static final int START_CAP = 4;
    static final int DISPATCH = 12, REACH = 32;
    static final int AI_FIRST = HZ, AI_INTERVAL = 2 * HZ;
    static final int HEALTH = 12, DAMAGE = 3, COUNTER_DAMAGE = 4;
    static final int SIEGE_SWINGS = 4;
    static final int[] PRESET = {8, 8, 9}; // bird, fish, frog

    private Rules() {}
}
