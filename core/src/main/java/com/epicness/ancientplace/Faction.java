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
    Card paid;
    Road route;
    int departure, kills;
    int hp = WALL, gold = INCOME, incoming;

    Faction(Side side) {
        this.side = side;
        for (Card card : Card.values()) {
            for (int i = 0; i < PRESET[card.ordinal()]; i++) bag.add(card);
        }
    }

    void draw(Random random) {
        // Shuffle entries, keeping duplicates as distinct bag slots.
        for (int i = 0; i < HAND; i++) {
            Collections.swap(bag, i, i + random.nextInt(bag.size() - i));
            hand[i] = bag.get(i);
        }
    }

    int capacity() {
        return START_CAP;
    }

    boolean canBuy(Card card) {
        return alive() && paid == null && card != null && gold >= card.cost && home.size() < capacity();
    }

    boolean take(int index) {
        Card card = hand[index];
        if (!canBuy(card)) return false;
        paid = card;
        gold -= card.cost;
        hand[index] = null;
        return true;
    }

    void place(float x, float y) {
        if (paid == null) return;
        home.add(new Creature(this, paid, x, y));
        paid = null;
    }

    boolean alive() {
        return hp > 0;
    }

    int score() {
        return hp;
    }
}
