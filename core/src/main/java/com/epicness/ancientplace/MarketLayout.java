package com.epicness.ancientplace;

/** World coordinates of the shared market, anchored behind the human's castle. */
final class MarketLayout {
    static final int WIDTH = 544, HEIGHT = 376, OFFER_WIDTH = 104, OFFER_HEIGHT = 120;
    private static final int OFFER_SPACING = 114, OFFER_ROW = -105, RIGHT = 740, REAR = 340;
    final int x, y;

    MarketLayout(Side human) {
        x = human.x + human.forwardY * RIGHT - human.forwardX * REAR;
        y = human.y - human.forwardX * RIGHT - human.forwardY * REAR;
    }

    int offerX(int index) {
        return x + (2 * index - 3) * OFFER_SPACING / 2;
    }

    int offerY(int index) {
        return y + OFFER_ROW;
    }

    int offerAt(float px, float py) {
        for (int i = 0; i < Rules.OFFERS; i++) {
            if (Math.abs(px - offerX(i)) <= OFFER_WIDTH / 2f && Math.abs(py - offerY(i)) <= OFFER_HEIGHT / 2f) return i;
        }
        return -1;
    }

    float distanceSquaredTo(float px, float py) {
        float dx = Math.max(0, Math.abs(px - x) - WIDTH / 2f), dy = Math.max(0, Math.abs(py - y) - HEIGHT / 2f);
        return dx * dx + dy * dy;
    }
}
