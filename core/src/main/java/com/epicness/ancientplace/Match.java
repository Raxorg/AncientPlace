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
    final boolean[] selected = new boolean[HAND];
    int replacements;
    boolean started, finished;
    Faction winner;

    Match(Random random) {
        this(random, true);
    }

    Match(Random random, boolean withAI) {
        this.random = random;
        for (Side side : Side.ALL) factions[side.ordinal()] = new Faction(side, combat.marching);
        opponents = withAI ? new Opponent[]{new Opponent(at(Side.WEST)), new Opponent(at(Side.NORTH)),
            new Opponent(at(Side.EAST))} : new Opponent[0];
        for (Faction faction : factions) faction.draw(random);
        shop.refresh(random);
    }

    void toggle(int slot) {
        if (started || (!selected[slot] && replacements == MAX_REPLACEMENTS)) return;
        selected[slot] = !selected[slot];
        replacements += selected[slot] ? 1 : -1;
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
        Faction player = at(Side.SOUTH);
        // The partial shuffle left all four opening entries at the front of the bag.
        int next = HAND;
        for (int i = 0; i < HAND; i++) {
            if (selected[i]) player.hand[i] = player.drawEntry(random, next++);
        }
        started = true;
        for (Faction faction : factions) faction.recruit(random);
        for (Opponent ai : opponents) ai.plan(this);
    }

    void step() {
        if (!started || finished) return;
        ticks++;
        if (ticks % CYCLE != 0) shop.resolve(this);
        for (Opponent ai : opponents) ai.step(this);
        combat.step(this);
        applyDamage();
        combat.resolveFalls(this);
        for (Faction f : factions) {
            if (f.alive()) f.produce();
        }
        if (ticks % (CHEST_CYCLES * CYCLE) == 0) refillChests();
        for (int i = chests.size() - 1; i >= 0; i--) {
            if (chests.get(i).step(combat.marching)) chests.remove(i);
        }
        checkResult();
        if (!finished && ticks % CYCLE == 0) {
            for (Faction faction : factions) {
                if (!faction.alive()) continue;
                faction.gold += INCOME;
                faction.draw(random);
                faction.recruit(random);
            }
            shop.refresh(random);
            for (Opponent ai : opponents) ai.plan(this);
        }
    }

    boolean chestWarning() {
        return !finished && (ticks / CYCLE + 1) % CHEST_CYCLES == 0;
    }

    private void refillChests() {
        for (Road site : Chest.SITES) {
            boolean occupied = false;
            for (Chest chest : chests) {
                if (chest.road == site) occupied = true;
            }
            if (!occupied) chests.add(new Chest(site));
        }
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
