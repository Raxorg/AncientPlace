package com.epicness.ancientplace;

/** The presentation can outlive both the creature and the match's final simulation tick. */
final class DeathEffect {
    final float x, y;
    final int tick;
    final Side side;

    DeathEffect(Creature unit, int tick) {
        x = unit.x;
        y = unit.y;
        side = unit.owner.side;
        this.tick = tick;
    }
}
