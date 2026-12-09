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
    private final Combat combat;
    final Mine mine;
    final Site[] sites = new Site[3 * SITES_PER_SECTOR];
    final Road[] lanes = new Road[3];
    Opponent opponent;
    int extraHousing, buildingIncome, built, lastIncome;
    Card held, purchased;
    boolean placingPurchase;
    private int toolSlot = -1;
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
        return card.building() ? built < sites.length : population() < capacity();
    }

    boolean canTake(Card card) {
        return canPlace(card) && gold >= card.cost;
    }

    boolean pay(Card card) {
        if (card == null || card.tool() || !canTake(card)) return false;
        held = card;
        gold -= card.cost;
        return true;
    }

    boolean take(int index) {
        Card card = hand[index];
        if (card != null && card.tool()) {
            if (!canTake(card)) return false;
            held = card;
            toolSlot = index;
        } else if (!pay(card)) return false;
        hand[index] = null;
        return true;
    }

    boolean canTakePurchase() {
        return canPlace(purchased);
    }

    boolean takePurchase() {
        if (!canTakePurchase()) return false;
        held = purchased;
        placingPurchase = true;
        return true;
    }

    boolean place(float x, float y) {
        if (held == null) return false;
        if (held.tool()) return equip(toolTarget(held, x, y));
        if (held.building()) build(x, y);
        else combat.enter(combat.spawn(this, held, x, y), null);
        finishPlacement();
        return true;
    }

    boolean equip(Creature target) {
        if (held == null || !held.tool()) return false;
        if (target == null || !canEquip(held, target) || !placingPurchase && gold < held.cost) {
            if (toolSlot >= 0) hand[toolSlot] = held;
            clearPlacement();
            return false;
        }
        target.equipment = held;
        if (held == Card.PICKAXE && target.type == Card.STICKMAN) mine.assign(target);
        if (!placingPurchase) gold -= held.cost;
        finishPlacement();
        return true;
    }

    private void finishPlacement() {
        if (placingPurchase) {
            bag.add(purchased);
            purchased = null;
        }
        clearPlacement();
    }

    void clearPlacement() {
        held = null;
        toolSlot = -1;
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

    Site preview(float x, float y) {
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

    private void build(float x, float y) {
        preview(x, y).type = held;
        built++;
        buildingIncome += held.incomeBonus();
        if (held.housingBonus() > 0) {
            extraHousing += held.housingBonus();
            releaseReady();
        }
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
            b.remaining = PRODUCTION_PERIOD;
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
