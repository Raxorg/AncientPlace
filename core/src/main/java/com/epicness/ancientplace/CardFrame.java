package com.epicness.ancientplace;

final class CardFrame {
    static final int PRICE_INSET = 16;
    static float step(float width, float height) {
        return Math.min(5, Math.min(width, height) / 8);
    }

    static boolean contains(float x, float y, float width, float height) {
        float dx = width / 2 - Math.abs(x), dy = height / 2 - Math.abs(y);
        float step = step(width, height);
        return dx >= 0 && dy >= 0 && (dx >= 2 * step || dy >= step) && (dy >= 2 * step || dx >= step);
    }
}
