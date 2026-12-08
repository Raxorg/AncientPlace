package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

/** Simple wave orders. Green's all-frog preference is intentional. */
class Opponent {
    final Faction faction;
    private int nextPlay;

    Opponent(Faction faction) {
        this.faction = faction;
        if (faction.side == Side.WEST) {
            for (int i = 0; i < faction.bag.size(); i++) faction.bag.set(i, Card.FROG);
        }
    }

    void plan(Match m) {
        if (!faction.alive()) return;
        chooseRoad(m);
        nextPlay = m.ticks + AI_FIRST;
    }

    private void chooseRoad(Match m) {
        Side target = null;
        int choices = 0;
        for (Faction rival : m.factions) {
            if (rival != faction && rival.alive() && m.random.nextInt(++choices) == 0) target = rival.side;
        }
        if (target != null) faction.route = new Road(faction.side, target);
    }

    void step(Match m) {
        if (!faction.alive()) return;
        if (faction.route == null || !m.at(faction.route.to).alive()) chooseRoad(m);
        if (m.ticks < nextPlay) return;
        nextPlay += AI_INTERVAL;
        for (int i = 0; i < HAND; i++) {
            if (faction.take(i)) {
                faction.place(faction.side.x, faction.side.y);
                break;
            }
        }
    }
}
