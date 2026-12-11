package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

class Creature {
    final Faction owner;
    final Card type;
    float x, y;
    int hp, cooldown;
    int spawnOrder, campHealTicks, campHealTick = -1;
    boolean removed, mushroom, placementPending;
    int nextMovementCue;
    Road road;
    float distance;
    private float homeX, homeY;
    float moved, travel, fishMotion;
    private float budget, hopPhase;
    private int hopTick, recoil;
    private float recoilX, recoilY;
    private float lungeX, lungeY;
    private int strikeAge = -1;
    Creature strikeTarget;
    Faction strikeWall;
    float tongueX, tongueY;
    private Creature passing;
    private int passOffset;
    boolean offRoad;
    Road rejoinRoad;
    float rejoinDistance;
    Creature target;
    float targetX, targetY;
    Creature chasedTarget;
    float chaseX, chaseY;
    Card equipment;
    final boolean goofy;
    boolean engaged, facingLeft;

    boolean canFight() {
        return type != Card.STICKMAN || equipment == Card.SWORD;
    }

    float battlefieldSize() { return type.battlefieldSize() * (mushroom ? 3 : 1); }

    int separation(Creature other) { return type.footprint() + other.type.footprint(); }

    boolean inAttackRange(Creature target) {
        int range = type.attackRange();
        if (range == 0) range = separation(target) + MELEE_GAP;
        return distanceSquared(target.x, target.y) <= range * range;
    }

    int attackDamage(Creature enemy) {
        int base = enemy == null ? type.damage + type.wallBonus : type.beats(enemy.type) ? COUNTER_DAMAGE : type.damage;
        if (equipment == Card.SWORD) base += type == Card.STICKMAN ? STICKMAN_SWORD_DAMAGE : SWORD_DAMAGE;
        return base * (mushroom ? 2 : 1);
    }

    float lift(int ticks) {
        if (engaged || windingUp()) return 0;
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

    boolean canAttackWall(Side side) {
        if (type.projectileSpeed() == 0) return atWall(side);
        int range = type.attackRange();
        return road != null && road.to == side && onRoad()
            && distanceSquared(road.x(road.length), road.y(road.length)) <= range * range;
    }

    void marchToGate(Road next) {
        road = next;
        offRoad = false;
        rejoinRoad = null;
        passing = null;
        distance = -Math.max(.01f, (float)Math.sqrt(distanceSquared(next.x(0), next.y(0))));
    }

    void beginTick() {
        moved = 0;
        budget = -1;
        if (recoil > 0) recoil--;
        if (strikeAge >= 0 && ++strikeAge >= (type == Card.FROG ? TONGUE_TICKS : LUNGE_TICKS)) strikeAge = -1;
    }

    void finishTick() {
        if (type != Card.FISH) return;
        float amount = Math.min(1, moved * HZ / type.speed);
        fishMotion += (amount - fishMotion) * .42f;
    }

    void pursue(Spacing spacing) {
        chasedTarget = target;
        chaseX = targetX - x;
        chaseY = targetY - y;
        walkTo(targetX, targetY, spacing, null);
        if (road == null || distance < 0) return;
        float along = road.project(x, y);
        offRoad |= distanceSquared(road.x(along), road.y(along)) > LANE_WIDTH * LANE_WIDTH;
        if (!offRoad && (distance >= 0 || along > 0)) distance = along;
    }

    void returnToPost(Spacing spacing) {
        walkTo(homeX, homeY, spacing, null);
    }

    void rejoin(Spacing spacing) {
        float along = rejoinRoad.project(x, y);
        int innerLane = LANE_WIDTH - type.footprint();
        if (distanceSquared(rejoinRoad.x(along), rejoinRoad.y(along)) > innerLane * innerLane) {
            walkTo(rejoinRoad.x(rejoinDistance), rejoinRoad.y(rejoinDistance), spacing, null);
            along = rejoinRoad.project(x, y);
            if (distanceSquared(rejoinRoad.x(along), rejoinRoad.y(along)) > innerLane * innerLane) return;
        }
        road = rejoinRoad;
        distance = along;
        rejoinRoad = null;
        offRoad = false;
        passing = null;
    }

    boolean walkTo(float px, float py, Spacing spacing, Road lane) {
        float dx = px - x, dy = py - y;
        float remaining = (float)Math.sqrt(dx * dx + dy * dy);
        if (remaining < .01f) return true;
        if (budget < 0) {
            budget = type.speed / HZ;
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

    void windup(Creature target, Faction wall, float impactX, float impactY) {
        cooldown = type.interval;
        strikeTarget = target;
        strikeWall = wall;
        strikeAge = 0;
        aimStrike(impactX, impactY);
    }

    boolean windingUp() { return strikeTarget != null || strikeWall != null; }

    boolean strikeReady() { return windingUp() && strikeAge == (type == Card.FROG ? TONGUE_EXTEND : LUNGE_WINDUP); }

    void cancelStrike() {
        strikeTarget = null;
        strikeWall = null;
    }

    void resolveStrike(Match.Events events) {
        if (strikeWall != null) {
            strikeWall.hitWall(attackDamage(null), road.x(road.length), road.y(road.length), false);
        } else {
            Match.Hit hit = type == Card.DRAGON || type == Card.GOLEM ? Match.Hit.HEAVY : Match.Hit.MELEE;
            strikeTarget.takeDamage(owner, attackDamage(strikeTarget), x, y, events, hit);
        }
        cancelStrike();
    }

    void aimStrike(float impactX, float impactY) {
        face(impactX);
        if (type == Card.FROG) {
            tongueX = impactX;
            tongueY = impactY;
        } else {
            float distance = (float)Math.sqrt(distanceSquared(impactX, impactY));
            float scale = Math.min(8, distance / 3) / Math.max(.01f, distance);
            lungeX = (impactX - x) * scale;
            lungeY = (impactY - y) * scale;
        }
    }

    void face(float targetX) {
        if (Math.abs(targetX - x) > .01f) facingLeft = targetX < x;
    }

    private float lungeAmount() {
        if (strikeAge < 0 || type == Card.FROG) return 0;
        float progress = strikeAge <= LUNGE_WINDUP ? strikeAge / (float)LUNGE_WINDUP
            : (LUNGE_TICKS - strikeAge) / (float)(LUNGE_TICKS - LUNGE_WINDUP);
        return progress * progress * (3 - 2 * progress);
    }

    float drawX() { return x + recoilX() + lungeX * lungeAmount(); }
    float drawY() { return y + recoilY() + lungeY * lungeAmount(); }

    float tongueProgress() {
        if (strikeAge < 0 || type != Card.FROG) return 0;
        return strikeAge <= TONGUE_EXTEND ? strikeAge / (float)TONGUE_EXTEND
            : (TONGUE_TICKS - strikeAge) / (float)(TONGUE_TICKS - TONGUE_EXTEND);
    }

    boolean takeDamage(Faction attacker, int damage, float fromX, float fromY, Match.Events events) {
        return takeDamage(attacker, damage, fromX, fromY, events, Match.Hit.UNKNOWN);
    }

    boolean takeDamage(Faction attacker, int damage, float fromX, float fromY, Match.Events events, Match.Hit hit) {
        return takeDamage(attacker, damage, fromX, fromY, events, hit, false);
    }

    boolean takeDamage(Faction attacker, int damage, float fromX, float fromY, Match.Events events, Match.Hit hit, boolean rangedBurst) {
        if (hp <= 0 || damage <= 0) return false;
        hp -= damage;
        float length = (float)Math.sqrt(distanceSquared(fromX, fromY));
        recoilX = length == 0 ? 0 : (x - fromX) * 5 / length;
        recoilY = length == 0 ? 0 : (y - fromY) * 5 / length;
        recoil = RECOIL_TICKS;
        owner.combat.effects.add(rangedBurst ? BattleEffects.Kind.RANGED_IMPACT : BattleEffects.Kind.IMPACT, x, y, attacker.side);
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

    void advance(Spacing spacing) {
        if (distance < 0) {
            float gateX = road.x(0), gateY = road.y(0);
            int slot = distance > -LANE_WIDTH ? spacing.gateSlot(this, road, false) : 0;
            if (slot != Integer.MIN_VALUE) {
                gateX = road.gateX(false, slot);
                gateY = road.gateY(false, slot);
            }
            if (walkTo(gateX, gateY, spacing, null)) {
                distance = road.project(x, y);
            } else {
                distance = -(float)Math.sqrt(distanceSquared(road.x(0), road.y(0)));
            }
            if (distance < 0) return;
        }
        float aim = Math.min(road.length, distance + LANE_WIDTH);
        if (passing != null && (passing.hp <= 0 || distance > road.project(passing.x, passing.y) + type.footprint()
            || distanceSquared(passing.x, passing.y) > 3 * LANE_WIDTH * LANE_WIDTH || road.length - distance < 2 * LANE_WIDTH)) {
            passing = null;
        }
        int slot = aim == road.length ? spacing.gateSlot(this, road, true) : 0;
        if (passing != null && (distance < road.firstLength) == (aim < road.firstLength)) {
            walkTo(road.x(aim) + passOffset * road.forwardY(aim), road.y(aim) - passOffset * road.forwardX(aim), spacing, road);
        } else if (slot != 0 && slot != Integer.MIN_VALUE) {
            walkTo(road.gateX(true, slot), road.gateY(true, slot), spacing, road);
        } else walkTo(road.x(aim), road.y(aim), spacing, road);
        distance = road.project(x, y);
    }

    void yieldTo(Creature blocker) {
        if (passing != null || road.length - distance < 2 * LANE_WIDTH) return;
        passing = blocker;
        // Keep the chosen passing side until clear, so steering back to the center cannot pin a faster follower.
        int clearance = Math.min(LANE_WIDTH - 1, separation(blocker) + 2);
        passOffset = (blocker.x - x) * road.forwardY(distance) - (blocker.y - y) * road.forwardX(distance) > 0
            ? -clearance : clearance;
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
        setSpawn(x, y);
    }
}
