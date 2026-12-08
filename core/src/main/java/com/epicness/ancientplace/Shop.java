package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Shop {
    interface PurchaseListener {
        void onPurchase(Card card, Side buyer, int offer);
    }

    final Card[] stock = new Card[OFFERS];
    final Faction[] buyers = new Faction[OFFERS];
    PurchaseListener aiPurchases;

    void refresh(Random random) {
        for (int i = 0; i < OFFERS; i++) {
            stock[i] = SHOP_POOL[random.nextInt(SHOP_POOL.length)];
            buyers[i] = null;
        }
    }

    // Input pays immediately before the next simulation step. A paid offer is locked,
    // so any human input on the same step takes priority over AI bids.
    boolean buy(Faction buyer, int slot) {
        if (buyers[slot] != null || !buyer.purchase(stock[slot])) return false;
        buyers[slot] = buyer;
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
            if (winner != null && buy(winner.faction, i)) {
                if (aiPurchases != null) aiPurchases.onPurchase(stock[i], winner.faction.side, i);
                winner.placePurchase(m);
            }
        }
    }
}
