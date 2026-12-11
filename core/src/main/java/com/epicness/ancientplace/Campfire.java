package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

final class Campfire {
    final Faction owner;
    final float x, y;
    int nextHealCue;
    int remaining = CAMP_DURATION;

    Campfire(Faction owner, float x, float y) {
        this.owner = owner;
        this.x = x;
        this.y = y;
    }

    boolean within(float px, float py, float radius) {
        float dx = x - px, dy = y - py;
        return dx * dx + dy * dy < radius * radius;
    }

    static boolean overlaps(float x, float y, float centerX, float centerY, float radius) {
        float dx = x - centerX, dy = y - centerY, clearance = radius + CAMP_SOLID;
        return dx * dx + dy * dy < clearance * clearance;
    }

    boolean heal(Creature unit, int tick) {
        if (unit.owner != owner || unit.hp <= 0 || unit.hp >= unit.type.health || tick == unit.campHealTick) return false;
        if (unit.distanceSquared(x, y) > CAMP_HEAL * CAMP_HEAL) return false;
        if (unit.campHealTick != tick - 1) unit.campHealTicks = 0;
        unit.campHealTick = tick;
        if (++unit.campHealTicks == HZ) {
            unit.hp++;
            unit.campHealTicks = 0;
            return true;
        }
        return false;
    }
}
