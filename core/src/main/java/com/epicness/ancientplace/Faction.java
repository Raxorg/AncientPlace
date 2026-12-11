package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Faction {
    final Side side;
    final List<Card> bag = new ArrayList<>();
    final Card[] hand = new Card[HAND];
    final List<Creature> home = new ArrayList<>();
    final List<Creature> waiting = new ArrayList<>();
    final Combat combat;
    final Mine mine;
    final Site[] sites = new Site[3 * SITES_PER_SECTOR];
    final Road[] lanes = new Road[3];
    Opponent opponent;
    int extraHousing, buildingIncome, built, lastIncome;
    Card held, purchased;
    boolean placingPurchase;
    private int sourceSlot = -1;
    private long deal, sourceDeal;
    Road route;
    int departure, kills, chests;
    int hp = WALL, gold = START_GOLD, incoming;

    Faction(Side side, Combat combat, List<Card> startingBag) {
        this.side = side;
        this.combat = combat;
        mine = new Mine(side);
        for (int i = 0; i < lanes.length; i++) lanes[i] = Road.between(side, side.destination(i));
        for (int i = 0; i < sites.length; i++) sites[i] = new Site(side, i);
        bag.addAll(startingBag);
    }

    static List<Card> preset() {
        List<Card> cards = new ArrayList<>(BAG_SIZE);
        cards.addAll(Collections.nCopies(3, Card.BIRD));
        cards.addAll(Collections.nCopies(3, Card.FISH));
        cards.addAll(Collections.nCopies(3, Card.FROG));
        cards.addAll(Collections.nCopies(4, Card.HOUSE));
        cards.addAll(Collections.nCopies(2, Card.TREE));
        cards.addAll(Collections.nCopies(2, Card.STICKMAN));
        Collections.addAll(cards, Card.SWORD, Card.HORSE, Card.CANNON, Card.GOLEM, Card.DRAGON,
            Card.TOWER, Card.WINDMILL, Card.PICKAXE);
        return cards;
    }

    void draw(Random random) {
        // Shuffle entries, keeping duplicates as distinct bag slots.
        deal++;
        for (int i = 0; i < HAND; i++) hand[i] = drawEntry(random, i);
    }

    Card drawEntry(Random random, int i) {
        Collections.swap(bag, i, i + random.nextInt(bag.size() - i));
        return bag.get(i);
    }

    int capacity() {
        return START_CAP + extraHousing;
    }

    int income() {
        return INCOME + buildingIncome + miningIncome();
    }

    int miningIncome() {
        return mine.active() ? MINING_INCOME : 0;
    }

    void collectIncome() {
        lastIncome = income();
        gold += lastIncome;
    }

    int population() {
        int count = home.size() + waiting.size();
        for (Creature unit : combat.marching) {
            if (unit.owner == this) count++;
        }
        return count;
    }

    int readyAttackers() {
        int ready = 0;
        for (Creature unit : home) if (unit.hp > 0 && unit.canFight()) ready++;
        return ready;
    }

    Site openSite(int sector) {
        for (Site site : sites) if (site.sector == sector && site.type == null) return site;
        return null;
    }

    boolean canPlace(Card card) {
        if (!alive() || held != null || card == null || !card.matches(side)) return false;
        if (card.tool()) return preferredToolTarget(card) != null;
        if (card == Card.CAMP) return true;
        return card.building() ? built < sites.length : population() < capacity();
    }

    boolean canTake(Card card) {
        return canPlace(card) && gold >= card.cost;
    }

    boolean take(int index) {
        Card card = hand[index];
        if (!canLift(card)) return false;
        held = card;
        sourceSlot = index;
        sourceDeal = deal;
        hand[index] = null;
        return true;
    }

    private boolean canLift(Card card) {
        return alive() && held == null && card != null && card.matches(side);
    }

    boolean canTakePurchase() {
        return canPlace(purchased);
    }

    boolean takePurchase() {
        if (!canLift(purchased)) return false;
        held = purchased;
        placingPurchase = true;
        return true;
    }

    boolean place(float x, float y) {
        return release(x, y, true).legal();
    }

    Placement resolve(float x, float y, boolean battlefield) {
        Placement.Status status = Placement.Status.VALID;
        Site site = null;
        Creature target = null;
        if (!battlefield || !alive() || held == null || !held.matches(side)
            || (held != Card.CAMP && !held.tool() && !side.placementArea(x, y))) {
            status = Placement.Status.OUTSIDE;
        } else if (!placingPurchase && gold < held.cost) {
            status = Placement.Status.GOLD;
        } else if (held.tool()) {
            target = toolTarget(held, x, y);
            if (target == null) status = Placement.Status.TARGET;
        } else if (held == Card.CAMP) {
            if (!combat.campfireClear(x, y)) status = Placement.Status.BLOCKED;
        } else if (held.building()) {
            site = nearestOpenSite(x, y);
            if (site == null) status = Placement.Status.SITE;
        } else if (population() >= capacity()) {
            status = Placement.Status.HOUSING;
        } else {
            // Preserve a small inset at the wall so the creature's footprint fits its drop.
            float dx = x - side.x, dy = y - side.y;
            float radius = BASE_RADIUS - FOOTPRINT;
            float scale = radius / Math.max(radius, (float)Math.sqrt(dx * dx + dy * dy));
            x = side.x + dx * scale;
            y = side.y + dy * scale;
        }
        return new Placement(status, x, y, site, target);
    }

    Placement release(float x, float y, boolean battlefield) {
        Placement placement = resolve(x, y, battlefield);
        if (!placement.legal()) {
            cancelPlacement();
            return placement;
        }
        if (!placingPurchase) gold -= held.cost;
        if (placement.target != null) {
            placement.target.equipment = held;
            if (held == Card.PICKAXE && placement.target.type == Card.STICKMAN) mine.assign(placement.target);
        } else if (placement.site != null) {
            build(placement.site);
        } else if (held == Card.CAMP) {
            combat.campfires.add(new Campfire(this, placement.x, placement.y));
        } else {
            combat.enter(combat.spawn(this, held, placement.x, placement.y), null);
        }
        if (placingPurchase) {
            bag.add(purchased);
            purchased = null;
        }
        clearPlacement();
        return placement;
    }

    boolean canReturnHeld() {
        return held != null && (placingPurchase || sourceSlot >= 0 && sourceDeal == deal);
    }

    void cancelPlacement() {
        if (held != null && sourceSlot >= 0 && sourceDeal == deal) hand[sourceSlot] = held;
        clearPlacement();
    }

    void clearPlacement() {
        held = null;
        sourceSlot = -1;
        placingPurchase = false;
    }

    boolean canEquip(Card tool, Creature unit) {
        if (!alive() || unit.owner != this || unit.hp <= 0 || unit.equipment != null) return false;
        if (tool == Card.SWORD) return unit.type == Card.STICKMAN && unit.road == null;
        if (tool != Card.PICKAXE) return false;
        if (unit.type == Card.STICKMAN) return unit.road == null && mine.available();
        return unit.type == Card.DRAGON || unit.type == Card.GOLEM;
    }

    Creature preferredToolTarget(Card tool) {
        for (Creature unit : home) {
            if (unit.type == Card.STICKMAN && canEquip(tool, unit)) return unit;
        }
        if (tool == Card.PICKAXE) {
            for (Creature unit : home) if (canEquip(tool, unit)) return unit;
            for (Creature unit : combat.marching) if (canEquip(tool, unit)) return unit;
        }
        return null;
    }

    Creature toolTarget(Card tool, float x, float y) {
        Creature target = nearestToolTarget(tool, home, x, y, null);
        return tool == Card.PICKAXE ? nearestToolTarget(tool, combat.marching, x, y, target) : target;
    }

    private Creature nearestToolTarget(Card tool, List<Creature> units, float x, float y, Creature target) {
        float best = target == null ? EQUIP_REACH * EQUIP_REACH : target.distanceSquared(x, y);
        for (Creature unit : units) {
            if (!canEquip(tool, unit)) continue;
            float distance = unit.distanceSquared(x, y);
            if (distance > best || distance == best && target != null) continue;
            best = distance;
            target = unit;
        }
        return target;
    }

    private Site nearestOpenSite(float x, float y) {
        int sector = side.sector(x, y);
        Site nearest = null;
        float best = Float.MAX_VALUE;
        for (Site site : sites) {
            if (site.type != null) continue;
            if (nearest != null && nearest.sector == sector && site.sector != sector) continue;
            float dx = site.x - x, dy = site.y - y;
            if (nearest == null || dx * dx + dy * dy < best || site.sector == sector && nearest.sector != sector) {
                best = dx * dx + dy * dy;
                nearest = site;
            }
        }
        return nearest;
    }

    private void build(Site site) {
        site.type = held;
        site.remaining = held.productionPeriod();
        built++;
        buildingIncome += held.incomeBonus();
        if (held.housingBonus() > 0) {
            extraHousing += held.housingBonus();
            releaseReady();
        }
    }

    boolean demolish(Site site) {
        if (!alive() || held != null || site == null || site.type == null) return false;
        for (Site owned : sites) {
            if (owned != site) continue;
            buildingIncome -= site.type.incomeBonus();
            extraHousing -= site.type.housingBonus();
            built--;
            site.type = null;
            site.remaining = site.cooldown = 0;
            site.shotTick = -DEFENSE_PULSE_TICKS;
            return true;
        }
        return false;
    }

    Site buildingAt(float x, float y) {
        Site nearest = null;
        float best = 39 * 39;
        for (Site site : sites) {
            float dx = x - site.x, dy = y - site.y;
            float distance = dx * dx + dy * dy;
            if (site.type != null && distance < best) {
                best = distance;
                nearest = site;
            }
        }
        return nearest;
    }

    void produce() {
        for (Site b : sites) {
            if (b.produces() && b.remaining > 0) b.remaining--;
        }
        releaseReady();
    }

    int waitingRecruits() {
        int count = 0;
        for (Site b : sites) {
            if (b.produces() && b.remaining == 0) count++;
        }
        return count;
    }

    private void releaseReady() {
        // One housing check for the entire batch, including recruits held at zero.
        if (population() >= capacity()) return;
        for (Site b : sites) {
            if (!b.produces() || b.remaining > 0) continue;
            b.remaining = b.type.productionPeriod();
            send(b.type.recruit(), b.x, b.y, lanes[b.sector]);
        }
    }

    void recruit(Random random) {
        // Castle production ignores both housing and direct deployment orders.
        releaseReady();
        for (int lane : CASTLE_LANES) {
            send(RECRUITS[random.nextInt(RECRUITS.length)], side.x, side.y, lanes[lane]);
        }
    }

    private void send(Card card, float x, float y, Road lane) {
        combat.enter(combat.spawn(this, card, x, y), lane);
    }

    boolean alive() {
        return hp > 0;
    }

    int score() {
        return hp * HP_POINTS + kills * KILL_POINTS + chestPoints();
    }

    int chestPoints() {
        return chests * CHEST_POINTS;
    }
}
