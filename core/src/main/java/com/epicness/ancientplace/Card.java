package com.epicness.ancientplace;

/** Playtest stats use gold, HP, world units per second and 30 ticks per second. */
enum Card {
    // Creatures list cost, HP, speed, regular damage, attack interval and bonus wall damage.
    BIRD("bird", "Counters fish", 1, 26, 48.8f, 3, 26, 0),
    FISH("fish", "Counters frogs", 1, 26, 36.8f, 3, 30, 0),
    FROG("frog", "Counters birds", 1, 26, 40.8f, 3, 28, 0),
    HOUSE("houseAlternate", "+" + Rules.HOUSE_CAP + " housing", 2, Kind.HOUSING, Rules.HOUSE_CAP, null),
    TREE("tree", "Recruits birds", 3, Kind.PRODUCTION, Rules.TREE_PERIOD, null),
    STICKMAN("stickman", "Idle until armed", 1, 20, 40, 3, 30, 0),
    SWORD("sword", "+3 Stickman damage, +1 for others", 1, Kind.TOOL, 0, null),
    HORSE("horse", "Fast cavalry with 3 damage per hit", 3, 20, 75.2f, 3, 25, 0),
    CANNON("cannon", "Ranged siege", 4, 16, 22.4f, 2, 40, 7),
    GOLEM("golem", "Durable frontline", 4, 56, 24, 3, 34, 0),
    DRAGON("dragon", "Heavy attacker", 6, 42, 44, 7, 30, 0),
    TOWER("tower", "Sector defense, " + Rules.TOWER_RADIUS + "-unit radius", 3, Kind.DEFENSE, Rules.TOWER_DAMAGE, null),
    WINDMILL("windmill", "+1 gold per cycle", 2, Kind.ECONOMY, Rules.WINDMILL_INCOME, null),
    LODGE("house", "+5 housing", 2, Kind.HOUSING, 5, Side.NORTH),
    SENTINEL("sprite", 24, "4 damage, " + Rules.SENTINEL_RADIUS + "-unit radius", 4, Kind.DEFENSE, 4, Side.NORTH),
    WHEAT("wheat", "First ally to touch it heals " + Rules.WHEAT_HEAL + " HP", 1, Kind.PICKUP, 0, Side.EAST),
    AIRSHIP("zeppelin", "Mobile siege, 4 base damage", 5, Side.EAST, true, 30, 52.8f, 4, 36, 5),
    STAG("deer", "South's fast cavalry", 2, Side.SOUTH, false, 22, 99.2f, 3, 25, 0),
    CAMP("campfire", "Nearby allies heal " + Rules.CAMP_HEAL_AMOUNT + " HP/sec for 12s", 3, Kind.CAMPFIRE, 0, Side.SOUTH, true),
    SPIDER("spider", "Light melee", 2, Side.WEST, false, 18, 60.8f, 3, 20, 0),
    MUSHROOM("shroom", "Triples size and doubles damage", 1, Kind.BUFF, 0, Side.WEST, true);

    private enum Kind { CREATURE, TOOL, HOUSING, PRODUCTION, DEFENSE, ECONOMY, CAMPFIRE, PICKUP, BUFF }

    final String region, role;
    private final Kind kind;
    private final int bonus;
    final Side faction;
    final boolean requiresCompletion;
    final int regionIndex, cost, health, damage, interval, wallBonus;
    final float speed;

    Card(String region, String role, int cost, int health, float speed, int damage, int interval, int wallBonus) {
        this(region, role, cost, Kind.CREATURE, 0, null, -1, false, health, speed, damage, interval, wallBonus);
    }

    Card(String region, String role, int cost, Side faction, boolean locked, int health, float speed, int damage, int interval,
         int wallBonus) {
        this(region, role, cost, Kind.CREATURE, 0, faction, -1, locked, health, speed, damage, interval, wallBonus);
    }

    Card(String region, String role, int cost, Kind kind, int bonus, Side faction) {
        this(region, role, cost, kind, bonus, faction, false);
    }

    Card(String region, String role, int cost, Kind kind, int bonus, Side faction, boolean locked) {
        this(region, role, cost, kind, bonus, faction, -1, locked, 0, 0, 0, 0, 0);
    }

    Card(String region, int index, String role, int cost, Kind kind, int bonus, Side faction) {
        this(region, role, cost, kind, bonus, faction, index, true, 0, 0, 0, 0, 0);
    }

    Card(String region, String role, int cost, Kind kind, int bonus, Side faction, int regionIndex, boolean requiresCompletion,
         int health, float speed, int damage, int interval, int wallBonus) {
        this.region = region;
        this.role = role;
        this.cost = cost;
        this.kind = kind;
        this.bonus = bonus;
        this.faction = faction;
        this.regionIndex = regionIndex;
        this.requiresCompletion = requiresCompletion;
        this.health = health;
        this.speed = speed;
        this.damage = damage;
        this.interval = interval;
        this.wallBonus = wallBonus;
    }

    boolean building() {
        return kind == Kind.HOUSING || kind == Kind.PRODUCTION || kind == Kind.DEFENSE || kind == Kind.ECONOMY;
    }

    boolean creature() { return kind == Kind.CREATURE; }

    int attackRange() {
        if (this == CANNON) return Rules.CANNON_RANGE;
        if (this == AIRSHIP) return Rules.AIRSHIP_RANGE;
        return 0;
    }

    int projectileSpeed() {
        if (this == CANNON) return Rules.CANNON_SHOT_SPEED;
        if (this == AIRSHIP) return Rules.AIRSHIP_SHOT_SPEED;
        return 0;
    }

    boolean tool() {
        return kind == Kind.TOOL;
    }

    boolean targeted() { return tool() || kind == Kind.BUFF; }

    boolean battlefieldPlacement() { return kind == Kind.CAMPFIRE || kind == Kind.PICKUP; }

    float battlefieldSize() {
        if (cavalry()) return Rules.CREATURE_SIZE * 2.25f;
        if (this == GOLEM || this == DRAGON || this == AIRSHIP) return Rules.CREATURE_SIZE * 4.5f;
        return Rules.CREATURE_SIZE * 1.5f;
    }

    int footprint() { return cavalry() ? Rules.CAVALRY_FOOTPRINT : Rules.FOOTPRINT; }

    private boolean cavalry() { return this == HORSE || this == STAG; }

    boolean matches(Side side) {
        return faction == null || faction == side;
    }

    Card forSide(Side side) { return this == HORSE && side == Side.SOUTH ? STAG : this; }

    String title() {
        return name();
    }

    int housingBonus() { return kind == Kind.HOUSING ? bonus : 0; }
    int incomeBonus() { return kind == Kind.ECONOMY ? bonus : 0; }
    int defenseDamage() { return kind == Kind.DEFENSE ? bonus : 0; }
    int defenseRadius() { return this == SENTINEL ? Rules.SENTINEL_RADIUS : Rules.TOWER_RADIUS; }
    boolean producer() { return kind == Kind.PRODUCTION; }
    int productionPeriod() { return producer() ? bonus : 0; }

    Card recruit() { return this == TREE ? BIRD : null; }

    boolean beats(Card other) {
        return this == BIRD && other == FISH || this == FISH && other == FROG || this == FROG && other == BIRD;
    }
}
