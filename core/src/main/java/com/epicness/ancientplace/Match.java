package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Match {
    final Faction[] factions = new Faction[Side.ALL.length];
    final Random random;
    final Combat combat = new Combat();
    final Shop shop = new Shop();
    final List<Chest> chests = new ArrayList<>();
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

    float cycleFraction() {
        return ticks % CYCLE / (float)CYCLE;
    }

    float sinceRefresh() {
        return ticks < CYCLE ? Float.MAX_VALUE : (ticks % CYCLE) / (float)HZ;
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
        applyDamage();
        combat.removeDefeated();
        if ((ticks - FIRST_CHEST) % SPAWN_PERIOD == 0) spawnChest();
        for (int i = chests.size() - 1; i >= 0; i--) {
            if (chests.get(i).step(combat.marching)) chests.remove(i);
        }
        checkResult();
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

    private void spawnChest() {
        Road chosen = null;
        int choices = 0;
        for (Faction a : factions) {
            for (Faction b : factions) {
                if (!a.alive() || !b.alive() || a.side.ordinal() >= b.side.ordinal()) continue;
                boolean occupied = false;
                for (Chest chest : chests) {
                    if (chest.onRoad(a.side, b.side)) occupied = true;
                }
                if (!occupied && random.nextInt(++choices) == 0) chosen = new Road(a.side, b.side);
            }
        }
        if (chosen != null) chests.add(new Chest(chosen, .18f + random.nextFloat() * .64f));
    }

    private void applyDamage() {
        for (Faction faction : factions) {
            faction.hp = Math.max(0, faction.hp - faction.incoming);
            faction.incoming = 0;
            if (!faction.alive()) {
                faction.paid = null;
                faction.route = null;
                faction.home.clear();
            }
        }
    }

    private void checkResult() {
        int survivors = 0, best = -1;
        Faction leader = null;
        for (Faction faction : factions) {
            if (!faction.alive()) continue;
            if (faction.route != null && !at(faction.route.to).alive()) faction.route = null;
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
