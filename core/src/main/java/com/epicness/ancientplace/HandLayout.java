package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.HAND;

final class HandLayout {
    static final int BASE_Y = 62, WIDTH = 104, HEIGHT = 122;
    private static final int STEP = 97, LIFT = 17;
    private static final int[] DRAW_ORDER = {0, 3, 1, 2};
    private int hovered = -1;

    static int centerX(int slot) { return 640 + (2 * slot - 3) * STEP / 2; }
    static int centerY(int slot) { return BASE_Y + (slot == 0 || slot == 3 ? -4 : 4); }
    static float angle(int slot) { return (1.5f - slot) * 5; }
    static int drawSlot(int index) { return DRAW_ORDER[index]; }

    static boolean contains(int slot, float x, float y, boolean lifted) {
        double rotation = Math.toRadians(angle(slot));
        float dx = x - centerX(slot), dy = y - centerY(slot) - (lifted ? LIFT : 0);
        return CardFrame.contains((float)(dx * Math.cos(rotation) + dy * Math.sin(rotation)),
            (float)(-dx * Math.sin(rotation) + dy * Math.cos(rotation)), WIDTH, HEIGHT);
    }

    static int baseSlot(float x, float y, Card[] hand) {
        for (int i = HAND - 1; i >= 0; i--) {
            int slot = drawSlot(i);
            if (hand[slot] != null && contains(slot, x, y, false)) return slot;
        }
        return -1;
    }

    void hover(float x, float y, Card[] hand) {
        if (hovered >= 0 && hand[hovered] != null
            && (contains(hovered, x, y, true) || contains(hovered, x, y, false))) return;
        hovered = baseSlot(x, y, hand);
    }

    int slotAt(float x, float y, Card[] hand) {
        // Input first hits the actual lifted rectangle, then the other visible cards from front to back.
        if (hovered >= 0 && hand[hovered] != null && contains(hovered, x, y, true)) return hovered;
        for (int i = HAND - 1; i >= 0; i--) {
            int slot = drawSlot(i);
            if (slot != hovered && hand[slot] != null && contains(slot, x, y, false)) return slot;
        }
        return -1;
    }

    int hovered() { return hovered; }
    void clear() { hovered = -1; }
    int drawY(int slot) { return centerY(slot) + (hovered == slot ? LIFT : 0); }

    boolean blocks(float x, float y) {
        for (int i = 0; i < HAND; i++) {
            if (contains(i, x, y, false) || i == hovered && contains(i, x, y, true)) return true;
        }
        return false;
    }
}
