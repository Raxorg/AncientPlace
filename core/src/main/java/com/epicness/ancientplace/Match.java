package com.epicness.ancientplace;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Match {
    enum Hit { MELEE, HEAVY, PROJECTILE, UNKNOWN }

    interface Events {
        default void marketReset(boolean newChests) {}
        default void chestAwarded(Chest chest, boolean player) {}
        default void creatureMoved(Creature unit, int tick) {}
        default void cannonShot(Creature unit) {}
        default void launched(Card source, float x, float y, int tick) {}
        default void wallDamaged(Faction faction, boolean player, int tick) {}
        default void creatureHit(Creature unit) {}
        default void creatureHit(Creature unit, Hit hit) { creatureHit(unit); }
        default void creatureKilled(Creature unit, Hit hit) { creatureKilled(unit); }
        default void creatureKilled(Creature unit) {}
        default void campHealed(Campfire fire, int tick) {}
        default void campExpired(Campfire fire) {}
        default void frustration(Creature unit, boolean incident, boolean player) {}
    }

    private static final Events NO_EVENTS = new Events() {};

    final Faction[] factions = new Faction[Side.ALL.length];
    final Random random;
    final Combat combat = new Combat();
    final Shop shop;
    final List<Chest> chests = new ArrayList<>();
    final Opponent[] opponents;
    final Faction player;
    private final Codex codex;
    private final Deque<Discovery> discoveries = new ArrayDeque<>();
    Events events = NO_EVENTS;
    Runnable onComplete = () -> {};
    int ticks;
    final boolean[] selected = new boolean[HAND];
    int replacements;
    boolean started, finished, spectating;
    private boolean completionRecorded;
    Faction winner;

    Match(Random random) {
        this(random, true);
    }

    Match(Random random, boolean withAI) {
        this(random, Side.SOUTH, Faction.preset(), withAI, new Codex(null));
    }

    Match(Random random, Side side, List<Card> bag) {
        this(random, side, bag, new Codex(null));
    }

    Match(Random random, Side side, List<Card> bag, Codex codex) {
        this(random, side, bag, true, codex);
    }

    Match(Random random, Side selectedSide, List<Card> bag, boolean withAI, Codex codex) {
        this.random = random;
        this.codex = codex;
        shop = new Shop(selectedSide);
        opponents = new Opponent[withAI ? factions.length - 1 : 0];
        for (Side side : Side.ALL) {
            Faction faction = new Faction(side, combat, side == selectedSide ? bag : Faction.preset());
            factions[side.ordinal()] = faction;
        }
        Opponent.Style[] styles = Opponent.Style.values();
        if (withAI) {
            for (int i = styles.length - 1; i > 0; i--) {
                int other = random.nextInt(i + 1);
                Opponent.Style style = styles[i];
                styles[i] = styles[other];
                styles[other] = style;
            }
        }
        for (int i = 0; i < opponents.length; i++) {
            Side side = Side.ALL[(selectedSide.ordinal() + i + 1) % factions.length];
            opponents[i] = new Opponent(at(side), styles[i]);
        }
        player = at(selectedSide);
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

    float matchFraction() { return Math.min(1, ticks / (float)LIMIT); }

    boolean finalMinute() { return ticks >= LIMIT - 60 * HZ; }

    boolean defeatChoice() { return started && !finished && !player.alive() && !spectating; }

    float sinceRefresh() {
        return ticks < CYCLE ? Float.MAX_VALUE : (ticks % CYCLE) / (float)HZ;
    }

    void start() {
        if (started) return;
        // The partial shuffle left all four opening entries at the front of the bag.
        int next = HAND;
        for (int i = 0; i < HAND; i++) {
            if (selected[i]) player.hand[i] = player.drawEntry(random, next++);
        }
        started = true;
        for (Faction faction : factions) {
            if (faction.alive()) faction.recruit(random);
        }
        for (Opponent ai : opponents) ai.plan(this);
    }

    void step() {
        if (!started || finished || discovery() != null) return;
        ticks++;
        if (ticks % CYCLE != 0) shop.resolve(this);
        for (Opponent ai : opponents) ai.step(this);
        combat.step(this);
        applyDamage();
        combat.resolveFalls(this);
        combat.stepCampfires(ticks, events);
        for (Faction f : factions) {
            if (f.alive()) {
                f.produce();
            }
        }
        boolean newChests = ticks % (CHEST_CYCLES * CYCLE) == 0 && refillChests();
        for (int i = chests.size() - 1; i >= 0; i--) {
            Chest chest = chests.get(i);
            if (chest.step(combat.marching)) {
                chests.remove(i);
                events.chestAwarded(chest, chest.claimant == player);
            }
        }
        boolean cycleBoundary = ticks % CYCLE == 0;
        if (cycleBoundary) {
            for (Faction faction : factions) resolveFrustration(faction.home);
            resolveFrustration(combat.marching);
        }
        checkResult();
        if (!completionRecorded && (finished || !player.alive())) {
            completionRecorded = true;
            onComplete.run();
        }
        if (!finished && cycleBoundary) {
            for (Faction faction : factions) {
                if (!faction.alive()) continue;
                faction.collectIncome();
                faction.draw(random);
                faction.recruit(random);
            }
            shop.refresh(random);
            for (Opponent ai : opponents) ai.plan(this);
            events.marketReset(newChests);
        }
    }

    Discovery discovery() {
        return discoveries.peekFirst();
    }

    void dismissDiscovery() {
        discoveries.pollFirst();
    }

    private void resolveFrustration(List<Creature> units) {
        for (Iterator<Creature> iterator = units.iterator(); iterator.hasNext(); ) {
            Creature unit = iterator.next();
            Pairing pairing = Pairing.of(unit);
            if (pairing == null) continue;
            int chance = FRUSTRATION_CHANCE[Math.min(unit.frustration++, FRUSTRATION_CHANCE.length - 1)];
            boolean incident = random.nextInt(100) < chance;
            boolean local = unit.owner == player;
            if (!incident) {
                events.frustration(unit, false, local);
                continue;
            }
            if (local && codex.unlock(pairing)) discoveries.addLast(new Discovery(pairing, unit, ticks));
            else events.frustration(unit, true, local);
            combat.removeFootprint(unit);
            iterator.remove();
        }
    }

    boolean chestWarning() {
        return !finished && (ticks / CYCLE + 1) % CHEST_CYCLES == 0;
    }

    private boolean refillChests() {
        boolean spawned = false;
        for (Road site : Chest.SITES) {
            boolean occupied = false;
            for (Chest chest : chests) {
                if (chest.road == site) occupied = true;
            }
            if (!occupied) {
                chests.add(new Chest(site));
                spawned = true;
            }
        }
        return spawned;
    }

    private void applyDamage() {
        for (Faction faction : factions) {
            int previous = faction.hp;
            faction.hp = Math.max(0, faction.hp - faction.incoming);
            if (faction.hp < previous) events.wallDamaged(faction, faction == player, ticks);
            faction.incoming = 0;
            if (!faction.alive()) {
                faction.clearPlacement();
                faction.purchased = null;
                faction.route = null;
                faction.mine.clear();
                for (Creature unit : faction.home) combat.removeFallen(unit);
                faction.home.clear();
                faction.waiting.clear();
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
