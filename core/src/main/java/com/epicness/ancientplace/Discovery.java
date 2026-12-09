package com.epicness.ancientplace;

/** Frozen appearance of the creature before it is removed from the match. */
final class Discovery {
    final Pairing pairing;
    final Side side;
    final float x, y, lift;
    final boolean goofy, facingLeft;

    Discovery(Pairing pairing, Creature unit, int tick) {
        this.pairing = pairing;
        side = unit.owner.side;
        x = unit.x;
        y = unit.y;
        lift = unit.lift(tick);
        goofy = unit.goofy;
        facingLeft = unit.facingLeft;
    }
}
