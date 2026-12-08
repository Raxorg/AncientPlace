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
        x = road.startX;
        y = road.startY;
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
        this.x = Math.max(base.x - Side.HALF_WIDTH, Math.min(x, base.x + Side.HALF_WIDTH));
        this.y = Math.max(base.y - Side.HALF_HEIGHT, Math.min(y, base.y + Side.HALF_HEIGHT));
    }
}
