package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Shop {
    final Card[] stock = new Card[OFFERS];
    final Faction[] buyers = new Faction[OFFERS];

    void refresh(Random random) {
        Card[] pool = Card.values();
        for (int i = 0; i < OFFERS; i++) {
            stock[i] = pool[random.nextInt(pool.length)];
            buyers[i] = null;
        }
    }

    // Input pays immediately before the next simulation step. A paid offer is locked,
    // so any human input on the same step takes priority over AI bids.
    boolean buy(Faction buyer, int slot) {
        if (buyers[slot] != null || !buyer.pay(stock[slot])) return false;
        buyers[slot] = buyer;
        buyer.bag.add(stock[slot]);
        return true;
    }

    void resolve(Match m) {
        for (Opponent ai : m.opponents) ai.bid = ai.chooseOffer(this, m.ticks);
        for (int i = 0; i < OFFERS; i++) {
            Opponent winner = null;
            int count = 0;
            for (Opponent ai : m.opponents) {
                if (ai.bid == i && m.random.nextInt(++count) == 0) winner = ai;
            }
            if (winner == null) continue;
            Faction f = winner.faction;
            if (buy(f, i)) f.place(f.side.x, f.side.y);
        }
    }
}
