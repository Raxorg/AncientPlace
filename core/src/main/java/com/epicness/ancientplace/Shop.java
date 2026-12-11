package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Shop {
    enum OfferState { AVAILABLE, SOLD, NO_GOLD, CLOSED }

    static final class Purchase {
        final Card card;
        boolean discarded;

        Purchase(Card card) { this.card = card; }
    }

    interface PurchaseListener {
        void onPurchase(Purchase purchase, Faction buyer, int x, int y);
    }

    final Card[] stock = new Card[OFFERS];
    final Faction[] buyers = new Faction[OFFERS];
    final MarketLayout layout;
    PurchaseListener purchases;

    Shop(Side human) {
        layout = new MarketLayout(human);
    }

    Card offer(Faction buyer, int slot) {
        Card card = stock[slot];
        return card == null ? null : card.forSide(buyer.side);
    }

    OfferState state(Faction buyer, int slot) {
        if (buyers[slot] != null) return OfferState.SOLD;
        if (!buyer.alive() || stock[slot] == null) return OfferState.CLOSED;
        return buyer.gold >= offer(buyer, slot).cost ? OfferState.AVAILABLE : OfferState.NO_GOLD;
    }

    void refresh(Random random) {
        for (int i = 0; i < OFFERS; i++) {
            stock[i] = SHOP_POOL[random.nextInt(SHOP_POOL.length)];
            buyers[i] = null;
        }
    }

    // Input pays immediately before the next simulation step. A paid offer is locked,
    // so any human input on the same step takes priority over AI bids.
    boolean buy(Faction buyer, int slot) {
        if (state(buyer, slot) != OfferState.AVAILABLE) return false;
        Card card = offer(buyer, slot);
        buyer.gold -= card.cost;
        Purchase purchase = buyer.receivePurchase(card);
        buyers[slot] = buyer;
        if (purchases != null) purchases.onPurchase(purchase, buyer, layout.offerX(slot), layout.offerY(slot));
        return true;
    }

    void resolve(Match m) {
        for (Opponent ai : m.opponents) ai.bid = ai.chooseOffer(m);
        for (int i = 0; i < OFFERS; i++) {
            Opponent winner = null;
            int count = 0;
            for (Opponent ai : m.opponents) {
                if (ai.bid == i && m.random.nextInt(++count) == 0) winner = ai;
            }
            if (winner != null && buy(winner.faction, i)) winner.placePurchase(m);
        }
    }
}
