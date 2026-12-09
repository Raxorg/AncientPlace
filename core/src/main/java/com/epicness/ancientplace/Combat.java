package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;

import static com.epicness.ancientplace.Rules.*;

class Combat {
    final List<Creature> marching = new ArrayList<>();
    private final List<Creature> fighters = new ArrayList<>();
    private int dragonSpawns;

    Creature spawn(Faction owner, Card card, float x, float y) {
        Creature unit = new Creature(owner, card, x, y);
        unit.goofy = card == Card.DRAGON && ++dragonSpawns % 3 == 0;
        return unit;
    }

    void step(Match match) {
        fighters.clear();
        for (Faction f : match.factions) {
            if (f.departure > 0) f.departure--;
            if (f.route != null && f.departure == 0) dispatch(f);
            fighters.addAll(f.home);
        }
        fighters.addAll(marching);
        // Acquire from one snapshot, so movement and lethal hits never give first-mover immunity.
        for (Creature unit : fighters) {
            unit.target = unit.canFight() ? closest(unit) : null;
            unit.engaged = unit.target != null && (unit.road == null || unit.target.road == null
                || unit.distanceSquared(unit.target.x, unit.target.y) <= REACH * REACH);
        }
        for (Creature unit : fighters) {
            if (unit.cooldown > 0) unit.cooldown--;
            if (unit.engaged) {
                if (unit.cooldown == 0 && unit.hit() && unit.type == Card.CANNON) match.events.cannonShot(unit);
            } else if (unit.road != null) {
                float before = unit.distance;
                if (unit.advance(match.at(unit.road.to)) && unit.type == Card.CANNON) match.events.cannonShot(unit);
                if (unit.distance > before) match.events.creatureMoved(unit, match.ticks);
            }
        }
        for (Faction f : match.factions) {
            if (f.alive()) fireTowers(f);
            for (int i = f.home.size() - 1; i >= 0; i--) {
                if (f.home.get(i).hp <= 0) f.home.remove(i);
            }
        }
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (unit.hp <= 0) marching.remove(i);
        }
    }

    private void dispatch(Faction faction) {
        for (int i = 0; i < faction.home.size(); i++) {
            Creature unit = faction.home.get(i);
            if (!unit.canFight()) continue;
            faction.home.remove(i);
            unit.leave(faction.route);
            marching.add(unit);
            faction.departure = DISPATCH;
            return;
        }
    }

    private void fireTowers(Faction faction) {
        for (Site site : faction.sites) {
            if (site.type != Card.TOWER) continue;
            if (site.cooldown > 0 && --site.cooldown > 0) continue;
            Creature target = null;
            float best = TOWER_REACH * TOWER_REACH;
            for (Creature unit : fighters) {
                if (unit.owner == faction || unit.hp <= 0) continue;
                float distance = unit.distanceSquared(site.x, site.y);
                if (distance > best) continue;
                best = distance;
                target = unit;
            }
            if (target != null) {
                target.takeDamage(faction, TOWER_DAMAGE);
                site.cooldown = TOWER_INTERVAL;
            }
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
            float distance = unit.distanceSquared(other.x, other.y);
            // A garrison guards all gates, independent of the exact drop position.
            if (unit.road == null) {
                if (!other.atWall(unit.owner.side)) continue;
            } else if (other.road == null) {
                if (!unit.atWall(other.owner.side)) continue;
            } else if (distance > DETECTION * DETECTION) continue;
            // An enemy already within striking range takes priority over a distant target.
            if (unit.road != null && other.road != null && distance > REACH * REACH) distance += DETECTION * DETECTION;
            if (distance >= best) continue;
            nearest = other;
            best = distance;
        }
        return nearest;
    }
}
