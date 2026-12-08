package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;

import static com.epicness.ancientplace.Rules.*;

class Combat {
    final List<Creature> marching = new ArrayList<>();
    private final List<Creature> fighters = new ArrayList<>();

    void step(Match match) {
        fighters.clear();
        for (Faction f : match.factions) {
            if (f.departure > 0) f.departure--;
            if (f.route != null && !f.home.isEmpty() && f.departure == 0) {
                Creature unit = f.home.remove(0);
                unit.leave(f.route);
                marching.add(unit);
                f.departure = DISPATCH;
            }
            fighters.addAll(f.home);
        }
        fighters.addAll(marching);
        // Acquire from one snapshot, so movement and lethal hits never give first-mover immunity.
        for (Creature unit : fighters) unit.target = closest(unit);
        for (Creature unit : fighters) {
            if (unit.cooldown > 0) unit.cooldown--;
            if (unit.target != null) {
                if (unit.cooldown == 0) unit.hit();
            } else if (unit.road != null) {
                unit.advance(match.at(unit.road.to));
            }
        }
        for (Faction f : match.factions) {
            for (int i = f.home.size() - 1; i >= 0; i--) {
                if (f.home.get(i).hp <= 0) f.home.remove(i);
            }
        }
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (unit.hp <= 0) marching.remove(i);
        }
    }

    void resolveFalls(Match match) {
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (!unit.owner.alive()) {
                marching.remove(i);
                continue;
            }
            Side destination = unit.road.to;
            if (!unit.atWall(destination) || match.at(destination).alive()) continue;
            Side next = null;
            for (Faction rival : match.factions) {
                if (rival == unit.owner || !rival.alive()) continue;
                if (next == null || match.random.nextBoolean()) next = rival.side;
            }
            if (next != null) unit.marchToGate(new Road(destination, next));
        }
    }

    private Creature closest(Creature unit) {
        Creature nearest = null;
        float best = Float.MAX_VALUE;
        for (Creature other : fighters) {
            if (other.owner == unit.owner) continue;
            float dx = unit.x - other.x, dy = unit.y - other.y;
            float distance = dx * dx + dy * dy;
            if (distance >= best) continue;
            // A garrison guards all gates, independent of the exact drop position.
            if (unit.road == null) {
                if (!other.atWall(unit.owner.side)) continue;
            } else if (other.road == null) {
                if (!unit.atWall(other.owner.side)) continue;
            } else if (distance > REACH * REACH) continue;
            nearest = other;
            best = distance;
        }
        return nearest;
    }
}
