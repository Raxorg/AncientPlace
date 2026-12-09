package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;

import static com.epicness.ancientplace.Rules.*;

class Combat {
    final List<Creature> marching = new ArrayList<>();
    final List<TowerShot> towerShots = new ArrayList<>();
    private final List<Creature> fighters = new ArrayList<>();
    private final Spacing spacing = new Spacing();
    private int dragonSpawns;

    Creature spawn(Faction owner, Card card, float x, float y) {
        return new Creature(owner, card, x, y, card == Card.DRAGON && ++dragonSpawns % 3 == 0);
    }

    void enter(Creature unit, Road lane) {
        if (lane != null) unit.marchToGate(lane);
        if (!unit.owner.waiting.isEmpty() || !admit(unit)) unit.owner.waiting.add(unit);
    }

    private boolean admit(Creature unit) {
        if (!spacing.spawn(unit)) return false;
        spacing.add(unit);
        if (unit.road == null) unit.owner.home.add(unit);
        else {
            unit.marchToGate(unit.road);
            marching.add(unit);
        }
        return true;
    }

    void removeFootprint(Creature unit) {
        spacing.remove(unit);
    }

    void step(Match match) {
        towerShots.removeIf(shot -> match.ticks - shot.tick >= TOWER_FLIGHT);
        spacing.rebuild(match.factions, marching);
        fighters.clear();
        for (Faction f : match.factions) {
            if (!f.alive()) continue;
            for (int i = 0; i < f.waiting.size();) {
                if (admit(f.waiting.get(i))) f.waiting.remove(i);
                else i++;
            }
            if (f.departure > 0) f.departure--;
            if (f.route != null && f.departure == 0
                && (f.opponent == null || match.at(f.route.to).alive())) dispatch(f);
            fighters.addAll(f.home);
        }
        fighters.addAll(marching);
        // Acquire from one snapshot, so movement and lethal hits never give first-mover immunity.
        for (Creature unit : fighters) {
            unit.beginTick();
            unit.target = unit.hp > 0 && unit.canFight() ? closest(unit) : null;
            unit.engaged = unit.target != null && unit.distanceSquared(unit.target.x, unit.target.y) <= REACH * REACH;
            if (unit.target != null) {
                unit.targetX = unit.target.x;
                unit.targetY = unit.target.y;
                unit.rejoinRoad = null;
            }
        }
        for (Creature unit : fighters) {
            if (unit.target == null && unit.offRoad && unit.rejoinRoad == null) chooseRejoin(unit, match);
            if (unit.cooldown > 0) unit.cooldown--;
            if (unit.engaged) {
                if (unit.cooldown == 0 && unit.hit(match.events) && unit.type == Card.CANNON) match.events.cannonShot(unit);
            } else if (unit.hp <= 0) {
                continue;
            } else if (unit.target != null) {
                unit.pursue(spacing);
            } else if (unit.rejoinRoad != null) {
                unit.rejoin(spacing);
            } else if (unit.road != null && !unit.offRoad) {
                if (unit.advance(match.at(unit.road.to), spacing) && unit.type == Card.CANNON) match.events.cannonShot(unit);
            } else if (unit.road == null && unit.canFight()) {
                unit.returnToPost(spacing);
            }
            if (unit.road != null && unit.moved > 0) match.events.creatureMoved(unit, match.ticks);
        }
        for (Faction f : match.factions) {
            if (f.alive()) fireTowers(f, match);
            for (int i = f.home.size() - 1; i >= 0; i--) {
                if (f.home.get(i).hp <= 0) spacing.remove(f.home.remove(i));
            }
            if (f.opponent != null) f.opponent.clearCasualties();
            if (f.alive()) f.mine.step(spacing);
        }
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (unit.hp <= 0) spacing.remove(marching.remove(i));
        }
        for (Creature unit : fighters) unit.finishTick();
    }

    private void chooseRejoin(Creature unit, Match match) {
        boolean rivalAlive = false;
        for (Faction rival : match.factions) rivalAlive |= rival != unit.owner && rival.alive();
        if (!rivalAlive) return;
        float best = Float.MAX_VALUE;
        int bestRank = -1;
        for (Side from : Side.ALL) {
            for (Side to : Side.ALL) {
                if (to == from || to == unit.owner.side) continue;
                Road road = Road.between(from, to);
                float along = road.project(unit.x, unit.y);
                float distance = unit.distanceSquared(road.x(along), road.y(along));
                int rank = from == unit.road.from && to == unit.road.to ? 3
                    : match.at(to).alive() ? (to == unit.road.to ? 2 : 1) : 0;
                if (distance < best - .01f || Math.abs(distance - best) <= .01f && rank > bestRank) {
                    best = distance;
                    bestRank = rank;
                    unit.rejoinRoad = road;
                    unit.rejoinDistance = along;
                }
            }
        }
    }

    private void dispatch(Faction faction) {
        for (int i = 0; i < faction.home.size(); i++) {
            Creature unit = faction.home.get(i);
            if (unit.hp <= 0 || !unit.canFight() || faction.opponent != null && !faction.opponent.canDispatch(unit)) continue;
            if (!spacing.depart(unit, faction.route)) return;
            faction.home.remove(i);
            marching.add(unit);
            faction.departure = DISPATCH;
            if (faction.opponent != null) faction.opponent.departed(unit);
            return;
        }
    }

    private void fireTowers(Faction faction, Match match) {
        for (Site site : faction.sites) {
            int damage = site.defenseDamage();
            if (damage == 0) continue;
            if (site.cooldown > 0 && --site.cooldown > 0) continue;
            Creature target = null;
            float best = Float.MAX_VALUE;
            for (Creature unit : fighters) {
                if (unit.owner == faction || unit.hp <= 0 || faction.side.wallSector(unit.x, unit.y) != site.sector) continue;
                float distance = unit.distanceSquared(site.x, site.y);
                if (distance > best) continue;
                best = distance;
                target = unit;
            }
            if (target != null) {
                towerShots.add(new TowerShot(site, target, faction.side, match.ticks));
                target.takeDamage(faction, damage, site.x, site.y, match.events);
                site.cooldown = TOWER_INTERVAL;
            }
        }
    }

    void resolveFalls(Match match) {
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (!unit.owner.alive()) {
                spacing.remove(marching.remove(i));
                continue;
            }
            Side destination = unit.road.to;
            if (!unit.atWall(destination) || match.at(destination).alive()) continue;
            Side next = null;
            for (Faction rival : match.factions) {
                if (rival == unit.owner || !rival.alive()) continue;
                if (next == null || match.random.nextBoolean()) next = rival.side;
            }
            if (next != null) unit.marchToGate(Road.between(destination, next));
        }
    }

    private Creature closest(Creature unit) {
        Creature nearest = null;
        float best = Float.MAX_VALUE;
        for (Creature other : fighters) {
            if (other.owner == unit.owner || other.hp <= 0) continue;
            float distance = unit.distanceSquared(other.x, other.y);
            // Home defenders stay in their own half-circle. Marchers can engage them when close to that base.
            if (unit.road == null) {
                if (other.road == null || !unit.owner.side.inDefenceArea(other.x, other.y)) continue;
            } else if (distance > DETECTION * DETECTION
                || other.road == null && !other.owner.side.inDefenceArea(unit.x, unit.y)) continue;
            if (distance >= best) continue;
            nearest = other;
            best = distance;
        }
        return nearest;
    }
}
