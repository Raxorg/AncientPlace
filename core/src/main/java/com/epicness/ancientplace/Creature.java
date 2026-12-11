package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Creature {
    final Faction owner;
    final Card type;
    float x, y;
    int hp, cooldown, siegeSwings;
    int spawnOrder, campHealTicks, campHealTick = -1;
    boolean removed;
    int nextMovementCue;
    Road road;
    float distance;
    private float homeX, homeY;
    float moved, travel, fishMotion;
    private float budget, hopPhase;
    private int hopTick, recoil;
    private float recoilX, recoilY;
    private int lunge;
    private float lungeX, lungeY;
    private int tongueTicks;
    float tongueX, tongueY;
    private Creature passing;
    private Campfire passingCamp;
    private int passOffset;
    boolean offRoad;
    Road rejoinRoad;
    float rejoinDistance;
    Creature target;
    float targetX, targetY;
    Card equipment;
    final boolean goofy;
    boolean engaged, facingLeft;
    int frustration;

    boolean canFight() {
        return type != Card.STICKMAN || equipment == Card.SWORD;
    }

    float lift(int ticks) {
        if (engaged) return 0;
        if (type == Card.FISH) return (float)Math.abs(Math.sin(travel * .16f)) * 3 * fishMotion;
        if (moved == 0) return 0;
        if (type == Card.DRAGON) {
            int phase = ticks % 30;
            return phase > 0 && phase < 19 ? (float)Math.sin(Math.PI * phase / 19) * 9 : 0;
        }
        if (type == Card.FROG) return (float)Math.sin(Math.PI * hopPhase) * 6;
        return (float)Math.abs(Math.sin(ticks * .2f)) * 3;
    }

    float distanceSquared(float px, float py) {
        float dx = x - px, dy = y - py;
        return dx * dx + dy * dy;
    }

    void enter(Road route) {
        road = route;
        offRoad = false;
        rejoinRoad = null;
        passing = null;
        passingCamp = null;
        distance = 0;
    }

    boolean atWall(Side side) {
        return road != null && road.to == side && distance >= road.length - .05f && onRoad()
            && distanceSquared(road.x(road.length), road.y(road.length)) <= LANE_WIDTH * LANE_WIDTH;
    }

    boolean onRoad() {
        return road != null && !offRoad && distance >= 0
            && distanceSquared(road.x(distance), road.y(distance)) <= LANE_WIDTH * LANE_WIDTH;
    }

    void marchToGate(Road next) {
        road = next;
        offRoad = false;
        rejoinRoad = null;
        passing = null;
        passingCamp = null;
        siegeSwings = 0;
        distance = -(float)Math.sqrt(distanceSquared(next.x(0), next.y(0)));
    }

    void beginTick() {
        moved = 0;
        budget = -1;
        if (recoil > 0) recoil--;
        if (lunge > 0) lunge--;
        if (tongueTicks > 0) tongueTicks--;
    }

    void finishTick() {
        if (type != Card.FISH) return;
        float amount = Math.min(1, moved * HZ / type.speed);
        fishMotion += (amount - fishMotion) * .42f;
    }

    void pursue(Spacing spacing) {
        walkTo(targetX, targetY, spacing, null);
        if (road == null) return;
        float along = road.project(x, y);
        offRoad |= distanceSquared(road.x(along), road.y(along)) > LANE_WIDTH * LANE_WIDTH;
        if (!offRoad && (distance >= 0 || along > 0)) distance = along;
    }

    void returnToPost(Spacing spacing) {
        walkTo(homeX, homeY, spacing, null);
    }

    void rejoin(Spacing spacing) {
        float joinX = rejoinRoad.x(rejoinDistance), joinY = rejoinRoad.y(rejoinDistance);
        boolean arrived = walkTo(joinX, joinY, spacing, null);
        float along = rejoinRoad.project(x, y);
        if (!arrived && (spacing.free(this, joinX, joinY) || Math.abs(along - rejoinDistance) > 2 * FOOTPRINT
            || rejoinRoad.distanceSquaredTo(x, y) > (LANE_WIDTH - FOOTPRINT) * (LANE_WIDTH - FOOTPRINT))) return;
        if (road.from != rejoinRoad.from || road.to != rejoinRoad.to) siegeSwings = 0;
        road = rejoinRoad;
        distance = along;
        rejoinRoad = null;
        offRoad = false;
        passing = null;
        passingCamp = null;
    }

    boolean walkTo(float px, float py, Spacing spacing, Road lane) {
        float dx = px - x, dy = py - y;
        float remaining = (float)Math.sqrt(dx * dx + dy * dy);
        if (remaining < .01f) return true;
        if (budget < 0) {
            budget = (float)type.speed / HZ;
            if (type == Card.FROG) {
                hopPhase = (hopTick + 1f) / HOP_TICKS;
                budget = hopTick < HOP_TICKS ? budget * HOP_CYCLE / HOP_TICKS : 0;
                hopTick = (hopTick + 1) % HOP_CYCLE;
            }
        }
        float step = Math.min(remaining, budget);
        float beforeX = x, beforeY = y;
        spacing.move(this, dx * step / remaining, dy * step / remaining, lane);
        float travelled = (float)Math.sqrt(distanceSquared(beforeX, beforeY));
        budget -= step;
        moved += travelled;
        travel += travelled;
        if (Math.abs(x - beforeX) > .01f) facingLeft = x < beforeX;
        return distanceSquared(px, py) < .0001f;
    }

    boolean hit(Match.Events events) {
        cooldown = type.interval;
        Match.Hit hit = type == Card.DRAGON || type == Card.GOLEM ? Match.Hit.HEAVY : Match.Hit.MELEE;
        boolean landed = target.takeDamage(owner, type.beats(target.type) ? COUNTER_DAMAGE : type.damage, x, y, events, hit);
        if (landed) showStrike(target.x, target.y);
        return landed;
    }

    private void showStrike(float impactX, float impactY) {
        face(impactX);
        if (type == Card.FROG) {
            tongueTicks = TONGUE_TICKS;
            tongueX = impactX;
            tongueY = impactY;
        } else if (type.projectileSpeed() == 0) {
            float distance = (float)Math.sqrt(distanceSquared(impactX, impactY));
            float scale = Math.min(8, distance / 3) / Math.max(.01f, distance);
            lungeX = (impactX - x) * scale;
            lungeY = (impactY - y) * scale;
            lunge = LUNGE_TICKS;
        }
    }

    void face(float targetX) {
        if (Math.abs(targetX - x) > .01f) facingLeft = targetX < x;
    }

    private float lungeAmount() {
        float wave = (float)Math.sin(Math.PI * (LUNGE_TICKS - lunge) / LUNGE_TICKS);
        return lunge == 0 ? 0 : wave * wave;
    }

    float drawX() { return x + recoilX() + lungeX * lungeAmount(); }
    float drawY() { return y + recoilY() + lungeY * lungeAmount(); }

    float tongueProgress() {
        if (tongueTicks == 0) return 0;
        int age = TONGUE_TICKS - tongueTicks + 1;
        return age <= TONGUE_EXTEND ? age / (float)TONGUE_EXTEND
            : (TONGUE_TICKS + 1 - age) / (float)(TONGUE_TICKS + 1 - TONGUE_EXTEND);
    }

    boolean takeDamage(Faction attacker, int damage, float fromX, float fromY, Match.Events events) {
        return takeDamage(attacker, damage, fromX, fromY, events, Match.Hit.UNKNOWN);
    }

    boolean takeDamage(Faction attacker, int damage, float fromX, float fromY, Match.Events events, Match.Hit hit) {
        if (hp <= 0 || damage <= 0) return false;
        hp -= damage;
        float length = (float)Math.sqrt(distanceSquared(fromX, fromY));
        recoilX = length == 0 ? 0 : (x - fromX) * 5 / length;
        recoilY = length == 0 ? 0 : (y - fromY) * 5 / length;
        recoil = RECOIL_TICKS;
        events.creatureHit(this, hit);
        if (hp <= 0) {
            attacker.kills++;
            owner.combat.death(this);
            events.creatureKilled(this, hit);
        }
        return true;
    }

    float recoilX() { return recoilX * recoil / RECOIL_TICKS; }
    float recoilY() { return recoilY * recoil / RECOIL_TICKS; }
    boolean recoiling() { return recoil >= RECOIL_TICKS - 1; }

    boolean advance(Faction enemy, Spacing spacing) {
        if (atWall(enemy.side) && enemy.alive()) {
            if (cooldown == 0) {
                cooldown = type.interval;
                if (++siegeSwings == SIEGE_SWINGS) {
                    enemy.incoming += type.siege;
                    siegeSwings = 0;
                    showStrike(x - enemy.side.forwardX * FOOTPRINT, y - enemy.side.forwardY * FOOTPRINT);
                    return true;
                }
            }
            return false;
        }
        if (distance < 0) {
            float gateX = road.x(0), gateY = road.y(0);
            int slot = distance > -LANE_WIDTH ? spacing.gateSlot(this, road, false) : 0;
            if (slot != Integer.MIN_VALUE) {
                gateX = road.gateX(false, slot);
                gateY = road.gateY(false, slot);
            }
            if (walkTo(gateX, gateY, spacing, null) || road.project(x, y) > 0
                && road.distanceSquaredTo(x, y) <= LANE_WIDTH * LANE_WIDTH) {
                distance = road.project(x, y);
            } else {
                distance = -(float)Math.sqrt(distanceSquared(road.x(0), road.y(0)));
            }
            if (distance < 0) return false;
        }
        float aim = road.steeringDistance(distance);
        if (passing != null && (passing.hp <= 0 || distance > road.project(passing.x, passing.y) + FOOTPRINT
            || distanceSquared(passing.x, passing.y) > 3 * LANE_WIDTH * LANE_WIDTH || road.length - distance < 2 * LANE_WIDTH)) {
            passing = null;
        }
        if (passingCamp != null && (passingCamp.remaining == 0
            || distance > road.project(passingCamp.x, passingCamp.y) + CAMP_SOLID + FOOTPRINT)) passingCamp = null;
        int slot = aim == road.length ? spacing.gateSlot(this, road, true) : 0;
        if (passing != null || passingCamp != null) {
            float next = Math.min(road.length, aim + 1);
            float dx = road.x(next) - road.x(aim), dy = road.y(next) - road.y(aim);
            walkTo(road.x(aim) + passOffset * dy, road.y(aim) - passOffset * dx, spacing, road);
        } else if (slot != 0 && slot != Integer.MIN_VALUE) {
            walkTo(road.gateX(true, slot), road.gateY(true, slot), spacing, road);
        } else if (walkTo(road.x(aim), road.y(aim), spacing, road) && aim < road.length && budget > 0) {
            // Spend the remainder on the far side of a vertex.
            float next = road.steeringDistance(aim);
            walkTo(road.x(next), road.y(next), spacing, road);
        }
        distance = road.project(x, y);
        return false;
    }

    void yieldTo(Creature blocker, float dx, float dy) {
        if (passing != null || passingCamp != null || road.length - distance < 2 * LANE_WIDTH) return;
        passing = blocker;
        // Keep the chosen passing side until clear, so steering back to the center cannot pin a faster follower.
        int clearance = LANE_WIDTH - 6;
        passOffset = (blocker.x - x) * dy - (blocker.y - y) * dx > 0 ? -clearance : clearance;
    }

    void yieldTo(Campfire campfire) {
        if (passingCamp != null) return;
        passing = null;
        passingCamp = campfire;
        float along = road.project(campfire.x, campfire.y);
        float next = Math.min(road.length, along + 1);
        float dx = road.x(next) - road.x(along), dy = road.y(next) - road.y(along);
        float across = (campfire.x - road.x(along)) * dy - (campfire.y - road.y(along)) * dx;
        passOffset = across > 0 ? 6 - LANE_WIDTH : LANE_WIDTH - 6;
    }

    void setSpawn(float px, float py) {
        x = homeX = px;
        y = homeY = py;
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
        setSpawn(base.x + dx * scale, base.y + dy * scale);
    }
}
