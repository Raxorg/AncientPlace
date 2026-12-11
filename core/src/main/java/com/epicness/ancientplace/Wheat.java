package com.epicness.ancientplace;

import java.util.List;

final class Wheat {
    static final int SIZE = 22;

    final Faction owner;
    final float x, y;

    Wheat(Faction owner, float x, float y) {
        this.owner = owner;
        this.x = x;
        this.y = y;
    }

    Creature eater(List<Creature> marching) {
        if (!owner.alive()) return null;
        return nearest(marching, nearest(owner.home, null));
    }

    private Creature nearest(List<Creature> units, Creature best) {
        float bestDistance = best == null ? Float.MAX_VALUE : best.distanceSquared(x, y);
        for (Creature unit : units) {
            if (unit.owner != owner || unit.hp <= 0 || unit.removed) continue;
            float distance = unit.distanceSquared(x, y);
            int contact = unit.type.footprint() + SIZE / 2;
            if (distance > contact * contact) continue;
            if (distance > bestDistance || distance == bestDistance && best != null) continue;
            best = unit;
            bestDistance = distance;
        }
        return best;
    }
}
