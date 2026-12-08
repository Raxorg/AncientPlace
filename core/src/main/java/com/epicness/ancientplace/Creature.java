package com.epicness.ancientplace;

class Creature {
    final Faction owner;
    final Card type;
    float x, y;

    Creature(Faction owner, Card type, float x, float y) {
        this.owner = owner;
        this.type = type;
        Side base = owner.side;
        this.x = Math.max(base.x - Side.HALF_WIDTH, Math.min(x, base.x + Side.HALF_WIDTH));
        this.y = Math.max(base.y - Side.HALF_HEIGHT, Math.min(y, base.y + Side.HALF_HEIGHT));
    }
}
