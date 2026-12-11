package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.epicness.ancientplace.Rules.*;

class Combat {
    final List<Creature> marching = new ArrayList<>();
    final List<Projectile> projectiles = new ArrayList<>();
    final List<DeathEffect> deaths = new ArrayList<>();
    final BattleEffects effects = new BattleEffects();
    final List<Campfire> campfires = new ArrayList<>();
    final List<Wheat> wheat = new ArrayList<>();
    private final List<Creature> fighters = new ArrayList<>();
    private final List<Creature> impacts = new ArrayList<>();
    private final Spacing spacing = new Spacing();
    private final Consumer<Creature> wheatHealed;
    private int dragonSpawns, spawnOrder, tick;

    Combat(Consumer<Creature> wheatHealed) {
        this.wheatHealed = wheatHealed;
    }

    Creature spawn(Faction owner, Card card, float x, float y) {
        Creature unit = new Creature(owner, card, x, y, card == Card.DRAGON && ++dragonSpawns % 3 == 0);
        unit.spawnOrder = ++spawnOrder;
        return unit;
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
        if (unit.placementPending) {
            effects.add(BattleEffects.Kind.PLACE, unit.x, unit.y, unit.owner.side);
            unit.placementPending = false;
        }
        return true;
    }

    void removeFootprint(Creature unit) {
        unit.removed = true;
        spacing.remove(unit);
    }

    void death(Creature unit) {
        DeathEffect death = new DeathEffect(unit, tick);
        effects.death(death, deaths);
        deaths.add(death);
    }

    void removeFallen(Creature unit) {
        death(unit);
        unit.hp = 0;
        removeFootprint(unit);
    }

    void step(Match match) {
        tick = match.ticks;
        deaths.removeIf(death -> tick - death.tick >= SKULL_TICKS);
        int activeShots = projectiles.size();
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
        // Acquire from one snapshot, preserving simultaneous melee swings.
        for (Creature unit : fighters) {
            unit.beginTick();
            unit.target = unit.hp > 0 && unit.canFight() && !unit.windingUp() ? closest(unit) : null;
            unit.engaged = unit.windingUp() || unit.target != null && unit.inAttackRange(unit.target);
            if (unit.target != null) {
                unit.targetX = unit.target.x;
                unit.targetY = unit.target.y;
                unit.rejoinRoad = null;
            }
        }
        for (Creature unit : fighters) {
            if (unit.cooldown > 0) unit.cooldown--;
            if (unit.hp <= 0 || unit.windingUp()) continue;
            if (unit.target == null && unit.rejoinRoad == null) {
                Creature chased = unit.chasedTarget;
                if (unit.offRoad || chased != null && (unit.road != null || chased.hp <= 0)) chooseRejoin(unit, match);
                unit.chasedTarget = null;
            }
            if (unit.engaged) {
                if (unit.cooldown == 0) attack(unit, unit.target, null, unit.target.x, unit.target.y, match.events);
            } else if (unit.target != null) {
                unit.pursue(spacing);
            } else if (unit.rejoinRoad != null) {
                boolean held = unit.road == null;
                unit.rejoin(spacing);
                if (held && unit.road != null) {
                    unit.owner.home.remove(unit);
                    marching.add(unit);
                    if (unit.owner.opponent != null) unit.owner.opponent.departed(unit);
                }
            } else if (unit.road != null && !unit.offRoad) {
                Faction wall = match.at(unit.road.to);
                if (wall.alive() && unit.canAttackWall(wall.side)) {
                    if (unit.cooldown == 0) attackWall(unit, wall, match.events);
                } else if (!unit.atWall(wall.side)) unit.advance(spacing);
            } else if (unit.road == null && unit.canFight()) {
                unit.returnToPost(spacing);
            }
            if (unit.road != null && unit.moved > 0) match.events.creatureMoved(unit, match.ticks);
        }
        resolveWindups(match.events);
        // Shots already in flight track the positions after this tick's movement.
        for (int i = 0; i < activeShots;) {
            if (projectiles.get(i).advance(match.events)) {
                projectiles.remove(i);
                activeShots--;
            } else i++;
        }
        for (Faction f : match.factions) {
            if (f.alive()) fireTowers(f, match);
            for (int i = f.home.size() - 1; i >= 0; i--) {
                if (f.home.get(i).hp <= 0) removeFootprint(f.home.remove(i));
            }
            if (f.opponent != null) f.opponent.clearCasualties();
        }
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (unit.hp <= 0) removeFootprint(marching.remove(i));
        }
        for (Creature unit : fighters) unit.finishTick();
    }

    private void attackWall(Creature unit, Faction wall, Match.Events events) {
        float x = unit.road.x(unit.road.length), y = unit.road.y(unit.road.length);
        if (unit.type.projectileSpeed() == 0) {
            x = unit.x - wall.side.forwardX * unit.type.footprint();
            y = unit.y - wall.side.forwardY * unit.type.footprint();
        }
        attack(unit, null, wall, x, y, events);
    }

    private void attack(Creature unit, Creature target, Faction wall, float x, float y, Match.Events events) {
        int speed = unit.type.projectileSpeed();
        if (speed == 0) {
            unit.windup(target, wall, x, y);
        } else {
            unit.face(x);
            unit.cooldown = unit.type.interval;
            int damage = unit.attackDamage(target);
            projectiles.add(wall == null ? new Projectile(unit.owner, target, damage, speed, unit.x, unit.y, true)
                : new Projectile(unit.owner, wall, damage, speed, unit.x, unit.y, x, y));
            if (unit.type == Card.CANNON) events.cannonShot(unit);
            else events.launched(unit.type, unit.x, unit.y, tick);
        }
    }

    private void resolveWindups(Match.Events events) {
        impacts.clear();
        for (Creature unit : fighters) {
            if (!unit.strikeReady()) continue;
            Creature target = unit.strikeTarget;
            Faction wall = unit.strikeWall;
            boolean valid = unit.hp > 0 && unit.canFight() && (wall != null
                ? wall.alive() && unit.atWall(wall.side)
                : canTarget(unit, target) && unit.inAttackRange(target));
            if (valid) {
                if (target != null) unit.aimStrike(target.x, target.y);
                impacts.add(unit);
            } else unit.cancelStrike();
        }
        // Validate the whole impact batch before damage so ready opponents can trade lethal hits.
        for (Creature unit : impacts) unit.resolveStrike(events);
    }

    private void chooseRejoin(Creature unit, Match match) {
        boolean rivalAlive = false;
        for (Faction rival : match.factions) rivalAlive |= rival != unit.owner && rival.alive();
        if (!rivalAlive) return;
        Road prior = unit.road;
        float best = Float.MAX_VALUE;
        float bestFlow = -Float.MAX_VALUE;
        int bestRank = -1;
        for (Side from : Side.ALL) {
            for (Side to : Side.ALL) {
                if (to == from || to == unit.owner.side) continue;
                Road road = Road.between(from, to);
                float along = road.project(unit.x, unit.y);
                float distance = unit.distanceSquared(road.x(along), road.y(along));
                // Keep the established direction on the same road. On a new road, continue in the direction of the pursuit.
                boolean sameDirection = prior != null && from == prior.from && to == prior.to;
                int rank = sameDirection ? 3 : match.at(to).alive() ? (prior != null && to == prior.to ? 2 : 1) : 0;
                float flow = rank == 3 ? Float.MAX_VALUE : road.forwardX(along) * unit.chaseX + road.forwardY(along) * unit.chaseY;
                if (distance < best - .01f || Math.abs(distance - best) <= .01f
                    && (flow > bestFlow || flow == bestFlow && rank > bestRank)) {
                    best = distance;
                    bestFlow = flow;
                    bestRank = rank;
                    unit.rejoinRoad = road;
                    unit.rejoinDistance = along;
                }
            }
        }
        unit.offRoad = unit.rejoinRoad != null;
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
            int radius = site.type.defenseRadius();
            if (site.cooldown > 0 && --site.cooldown > 0) continue;
            Creature target = null;
            float best = Float.MAX_VALUE;
            for (Creature unit : fighters) {
                if (unit.owner == faction || unit.hp <= 0) continue;
                float distance = unit.distanceSquared(site.x, site.y);
                if (distance > radius * radius && faction.side.wallSector(unit.x, unit.y) != site.sector) continue;
                if (target != null && (distance > best || distance == best && unit.spawnOrder >= target.spawnOrder)) continue;
                best = distance;
                target = unit;
            }
            if (target != null) {
                projectiles.add(new Projectile(faction, target, damage, DEFENSE_SHOT_SPEED, site.x, site.y));
                site.cooldown = TOWER_INTERVAL;
                site.shotTick = match.ticks;
                match.events.launched(site.type, site.x, site.y, match.ticks);
            }
        }
    }

    void resolveFalls(Match match) {
        for (int i = marching.size() - 1; i >= 0; i--) {
            Creature unit = marching.get(i);
            if (!unit.owner.alive()) {
                removeFallen(marching.remove(i));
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

    void stepCampfires(int tick, Match.Events events) {
        for (Campfire campfire : campfires) {
            boolean healed = false;
            for (Creature unit : campfire.owner.home) healed |= heal(campfire, unit, tick);
            for (Creature unit : marching) healed |= heal(campfire, unit, tick);
            if (healed) events.campHealed(campfire, tick);
            if (--campfire.remaining == 0) events.campExpired(campfire);
        }
        campfires.removeIf(campfire -> campfire.remaining == 0);
    }

    private boolean heal(Campfire campfire, Creature unit, int tick) {
        if (!campfire.heal(unit, tick)) return false;
        effects.add(BattleEffects.Kind.HEAL, unit.x, unit.y, unit.owner.side);
        return true;
    }

    void placeWheat(Faction owner, float x, float y) {
        Wheat pickup = new Wheat(owner, x, y);
        if (eatWheat(pickup)) return;
        wheat.add(pickup);
        effects.add(BattleEffects.Kind.PLACE, x, y, owner.side);
    }

    void stepWheat() {
        wheat.removeIf(this::eatWheat);
    }

    private boolean eatWheat(Wheat pickup) {
        Creature unit = pickup.eater(marching);
        if (unit == null) return false;
        if (unit.hp < unit.type.health) {
            unit.hp = Math.min(unit.hp + WHEAT_HEAL, unit.type.health);
            effects.add(BattleEffects.Kind.HEAL, unit.x, unit.y, unit.owner.side);
            wheatHealed.accept(unit);
        }
        return true;
    }

    private Creature closest(Creature unit) {
        Creature nearest = null;
        float best = Float.MAX_VALUE;
        for (Creature other : fighters) {
            if (!canTarget(unit, other)) continue;
            float distance = unit.distanceSquared(other.x, other.y);
            if (unit.road != null && distance > DETECTION * DETECTION) continue;
            if (distance >= best) continue;
            nearest = other;
            best = distance;
        }
        return nearest;
    }

    private boolean canTarget(Creature unit, Creature other) {
        if (other.owner == unit.owner || other.hp <= 0 || other.removed) return false;
        // Home defenders engage marching invaders around their own front semicircle.
        if (unit.road == null) return other.road != null && unit.owner.side.inDefenceArea(other.x, other.y);
        return other.road != null || other.owner.side.inDefenceArea(unit.x, unit.y);
    }
}
