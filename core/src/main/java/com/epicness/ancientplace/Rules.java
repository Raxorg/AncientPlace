package com.epicness.ancientplace;

/** Confirmed rules first. Keep experimental values below them. */
final class Rules {
    static final int HZ = 30;
    static final int CYCLE = 24 * HZ, LIMIT = 25 * CYCLE;
    static final int WALL = 100, START_GOLD = 5, INCOME = 4;
    static final Card[] RECRUITS = {Card.BIRD, Card.FISH, Card.FROG};
    static final int[] CASTLE_LANES = {2, 1, 1, 0}; // Left, middle, middle, right.
    static final int BAG_SIZE = 25, HAND = 4, MAX_REPLACEMENTS = 2;
    static final int TREE_PERIOD = 2 * CYCLE;
    static final int START_CAP = 5, HOUSE_CAP = 3, OFFERS = 4;
    static final Card[] SHOP_POOL = {Card.HOUSE, Card.TREE, Card.STICKMAN, Card.HORSE, Card.CANNON,
        Card.GOLEM, Card.DRAGON, Card.TOWER, Card.WINDMILL};
    static final int SHOP_MIN = 4 * HZ, SHOP_MAX = 7 * HZ;

    // Playtest values
    static final float MAP_SCALE = 1.5f;
    static final int ROAD_HALF = (int)(34 * MAP_SCALE);
    static final int BASE_RADIUS = (int)(270 * MAP_SCALE), BASE_DISTANCE = (int)(740 * MAP_SCALE);
    static final int SITES_PER_SECTOR = 5;
    static final int CHEST_CYCLES = 3;
    static final int RADIUS = 92, CAPTURE = 12 * HZ, DECAY = 1, PAYOUT = 2;
    static final int HP_POINTS = 1, KILL_POINTS = 1, CHEST_POINTS = 5;
    static final int DISPATCH = 12, DETECTION = 112, REACH = 32;
    static final int FOOTPRINT = 13, CREATURE_SIZE = 26, GRID_CELL = 64;
    static final int HOP_TICKS = 8, HOP_CYCLE = 12, RECOIL_TICKS = 5;
    static final int LANE_WIDTH = ROAD_HALF - FOOTPRINT;
    static final int AI_FIRST = HZ, AI_INTERVAL = 2 * HZ;
    static final int BUILDER_WAVE = 3, OPPORTUNIST_SWITCH = 6 * HZ, EXPOSED_DEFENDERS = 1;
    static final int COUNTER_DAMAGE = 4;
    static final int EQUIP_REACH = 36;
    static final int PICKAXE_COST = 2, MINING_INCOME = 2;
    static final int[] FRUSTRATION_CHANCE = {10, 20, 30, 40, 50};
    static final int WALL_MARGIN = 72, TOWER_DAMAGE = 3, TOWER_INTERVAL = HZ, TOWER_FLIGHT = 9;
    static final int WINDMILL_INCOME = 1;
    static final int SIEGE_SWINGS = 4;
    static final int[] PRESET = {
        3, 3, 3, 4, 2, // Bird, fish, frog, house, tree
        2, 1, 1, 1, 1, 1, 1, 1, 1 // Stickman, sword, horse, cannon, golem, dragon, tower, windmill, pickaxe
    };

    private Rules() {}
}
