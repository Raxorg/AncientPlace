package com.epicness.ancientplace;

/** Playtest stats use gold, HP, world units per second and 30 ticks per second. */
enum Card {
    // Creatures list cost, HP, speed, melee damage, attack interval and wall damage.
    BIRD("bird", "Counters fish", 1, 24, 61, 3, 26, 2),
    FISH("fish", "Counters frogs", 1, 24, 46, 3, 30, 3),
    FROG("frog", "Counters birds", 1, 24, 51, 3, 28, 1),
    HOUSE("house", "+3 housing", 2, Kind.BUILDING),
    TREE("tree", "Recruits birds", 3, Kind.BUILDING),
    STICKMAN("stickman", "Idle until armed", 1, 18, 50, 3, 30, 1),
    SWORD("sword", "Arms a stickman", 1, Kind.TOOL),
    HORSE("horse", "Fast cavalry", 3, 18, 94, 3, 25, 2),
    CANNON("cannon", "Heavy wall damage", 4, 14, 28, 2, 40, 9),
    GOLEM("golem", "Durable frontline", 4, 54, 30, 3, 34, 2),
    DRAGON("dragon", "Heavy attacker", 6, 40, 55, 7, 30, 7),
    TOWER("tower", "Defends nearby", 3, Kind.BUILDING),
    WINDMILL("windmill", "+1 gold per cycle", 2, Kind.BUILDING),
    PICKAXE("pickaxe", "Assigns a miner", Rules.PICKAXE_COST, Kind.TOOL);

    private enum Kind { CREATURE, BUILDING, TOOL }

    final String region, role;
    private final Kind kind;
    final int cost, health, speed, damage, interval, siege;

    Card(String region, String role, int cost, int health, int speed, int damage, int interval, int siege) {
        this(region, role, cost, Kind.CREATURE, health, speed, damage, interval, siege);
    }

    Card(String region, String role, int cost, Kind kind) {
        this(region, role, cost, kind, 0, 0, 0, 0, 0);
    }

    Card(String region, String role, int cost, Kind kind, int health, int speed, int damage, int interval, int siege) {
        this.region = region;
        this.role = role;
        this.cost = cost;
        this.kind = kind;
        this.health = health;
        this.speed = speed;
        this.damage = damage;
        this.interval = interval;
        this.siege = siege;
    }

    boolean building() {
        return kind == Kind.BUILDING;
    }

    boolean tool() {
        return kind == Kind.TOOL;
    }

    boolean beats(Card other) {
        return this == BIRD && other == FISH || this == FISH && other == FROG || this == FROG && other == BIRD;
    }
}
