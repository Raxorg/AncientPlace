package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;

/** Bounded, tick-stamped presentation events. Skull lifetimes are tracked separately. */
final class BattleEffects {
    static final int CAPACITY = 64, RESERVED = 8;
    static final int DEATH_CLUSTER_TICKS = 6, DEATH_CLUSTER_RADIUS = 96;

    enum Kind {
        IMPACT(4.5f, 0), RANGED_IMPACT(5, 0), WALL_HIT(11, 1), COLLAPSE(24, 2),
        PLACE(11, 1), EQUIP(10, 1), HEAL(12, 0), CHEST(21, 2), RESTOCK(9, 1), DEATH_DOTS(9, 0);

        final float life;
        final int priority;

        Kind(float life, int priority) {
            this.life = life;
            this.priority = priority;
        }
    }

    static final class Effect {
        final Kind kind;
        final float x, y;
        final Side side;
        final int tick, seed;
        final boolean ranged;

        Effect(Kind kind, float x, float y, Side side, int tick, int seed, boolean ranged) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.side = side;
            this.tick = tick;
            this.seed = seed;
            this.ranged = ranged;
        }

        float progress(float tick) { return (tick - this.tick) / kind.life; }
    }

    final List<Effect> active = new ArrayList<>(CAPACITY);
    private int tick, sequence;

    void beginTick(int tick) {
        this.tick = tick;
        active.removeIf(effect -> effect.progress(tick) >= 1);
    }

    void add(Kind kind, float x, float y, Side side) {
        add(kind, x, y, side, false);
    }

    void add(Kind kind, float x, float y, Side side, boolean ranged) {
        int limit = kind.priority == 2 ? CAPACITY : CAPACITY - RESERVED;
        if (active.size() >= limit) {
            int replace = -1, lowest = kind.priority;
            for (int i = 0; i < active.size(); i++) {
                int priority = active.get(i).kind.priority;
                if (priority < lowest || replace < 0 && priority == lowest) {
                    replace = i;
                    lowest = priority;
                }
            }
            if (replace < 0) return;
            active.remove(replace);
        }
        active.add(new Effect(kind, x, y, side, tick, ++sequence, ranged));
    }

    void death(DeathEffect newest, List<DeathEffect> deaths) {
        for (int i = deaths.size() - 1; i >= 0; i--) {
            DeathEffect previous = deaths.get(i);
            if (newest.tick - previous.tick > DEATH_CLUSTER_TICKS) break;
            if (!near(newest.x, newest.y, previous.x, previous.y)) continue;
            active.removeIf(effect -> effect.kind == Kind.DEATH_DOTS && tick - effect.tick <= DEATH_CLUSTER_TICKS
                && near(newest.x, newest.y, effect.x, effect.y));
            return;
        }
        add(Kind.DEATH_DOTS, newest.x, newest.y, newest.side);
    }

    private boolean near(float x, float y, float px, float py) {
        float dx = x - px, dy = y - py;
        return dx * dx + dy * dy <= DEATH_CLUSTER_RADIUS * DEATH_CLUSTER_RADIUS;
    }

    boolean collapseVisible(float visualTick) {
        for (Effect effect : active) {
            if (effect.kind == Kind.COLLAPSE && effect.progress(visualTick) < 1) return true;
        }
        return false;
    }
}
