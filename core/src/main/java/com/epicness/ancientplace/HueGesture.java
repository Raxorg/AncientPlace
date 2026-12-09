package com.epicness.ancientplace;

/** Converts a captured setup gesture into one saved hue on release. */
final class HueGesture {
    private final HueProfile profile;
    private int preview = HueProfile.DEFAULT;

    HueGesture(HueProfile profile) { this.profile = profile; }

    boolean active() { return preview != HueProfile.DEFAULT; }
    int hue() { return active() ? preview : profile.hue(); }

    boolean begin(float fraction) {
        if (!profile.unlocked()) return false;
        preview = hueAt(fraction);
        return true;
    }

    void drag(float fraction) {
        if (active()) preview = hueAt(fraction);
    }

    void release(float fraction) {
        if (!active()) return;
        profile.select(hueAt(fraction));
        cancel();
    }

    void cancel() { preview = HueProfile.DEFAULT; }

    private static int hueAt(float fraction) {
        return Math.max(0, Math.min(359, (int)(fraction * 360)));
    }
}
