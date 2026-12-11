package com.epicness.ancientplace;

/** Tick-driven flight tracks one creature or travels toward one fixed gate. */
final class Projectile {
    final Faction owner;
    private final Creature target;
    private final Faction wall;
    private final float gateX, gateY;
    private final int damage;
    private final float step;
    float x, y;

    Projectile(Faction owner, Creature target, int damage, int speed, float x, float y) {
        this(owner, target, null, damage, speed, x, y, 0, 0);
    }

    Projectile(Faction owner, Faction wall, int damage, int speed, float x, float y, float gateX, float gateY) {
        this(owner, null, wall, damage, speed, x, y, gateX, gateY);
    }

    private Projectile(Faction owner, Creature target, Faction wall, int damage, int speed, float x, float y, float gateX, float gateY) {
        this.owner = owner;
        this.target = target;
        this.wall = wall;
        this.gateX = gateX;
        this.gateY = gateY;
        this.damage = damage;
        this.step = speed / (float)Rules.HZ;
        this.x = x;
        this.y = y;
    }

    boolean advance(Match.Events events) {
        float dx = (wall == null ? target.x : gateX) - x;
        float dy = (wall == null ? target.y : gateY) - y;
        float distanceSquared = dx * dx + dy * dy;
        if (distanceSquared <= step * step) {
            if (wall != null) {
                if (wall.alive()) wall.incoming += damage;
            } else if (!target.removed) target.takeDamage(owner, damage, x, y, events, Match.Hit.PROJECTILE);
            return true;
        }
        float fraction = step / (float)Math.sqrt(distanceSquared);
        x += dx * fraction;
        y += dy * fraction;
        return false;
    }
}
