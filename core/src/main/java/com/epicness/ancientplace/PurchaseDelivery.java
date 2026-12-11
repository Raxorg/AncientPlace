package com.epicness.ancientplace;

/** The arrival cue and progress belong to one purchase, including consecutive copies of the same card. */
final class PurchaseDelivery {
    private static final float DURATION = .48f;
    private Shop.Purchase purchase;
    private float elapsed;

    void start(Shop.Purchase purchase) {
        this.purchase = purchase;
        elapsed = 0;
    }

    void clear() { purchase = null; }

    boolean active(Faction buyer) { return buyer.ownsPurchase(purchase); }

    float progress() { return elapsed / DURATION; }

    boolean advance(Faction buyer, float delta) {
        if (!active(buyer)) {
            clear();
            return false;
        }
        elapsed += delta;
        if (elapsed < DURATION) return false;
        clear();
        return true;
    }
}
