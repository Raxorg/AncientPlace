package com.epicness.ancientplace;

/** A single selected hue follows the human across factions and sessions. */
final class HueProfile {
    static final int DEFAULT = -1;

    interface Storage {
        boolean unlocked();
        int hue();
        void saveUnlock();
        void saveHue(int hue);
        void clearProgress();
    }

    private final Storage storage;
    private boolean unlocked;
    private int hue;

    HueProfile(Storage storage) {
        this.storage = storage;
        unlocked = storage.unlocked();
        hue = unlocked ? normalized(storage.hue()) : DEFAULT;
    }

    boolean unlocked() { return unlocked; }
    int hue() { return hue; }

    void completeMatch() {
        if (unlocked) return;
        unlocked = true;
        storage.saveUnlock();
    }

    void select(int value) {
        value = normalized(value);
        if (!unlocked || hue == value) return;
        hue = value;
        storage.saveHue(hue);
    }

    void resetProgress() {
        storage.clearProgress();
        unlocked = false;
        hue = DEFAULT;
    }

    private static int normalized(int value) {
        if (value == DEFAULT) return DEFAULT;
        return (value % 360 + 360) % 360;
    }
}
