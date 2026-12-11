package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Side.*;

/** Seeded simulation checks, invoked by Gradle's matchChecks task. */
public class MatchChecks {
    public static void main(String[] args) {
        cycles();
        walls();
        cards();
        roads();
        sites();
        combat();
        ruins();
        opponents();
        economy();
        shopping();
        chests();
        scoring();
        System.out.println("Match checks passed");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void advance(Match m, int ticks) {
        for (int i = 0; i < ticks; i++) m.step();
    }

    private static void cycles() {
        Match m = new Match(new Random(39), false);
        advance(m, CYCLE);
        check(m.ticks == 0 && m.combat.marching.isEmpty(), "opening waits");
        m.start();
        m.start();
        for (Faction f : m.factions) {
            check(f.gold == START_GOLD && f.capacity() == 12 && f.population() == 7 && f.route == null,
                "starting housing and seven free opening recruits");
            int[] counts = new int[3];
            for (Creature recruit : m.combat.marching) {
                if (recruit.owner != f) continue;
                check(recruit.hp == 26, "basic recruits start at 26 HP");
                counts[f.side.sector(recruit.road.to)]++;
            }
            check(counts[0] == 2 && counts[1] == 3 && counts[2] == 2, "three middle recruits and two per side");
        }
        m.ticks = CYCLE - 1;
        m.step();
        for (Faction f : m.factions) check(f.gold == START_GOLD + INCOME && f.population() == 14, "shared payday and recruits");
        m.ticks = LIMIT - 1;
        m.step();
        check(m.finished && m.winner == null && m.ticks == LIMIT, "ten minute tie");
        check(m.at(SOUTH).gold == START_GOLD + INCOME && m.at(SOUTH).population() == 14, "no 26th payday or recruit");
    }

    private static void cards() {
        Match m = new Match(new Random(39), false);
        Faction f = m.at(SOUTH);
        check(f.bag.size() == 25, "preset size");
        for (int i = 0; i < f.bag.size(); i++) f.bag.set(i, i < HAND ? Card.BIRD : Card.FISH);
        for (int i = 0; i < HAND; i++) f.hand[i] = Card.BIRD;
        m.toggle(0);
        m.toggle(1);
        m.toggle(2);
        check(m.replacements == 2 && !m.selected[2], "selection limit");
        m.toggle(1);
        m.toggle(3);
        m.start();
        check(f.hand[0] == Card.FISH && f.hand[3] == Card.FISH && f.hand[1] == Card.BIRD
            && f.hand[2] == Card.BIRD && f.bag.get(0) == Card.BIRD, "replace selected from outside hand");
        m.toggle(1);
        check(!m.selected[1], "opening confirmed once");
        Card first = f.hand[0] = Card.FROG;
        check(f.take(0) && f.gold == START_GOLD && !f.take(1), "pickup lifts without paying");
        advance(m, CYCLE);
        check(f.hand[0] != null && f.held == first, "drag stays active across reset");
        Card refill = f.hand[0];
        check(!f.place(999, 999) && f.gold == START_GOLD + INCOME && f.hand[0] == refill, "reject outside drop and preserve refill");
        Creature behind = new Creature(f, Card.FISH, 40, SOUTH.y - 100);
        check(behind.x == 40 && behind.y == SOUTH.y - 100 && SOUTH.creaturePlacementArea(behind.x, behind.y),
            "backyard spawn keeps the accepted coordinates");
        while (f.population() < f.capacity()) {
            m.combat.enter(m.combat.spawn(f, Card.STICKMAN, SOUTH.x, SOUTH.y), null);
        }
        check(!f.canTake(Card.FISH) && f.bag.size() == BAG_SIZE, "full housing blocks future hand plays");
    }

    private static void economy() {
        Match m = new Match(new Random(4), false);
        Faction f = m.at(SOUTH);
        f.gold = 30;
        for (Card type : new Card[]{Card.TREE, Card.TREE}) {
            check(lift(f, type) && f.place(SOUTH.x, SOUTH.y), "valid structure");
        }
        check(f.capacity() == START_CAP, "starting housing");
        for (int i = 0; i < START_CAP - 1; i++) f.home.add(new Creature(f, Card.FROG, f.side.x + i * 27, f.side.y));
        startWithoutRecruits(m);
        m.ticks = CYCLE - 1;
        for (Site site : f.sites) if (site.type == Card.TREE) site.remaining = 1;
        check(f.population() == START_CAP - 1 && lift(f, Card.FROG), "lift before production");
        m.step();
        int excess = 1 + CASTLE_LANES.length;
        check(f.population() == START_CAP + excess, "both trees before castle overflow");
        check(!f.place(SOUTH.x, SOUTH.y), "filled housing rejects an old drag");
        f.route = new Road(SOUTH, EAST);
        for (Site site : f.sites) if (site.type == Card.TREE) site.remaining = 1;
        for (int tick = 0; tick < 8 * HZ && !f.home.isEmpty(); tick++) m.step();
        check(f.population() == START_CAP + excess && f.home.isEmpty() && !f.canTake(Card.BIRD)
            && f.waitingRecruits() == 2, "marchers occupy slots and trees wait");
        int deaths = 0;
        for (Creature unit : m.combat.marching) {
            if (unit.owner == f && deaths++ < excess) unit.hp = 0;
        }
        m.step();
        check(f.population() == START_CAP && f.waitingRecruits() == 2, "full after deaths");
        for (Creature unit : m.combat.marching) {
            if (unit.owner == f) {
                unit.hp = 0;
                break;
            }
        }
        m.step();
        check(f.population() == START_CAP + 1 && f.home.isEmpty() && f.waitingRecruits() == 0, "mid-cycle batch");
        f.route = null;
        for (Site site : f.sites) {
            if (site.type == Card.TREE) check(site.remaining == TREE_PERIOD, "waiting earned no progress");
        }
        for (int i = 0; i < TREE_PERIOD; i++) f.produce();
        check(f.waitingRecruits() == 2 && lift(f, Card.HOUSE), "one waiting bird per tree");
        f.place(SOUTH.x, SOUTH.y);
        check(f.population() == START_CAP + 3 && f.capacity() == START_CAP + HOUSE_CAP && f.waitingRecruits() == 0,
            "house releases immediately");
        while (f.built < f.sites.length) {
            check(lift(f, Card.HOUSE) && f.place(SOUTH.x, SOUTH.y), "available site");
        }
        check(!f.canTake(Card.TREE), "no vacant site");
    }

    private static void sites() {
        Match m = new Match(new Random(4), false);
        Faction f = m.at(SOUTH);
        f.gold = 40;
        for (Faction base : m.factions) {
            for (Site site : base.sites) {
                check(base.side.sector(site.x, site.y) == site.sector, "rotated site");
            }
        }
        for (int i = 0; i < SITES_PER_SECTOR; i++) {
            check(lift(f, Card.TREE), "tree drag");
            Site preview = f.resolve(-130, SOUTH.y + 60, true).site;
            f.place(-130, SOUTH.y + 60);
            check(preview.sector == 2 && preview.type == Card.TREE, "prefer west");
        }
        check(lift(f, Card.TREE) && f.resolve(-130, SOUTH.y + 60, true).site.sector == 1, "full sector fallback");
        f.place(-130, SOUTH.y + 60);
        f.route = new Road(SOUTH, EAST);
        for (Site site : f.sites) site.remaining = 1;
        f.produce();
        check(m.combat.marching.size() == 6 && m.combat.marching.get(0).road.to == NORTH
            && m.combat.marching.get(5).road.to == WEST, "trees ignore direct orders");
    }

    private static void shopping() {
        boolean north = false, east = false;
        for (int seed = 0; seed < 20; seed++) {
            Match m = new Match(new Random(seed));
            m.start();
            for (Opponent ai : m.opponents) {
                check(ai.shopTick >= SHOP_MIN && ai.shopTick <= SHOP_MAX, "delay in range");
                ai.shopTick = SHOP_MIN;
            }
            for (int i = 0; i < OFFERS; i++) m.shop.stock[i] = Card.HOUSE;
            m.shop.resolve(m);
            check(m.shop.buyers[0] == null, "no early bids");
            m.ticks = SHOP_MIN;
            Faction player = m.at(SOUTH);
            check(m.shop.buy(player, 0), "human wins same step");
            m.shop.resolve(m);
            Faction buyer = m.shop.buyers[1];
            north |= buyer == m.at(NORTH);
            east |= buyer == m.at(EAST);
            int remaining = START_GOLD - Card.HOUSE.cost;
            check(player.gold == remaining && player.purchased() == Card.HOUSE && player.bag.size() == BAG_SIZE,
                "locked on purchase");
            check(m.shop.buy(player, 2) && m.shop.buyers[2] == player && player.gold == remaining - Card.HOUSE.cost,
                "another available offer replaces the occupied slot");
            check(m.shop.buyers[0] == player && buyer.gold == remaining && buyer.bag.size() == BAG_SIZE,
                "winning AI pays once and places");
            check(m.at(WEST).gold + m.at(NORTH).gold + m.at(EAST).gold == 2 * START_GOLD + remaining, "losers keep gold");
            check(player.takePurchase(), "purchased card can be placed");
            player.place(SOUTH.x, SOUTH.y);
            check(player.purchased() == null && player.gold == remaining - Card.HOUSE.cost && player.bag.size() == BAG_SIZE,
                "prepaid placement consumes the slot and preserves both gold and bag size");
        }
        check(north && east, "both AI contenders can win");
    }

    private static Creature march(Match m, Card card, Side from, Side to, float fraction) {
        Creature c = new Creature(m.at(from), card, from.x, from.y);
        c.enter(new Road(from, to));
        c.distance = c.road.length * fraction;
        c.x = c.road.x(c.distance);
        c.y = c.road.y(c.distance);
        m.combat.marching.add(c);
        return c;
    }

    private static void startWithoutRecruits(Match m) {
        m.start();
        m.combat.marching.clear();
    }

    private static void roads() {
        for (Side from : ALL) {
            for (Side to : ALL) {
                if (from == to) continue;
                Road road = new Road(from, to), reverse = new Road(to, from);
                for (float d = 0; d < road.length; d += 5) {
                    float x = road.x(d), y = road.y(d);
                    check(road.contains(x, y) && Math.abs(reverse.x(reverse.length - d) - x) < .01f
                        && Math.abs(reverse.y(reverse.length - d) - y) < .01f, "shared path");
                }
            }
        }
        Match m = new Match(new Random(3), false);
        Faction f = m.at(SOUTH);
        startWithoutRecruits(m);
        f.route = new Road(SOUTH, EAST);
        for (int i = 0; i < 2; i++) {
            lift(f, Card.BIRD);
            f.place(SOUTH.x, SOUTH.y);
        }
        m.step();
        f.route = new Road(SOUTH, NORTH);
        advance(m, DISPATCH);
        check(m.combat.marching.get(0).road.to == EAST && m.combat.marching.get(1).road.to == NORTH,
            "only new departures switch");
    }

    private static void combat() {
        for (Card a : Card.values()) {
            for (Card b : Card.values()) {
                if (!a.beats(b)) continue;
                for (int count = 1; count <= 2; count++) {
                    Match m = new Match(new Random(1), false);
                    startWithoutRecruits(m);
                    march(m, a, SOUTH, NORTH, .46f);
                    for (int i = 0; i < count; i++) {
                        Creature opponent = march(m, b, NORTH, SOUTH, .46f);
                        opponent.x += i * (2 * FOOTPRINT + 1);
                    }
                    for (int tick = 0; tick < 12 * HZ && m.at(SOUTH).kills + m.at(NORTH).kills == 0; tick++) m.step();
                    check(m.at(count == 1 ? SOUTH : NORTH).kills == 1, "counter and pair " + a);
                }
            }
        }
        Match m = new Match(new Random(2), false);
        startWithoutRecruits(m);
        Creature bird = march(m, Card.BIRD, SOUTH, NORTH, .49f);
        Creature fish = march(m, Card.FISH, WEST, EAST, .49f);
        m.step();
        check(bird.target == fish && fish.target == bird, "crossing interception");
        m.at(WEST).incoming = WALL;
        m.step();
        check(m.combat.marching.size() == 1, "troops vanish on defeat");
        advance(m, 19 * HZ);
        check(m.at(NORTH).hp < WALL, "advance and siege");
    }

    private static void ruins() {
        Match m = new Match(new Random(8), false);
        startWithoutRecruits(m);
        Creature siege = march(m, Card.FROG, SOUTH, NORTH, 1);
        Creature late = march(m, Card.BIRD, SOUTH, NORTH, .9f);
        m.at(NORTH).incoming = WALL;
        m.step();
        check(siege.road.from == NORTH && (siege.road.to == WEST || siege.road.to == EAST),
            "immediate onward choice");
        check(late.road.from == SOUTH && late.distance > .9f * late.road.length, "finish approach");
        m.at(WEST).incoming = WALL;
        advance(m, 4 * HZ);
        check(late.road.from == NORTH && late.road.to == EAST && late.distance < 0, "only living rival");
        advance(m, 12 * HZ);
        check(late.distance > 0 && late.owner.home.isEmpty(), "cross ruins without returning");
        m.ticks = CYCLE - 1;
        m.step();
        Creature recruit = m.combat.marching.get(m.combat.marching.size() - 2 * CASTLE_LANES.length + 1);
        check(recruit.owner == m.at(SOUTH) && recruit.road.to == NORTH && m.at(NORTH).population() == 0,
            "castle keeps supplying the fallen destination");
    }

    private static void opponents() {
        Match m = new Match(new Random(39));
        m.start();
        for (Opponent ai : m.opponents) {
            Faction base = ai.faction;
            while (base.population() < START_CAP) {
                m.combat.enter(m.combat.spawn(base, Card.STICKMAN, base.side.x, base.side.y), null);
            }
            base.hand[0] = Card.HOUSE;
        }
        advance(m, 6 * HZ);
        for (Opponent ai : m.opponents) {
            check(ai.faction.gold < START_GOLD && (ai.style == Opponent.Style.BUILDER || ai.faction.route != null), "AI deploys");
        }
    }

    private static void chests() {
        Match m = new Match(new Random(39), false);
        m.start();
        advance(m, 2 * CYCLE - 1);
        check(!m.chestWarning(), "plain disc");
        m.step();
        check(m.chestWarning(), "third cycle warning");
        advance(m, CYCLE - 1);
        check(m.chests.isEmpty(), "no early wave");
        m.combat.marching.clear();
        march(m, Card.FROG, WEST, SOUTH, .7f);
        m.step();
        check(!m.chestWarning() && m.chests.size() == 4, "first wave at 72 seconds");
        for (Chest site : m.chests) {
            check(site.road.from.x != site.road.to.x && site.road.from.y != site.road.to.y
                && Math.abs(site.distance - site.road.length / 2) < .01f, "perimeter corners");
        }
        Chest held = m.chests.get(0);
        check(held.progress == 1 && held.claimant == m.at(WEST), "immediate reverse coverage");
        m.chests.subList(1, 4).clear();
        m.ticks = 6 * CYCLE - 1;
        m.step();
        check(m.chests.size() == 4 && m.chests.contains(held) && held.progress == 2, "preserve occupied site");

        m.combat.marching.clear();
        Chest chest = new Chest(new Road(WEST, NORTH));
        march(m, Card.FISH, WEST, NORTH, .8f);
        for (int i = 0; i < 30; i++) chest.step(m.combat.marching);
        check(chest.progress == 30 && chest.claimant == m.at(WEST), "already past");
        march(m, Card.BIRD, NORTH, WEST, .51f);
        march(m, Card.FISH, WEST, NORTH, .49f);
        chest.step(m.combat.marching);
        check(chest.contested && chest.progress == 30, "frozen");
        m.combat.marching.remove(2);
        m.combat.marching.remove(0);
        for (int i = 0; i < 30; i++) chest.step(m.combat.marching);
        check(chest.progress == 0 && chest.claimant == null, "erased");
        for (int i = 1; i < CAPTURE; i++) check(!chest.step(m.combat.marching), "no early claim");
        int gold = m.at(NORTH).gold;
        check(chest.step(m.combat.marching) && m.at(NORTH).gold == gold + PAYOUT
            && m.at(NORTH).chests == 1, "reverse direction reward");
    }

    private static void scoring() {
        Match m = new Match(new Random(39), false);
        m.start();
        m.ticks = LIMIT - 1;
        Faction blue = m.at(SOUTH);
        blue.hp = 82;
        blue.kills = 9;
        blue.chests = 2;
        m.at(WEST).kills = 99;
        m.at(WEST).incoming = WALL;
        m.step();
        check(m.winner == blue && blue.score() == 101 && blue.hp == 82, "GDD survivor scoring");
    }

    private static void walls() {
        for (int count = 3; count <= 4; count++) {
            Match m = new Match(new Random(39));
            m.start();
            for (int i = 0; i < count; i++) m.factions[i].incoming = 111;
            m.step();
            check(m.finished && m.winner == (count == 3 ? m.at(EAST) : null), "simultaneous hits");
        }
    }
}
