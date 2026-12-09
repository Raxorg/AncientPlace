package com.epicness.ancientplace;

/** A visual flight to the point hit when the shot was fired. */
final class TowerShot {
    final float x, y, targetX, targetY;
    final Side owner;
    final int tick;

    TowerShot(Site site, Creature target, Side owner, int tick) {
        x = site.x;
        y = site.y;
        targetX = target.x;
        targetY = target.y;
        this.owner = owner;
        this.tick = tick;
    }
}
