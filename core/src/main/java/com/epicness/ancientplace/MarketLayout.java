package com.epicness.ancientplace;

/** World coordinates of the shared market, anchored behind the human's castle. */
final class MarketLayout {
    static final int RADIUS = 186, OFFER_WIDTH = 100, OFFER_HEIGHT = 112;
    private static final int OFFER_OFFSET = 116, RIGHT = 620, REAR = 270;
    final int x, y;

    MarketLayout(Side human) {
        x = human.x + human.forwardY * RIGHT - human.forwardX * REAR;
        y = human.y - human.forwardX * RIGHT - human.forwardY * REAR;
    }

    int offerX(int index) {
        return x + (index == 0 ? -OFFER_OFFSET : index == 1 ? OFFER_OFFSET : 0);
    }

    int offerY(int index) {
        return y + (index == 2 ? OFFER_OFFSET : index == 3 ? -OFFER_OFFSET : 0);
    }

    int offerAt(float px, float py) {
        for (int i = 0; i < Rules.OFFERS; i++) {
            if (Math.abs(px - offerX(i)) <= OFFER_WIDTH / 2f && Math.abs(py - offerY(i)) <= OFFER_HEIGHT / 2f) return i;
        }
        return -1;
    }
}
