package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Creature {
    final Faction owner;
    final Card type;
    float x, y;
    int hp, cooldown, siegeSwings;
    int nextMovementCue;
    Road road;
    float distance;
    private float entryX, entryY, crossingLength;
    Creature target;
    Card equipment;
    final boolean goofy;
    boolean engaged, facingLeft;
    int frustration;

    boolean canFight() {
        return type != Card.STICKMAN || equipment == Card.SWORD;
    }

    float lift(int ticks) {
        if (engaged || road == null || distance >= road.length) return 0;
        if (type == Card.DRAGON) {
            int phase = ticks % 30;
            return phase > 0 && phase < 19 ? (float)Math.sin(Math.PI * phase / 19) * 9 : 0;
        }
        return (float)Math.abs(Math.sin(ticks * .2f)) * (type == Card.FROG ? 6 : 3);
    }

    float distanceSquared(float px, float py) {
        float dx = x - px, dy = y - py;
        return dx * dx + dy * dy;
    }

    void leave(Road route) {
        road = route;
        distance = 0;
        x = road.x(0);
        y = road.y(0);
    }

    boolean atWall(Side side) {
        return road != null && road.to == side && distance >= road.length;
    }

    void marchToGate(Road next) {
        road = next;
        siegeSwings = 0;
        entryX = x;
        entryY = y;
        float dx = next.x(0) - x, dy = next.y(0) - y;
        crossingLength = (float)Math.sqrt(dx * dx + dy * dy);
        // Negative distance is inside a base, before the next road's gate.
        distance = -crossingLength;
    }

    boolean hit() {
        boolean landed = target.hp > 0;
        target.takeDamage(owner, type.beats(target.type) ? COUNTER_DAMAGE : type.damage);
        cooldown = type.interval;
        return landed;
    }

    void takeDamage(Faction attacker, int damage) {
        if (hp > 0 && (hp -= damage) <= 0) attacker.kills++;
    }

    boolean advance(Faction enemy) {
        float previousX = x;
        float step = (float)type.speed / HZ;
        boolean hitWall = false;
        if (atWall(enemy.side) && enemy.alive()) {
            if (cooldown == 0) {
                if (++siegeSwings == SIEGE_SWINGS) {
                    enemy.incoming += type.siege;
                    siegeSwings = 0;
                    hitWall = true;
                }
                cooldown = type.interval;
            }
        } else {
            distance = Math.min(road.length, distance + step);
        }
        if (distance < 0) {
            float t = 1 + distance / crossingLength;
            x = entryX + (road.x(0) - entryX) * t;
            y = entryY + (road.y(0) - entryY) * t;
        } else {
            x = road.x(distance);
            y = road.y(distance);
        }
        if (x != previousX) facingLeft = x < previousX;
        return hitWall;
    }

    Creature(Faction owner, Card type, float x, float y) {
        this(owner, type, x, y, false);
    }

    Creature(Faction owner, Card type, float x, float y, boolean goofy) {
        this.owner = owner;
        this.type = type;
        this.goofy = goofy;
        hp = type.health;
        Side base = owner.side;
        facingLeft = base.forwardX < 0;
        float dx = x - base.x, dy = y - base.y;
        float behind = Math.min(0, dx * base.forwardX + dy * base.forwardY);
        dx -= behind * base.forwardX;
        dy -= behind * base.forwardY;
        float scale = BASE_RADIUS / Math.max(BASE_RADIUS, (float)Math.sqrt(dx * dx + dy * dy));
        this.x = base.x + dx * scale;
        this.y = base.y + dy * scale;
    }
}
