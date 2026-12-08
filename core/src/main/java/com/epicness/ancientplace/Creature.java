package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Creature {
    final Faction owner;
    final Card type;
    float x, y;
    int hp = HEALTH, cooldown, siegeSwings;
    Road road;
    float distance;
    Creature target;

    void leave(Road route) {
        road = route;
        distance = 0;
        x = road.x(0);
        y = road.y(0);
    }

    boolean atWall(Side side) {
        return road != null && road.to == side && distance >= road.length;
    }

    void hit() {
        int damage = type.beats(target.type) ? COUNTER_DAMAGE : DAMAGE;
        if (target.hp > 0 && (target.hp -= damage) <= 0) owner.kills++;
        cooldown = type.interval;
    }

    void advance(Faction enemy) {
        float step = (float)type.speed / HZ;
        if (!enemy.alive()) {
            distance = Math.max(0, distance - step);
        } else if (atWall(enemy.side)) {
            if (cooldown == 0) {
                if (++siegeSwings == SIEGE_SWINGS) {
                    enemy.incoming += type.siege;
                    siegeSwings = 0;
                }
                cooldown = type.interval;
            }
        } else {
            distance = Math.min(road.length, distance + step);
        }
        x = road.x(distance);
        y = road.y(distance);
        if (!enemy.alive() && distance == 0) road = null;
    }

    Creature(Faction owner, Card type, float x, float y) {
        this.owner = owner;
        this.type = type;
        Side base = owner.side;
        float dx = x - base.x, dy = y - base.y;
        float behind = Math.min(0, dx * base.forwardX + dy * base.forwardY);
        dx -= behind * base.forwardX;
        dy -= behind * base.forwardY;
        float scale = BASE_RADIUS / Math.max(BASE_RADIUS, (float)Math.sqrt(dx * dx + dy * dy));
        this.x = base.x + dx * scale;
        this.y = base.y + dy * scale;
    }
}
