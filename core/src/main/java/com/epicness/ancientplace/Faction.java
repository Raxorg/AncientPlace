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
    int houses, built;
    Card paid, purchased;
    boolean placingPurchase;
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
            for (int i = 0; i < PRESET[card.ordinal()]; i++) cards.add(card);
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
        return alive() && paid == null && card != null
            && (card.building() ? built < sites.length : population() < capacity());
    }

    boolean canTake(Card card) {
        return canPlace(card) && gold >= card.cost;
    }

    boolean pay(Card card) {
        if (!canTake(card)) return false;
        paid = card;
        gold -= card.cost;
        return true;
    }

    boolean take(int index) {
        if (!pay(hand[index])) return false;
        hand[index] = null;
        return true;
    }

    boolean canTakePurchase() {
        return canPlace(purchased);
    }

    boolean takePurchase() {
        if (!canTakePurchase()) return false;
        paid = purchased;
        placingPurchase = true;
        return true;
    }

    void place(float x, float y) {
        if (paid == null) return;
        if (paid.building()) build(x, y);
        else home.add(new Creature(this, paid, x, y));
        if (placingPurchase) {
            bag.add(purchased);
            purchased = null;
            placingPurchase = false;
        }
        paid = null;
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
        preview(x, y).type = paid;
        built++;
        if (paid == Card.HOUSE) {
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
        send(RECRUITS[random.nextInt(RECRUITS.length)], side.x, side.y, lanes[1]);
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
