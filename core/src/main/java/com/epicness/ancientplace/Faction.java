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
    private final List<Creature> marching;
    final Site[] sites = new Site[3 * SITES_PER_SECTOR];
    final Road[] lanes = new Road[3];
    int houses, windmills, built, lastIncome;
    Card held, purchased;
    boolean placingPurchase;
    private int swordSlot = -1;
    Road route;
    int departure, kills, chests;
    int hp = WALL, gold = INCOME, incoming;

    Faction(Side side, List<Creature> marching, List<Card> startingBag) {
        this.side = side;
        this.marching = marching;
        for (int i = 0; i < lanes.length; i++) lanes[i] = new Road(side, side.destination(i));
        for (int i = 0; i < sites.length; i++) sites[i] = new Site(side, i);
        bag.addAll(startingBag);
    }

    static List<Card> preset() {
        List<Card> cards = new ArrayList<>(BAG_SIZE);
        for (Card card : Card.values()) {
            cards.addAll(Collections.nCopies(PRESET[card.ordinal()], card));
        }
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
        return START_CAP + houses * HOUSE_CAP;
    }

    int income() {
        return INCOME + windmills * WINDMILL_INCOME;
    }

    void collectIncome() {
        lastIncome = income();
        gold += lastIncome;
    }

    int population() {
        int count = home.size();
        for (Creature unit : marching) {
            if (unit.owner == this) count++;
        }
        return count;
    }

    boolean canBuy(Card card) {
        return alive() && purchased == null && card != null && gold >= card.cost;
    }

    boolean purchase(Card card) {
        if (!canBuy(card)) return false;
        gold -= card.cost;
        purchased = card;
        return true;
    }

    private boolean canPlace(Card card) {
        if (!alive() || held != null || card == null) return false;
        if (card == Card.SWORD) return unarmedStickman() != null;
        return card.building() ? built < sites.length : population() < capacity();
    }

    boolean canTake(Card card) {
        return canPlace(card) && gold >= card.cost;
    }

    boolean pay(Card card) {
        if (card == Card.SWORD || !canTake(card)) return false;
        held = card;
        gold -= card.cost;
        return true;
    }

    boolean take(int index) {
        Card card = hand[index];
        if (card == Card.SWORD) {
            if (!canTake(card)) return false;
            held = card;
            swordSlot = index;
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
        if (held == Card.SWORD) {
            Creature target = swordTarget(x, y);
            if (target == null || !placingPurchase && gold < held.cost) {
                if (swordSlot >= 0) hand[swordSlot] = held;
                clearPlacement();
                return false;
            }
            target.armed = true;
            if (!placingPurchase) gold -= held.cost;
        } else if (held.building()) build(x, y);
        else home.add(new Creature(this, held, x, y));
        if (placingPurchase) {
            bag.add(purchased);
            purchased = null;
        }
        clearPlacement();
        return true;
    }

    void clearPlacement() {
        held = null;
        swordSlot = -1;
        placingPurchase = false;
    }

    Creature unarmedStickman() {
        for (Creature unit : home) {
            if (!unit.canFight()) return unit;
        }
        return null;
    }

    Creature swordTarget(float x, float y) {
        Creature target = null;
        float best = EQUIP_REACH * EQUIP_REACH;
        for (Creature unit : home) {
            if (unit.canFight()) continue;
            float distance = unit.distanceSquared(x, y);
            if (distance > best) continue;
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
        if (held == Card.WINDMILL) windmills++;
        if (held == Card.HOUSE) {
            houses++;
            releaseReady();
        }
    }

    void produce() {
        for (Site b : sites) {
            if (b.type == Card.TREE && b.remaining > 0) b.remaining--;
        }
        releaseReady();
    }

    int waitingBirds() {
        int count = 0;
        for (Site b : sites) {
            if (b.type == Card.TREE && b.remaining == 0) count++;
        }
        return count;
    }

    private void releaseReady() {
        // One housing check for the entire batch, including birds held at zero.
        if (population() >= capacity()) return;
        for (Site b : sites) {
            if (b.type != Card.TREE || b.remaining > 0) continue;
            b.remaining = TREE_PERIOD;
            send(Card.BIRD, b.x, b.y, lanes[b.sector]);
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
        Creature unit = new Creature(this, card, x, y);
        unit.marchToGate(lane);
        marching.add(unit);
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
