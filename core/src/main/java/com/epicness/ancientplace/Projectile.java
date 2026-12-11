package com.epicness.ancientplace;

/** A tick-driven shot against one creature, with its last position retained after removal. */
final class Projectile {
    final Faction owner;
    private final Creature target;
    private final int damage;
    private final float step;
    float x, y;

    Projectile(Faction owner, Creature target, int damage, int speed, float x, float y) {
        this.owner = owner;
        this.target = target;
        this.damage = damage;
        this.step = speed / (float)Rules.HZ;
        this.x = x;
        this.y = y;
    }

    boolean advance(Match.Events events) {
        float dx = target.x - x, dy = target.y - y;
        float distanceSquared = dx * dx + dy * dy;
        if (distanceSquared <= step * step) {
            if (!target.removed) target.takeDamage(owner, damage, x, y, events, Match.Hit.PROJECTILE);
            return true;
        }
        float fraction = step / (float)Math.sqrt(distanceSquared);
        x += dx * fraction;
        y += dy * fraction;
        return false;
    }
}
