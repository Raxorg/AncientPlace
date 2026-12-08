package com.epicness.ancientplace;

/** Confirmed rules first. Keep experimental values below them. */
final class Rules {
    static final int HZ = 30;
    static final int CYCLE = 24 * HZ, LIMIT = 25 * CYCLE;
    static final int WALL = 100, INCOME = 4;
    static final int HEALTH = 24;
    static final Card[] RECRUITS = {Card.BIRD, Card.FISH, Card.FROG};
    static final int BAG_SIZE = 25, HAND = 4, MAX_REPLACEMENTS = 2;
    static final int TREE_PERIOD = 2 * CYCLE;
    static final int START_CAP = 5, HOUSE_CAP = 3, OFFERS = 4;
    static final Card[] SHOP_POOL = {Card.HOUSE, Card.TREE};
    static final int SHOP_MIN = 4 * HZ, SHOP_MAX = 7 * HZ;

    // Playtest values
    static final float MAP_SCALE = 1.5f;
    static final int MARKET_RADIUS = (int)(218 * MAP_SCALE), ROAD_HALF = (int)(34 * MAP_SCALE);
    static final int BASE_RADIUS = (int)(270 * MAP_SCALE), BASE_DISTANCE = (int)(740 * MAP_SCALE);
    static final int SITES_PER_SECTOR = 5;
    static final int CHEST_CYCLES = 3;
    static final int RADIUS = 46, CAPTURE = 7 * HZ, DECAY = 1, PAYOUT = 2;
    static final int HP_POINTS = 1, KILL_POINTS = 1, CHEST_POINTS = 5;
    static final int DISPATCH = 12, DETECTION = 112, REACH = 32;
    static final int AI_FIRST = HZ, AI_INTERVAL = 2 * HZ;
    static final int DAMAGE = 3, COUNTER_DAMAGE = 4;
    static final int SIEGE_SWINGS = 4;
    static final int[] PRESET = {6, 6, 7, 2, 4}; // bird, fish, frog, house, tree

    private Rules() {}
}
