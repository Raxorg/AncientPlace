package com.epicness.ancientplace;

/** Confirmed rules first. Keep experimental values below them. */
final class Rules {
    static final int HZ = 30;
    static final int CYCLE = 24 * HZ, LIMIT = 25 * CYCLE;
    static final int WALL = 100, START_GOLD = 5, INCOME = 4;
    static final Card[] RECRUITS = {Card.BIRD, Card.FISH, Card.FROG};
    static final int[] CASTLE_LANES = {2, 1, 0, 2, 1, 0, 1}; // Two per side, three down the middle.
    static final int BAG_SIZE = 25, HAND = 4, MAX_REPLACEMENTS = 2;
    static final int TREE_PERIOD = CYCLE * 13 / 10;
    static final int START_CAP = 12, HOUSE_CAP = 4, OFFERS = 4;
    static final Card[] SHOP_POOL = {Card.HOUSE, Card.TREE, Card.STICKMAN, Card.HORSE, Card.CANNON,
        Card.GOLEM, Card.DRAGON, Card.TOWER, Card.WINDMILL};
    static final int SHOP_MIN = 4 * HZ, SHOP_MAX = 7 * HZ;

    // Playtest values
    static final float MAP_SCALE = 1.5f;
    static final int ROAD_HALF = (int)(36 * MAP_SCALE);
    static final int BASE_RADIUS = (int)(270 * MAP_SCALE), BASE_DISTANCE = (int)(740 * MAP_SCALE);
    static final int SITES_PER_SECTOR = 5;
    static final int CHEST_CYCLES = 3;
    static final int RADIUS = 92, CAPTURE = 12 * HZ, DECAY = 1, PAYOUT = 2;
    static final int HP_POINTS = 1, KILL_POINTS = 1, CHEST_POINTS = 5;
    static final int DISPATCH = 12, DETECTION = 224, MELEE_GAP = 6;
    static final int FOOTPRINT = 16, CAVALRY_FOOTPRINT = 18, CREATURE_SIZE = 26, GRID_CELL = 64;
    static final int HOP_TICKS = 14, HOP_CYCLE = 24, RECOIL_TICKS = 5;
    static final int TONGUE_TICKS = 6, TONGUE_EXTEND = 2;
    static final int LUNGE_TICKS = 9, LUNGE_WINDUP = 4, DEFENSE_PULSE_TICKS = 8, SKULL_TICKS = 36;
    static final float LARGE_CREATURE_SCALE = 1.5f;
    static final int LANE_WIDTH = ROAD_HALF - FOOTPRINT;
    static final int AI_FIRST = HZ, AI_INTERVAL = 2 * HZ;
    static final int BUILDER_WAVE = 3, OPPORTUNIST_SWITCH = 6 * HZ, EXPOSED_DEFENDERS = 1;
    static final int COUNTER_DAMAGE = 4;
    static final int EQUIP_REACH = 36;
    static final int STICKMAN_SWORD_DAMAGE = 3, SWORD_DAMAGE = 1;
    static final int WALL_MARGIN = 72, TOWER_DAMAGE = 3, TOWER_INTERVAL = HZ;
    static final int TOWER_RADIUS = 120, SENTINEL_RADIUS = 240, DEFENSE_SHOT_SPEED = 420;
    static final int CANNON_RANGE = 104, AIRSHIP_RANGE = 88, CANNON_SHOT_SPEED = 300, AIRSHIP_SHOT_SPEED = 360;
    static final int CAMP_HEAL = 144, CAMP_DURATION = 12 * HZ, CAMP_HEAL_AMOUNT = 2;
    static final int WHEAT_HEAL = 20;
    static final int BATTLEFIELD_EDGE = BASE_DISTANCE + (int)(300 * MAP_SCALE);
    static final int WINDMILL_INCOME = 1;

    private Rules() {}
}
