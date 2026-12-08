package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Match {
    final Faction[] factions = new Faction[Side.ALL.length];
    final Random random;
    final Combat combat = new Combat();
    int ticks;
    int redraws = REDRAWS;
    boolean started, finished;
    Faction winner;

    Match(Random random) {
        this.random = random;
        for (Side side : Side.ALL) factions[side.ordinal()] = new Faction(side);
        for (Faction faction : factions) faction.draw(random);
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
        started = true;
    }

    void step() {
        if (!started || finished) return;
        ticks++;
        combat.step(this);
        resolveWalls();
        combat.removeDefeated();
        if (!finished && ticks % CYCLE == 0) {
            for (Faction faction : factions) {
                if (!faction.alive()) continue;
                faction.gold += INCOME;
                faction.draw(random);
            }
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
