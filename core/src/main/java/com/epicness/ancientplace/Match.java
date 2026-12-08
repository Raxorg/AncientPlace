package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Match {
    final Faction[] factions = new Faction[Side.ALL.length];
    final Random random;
    final Combat combat = new Combat();
    final Shop shop = new Shop();
    final Opponent[] opponents;
    int ticks;
    int redraws = REDRAWS;
    boolean started, finished;
    Faction winner;

    Match(Random random) {
        this(random, true);
    }

    Match(Random random, boolean withAI) {
        this.random = random;
        for (Side side : Side.ALL) factions[side.ordinal()] = new Faction(side);
        opponents = withAI ? new Opponent[]{new Opponent(at(Side.WEST)), new Opponent(at(Side.NORTH)),
            new Opponent(at(Side.EAST))} : new Opponent[0];
        for (Faction faction : factions) faction.draw(random);
        shop.refresh(random);
    }

    void redraw() {
        if (started || redraws == 0) return;
        at(Side.SOUTH).draw(random);
        redraws--;
    }

    Faction at(Side side) {
        return factions[side.ordinal()];
    }

    void start() {
        if (started) return;
        started = true;
        for (Opponent ai : opponents) ai.plan(this);
    }

    void step() {
        if (!started || finished) return;
        ticks++;
        if (ticks % CYCLE != 0) shop.resolve(this);
        for (Opponent ai : opponents) ai.step(this);
        combat.step(this);
        resolveWalls();
        combat.removeDefeated();
        if (!finished && ticks % CYCLE == 0) {
            for (Faction faction : factions) {
                if (!faction.alive()) continue;
                faction.gold += INCOME;
                faction.produce();
                faction.draw(random);
            }
            shop.refresh(random);
            for (Opponent ai : opponents) ai.plan(this);
        }
    }

    private void resolveWalls() {
        int survivors = 0, best = -1;
        Faction leader = null;
        for (Faction faction : factions) {
            faction.hp = Math.max(0, faction.hp - faction.incoming);
            faction.incoming = 0;
            if (!faction.alive()) {
                faction.paid = null;
                faction.home.clear();
                continue;
            }
            survivors++;
            int score = faction.score();
            if (score > best) {
                best = score;
                leader = faction;
            } else if (score == best) {
                leader = null;
            }
        }
        if (survivors <= 1 || ticks == LIMIT) {
            finished = true;
            winner = leader;
        }
    }
}
