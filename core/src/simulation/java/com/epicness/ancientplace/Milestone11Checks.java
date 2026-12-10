package com.epicness.ancientplace;

import java.util.Collections;
import java.util.Random;

import static com.epicness.ancientplace.Card.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

final class Milestone11Checks {
    public static void main(String[] args) {
        liveChanges();
        acrossRefresh();
        crowdedAndPrepaid();
        productionAndDemolition();
        tongue();
        System.out.println("Milestone 11 checks passed: live release, deal identity, prepaid and queued placement, demolition, Tree production, and tongue timing");
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
    }

    private static Match match() {
        Match match = new Match(new Random(11), false);
        match.started = true;
        match.player.gold = 40;
        return match;
    }

    private static Creature enter(Match match, Card card, float x, float y) {
        Creature unit = match.combat.spawn(match.player, card, x, y);
        match.combat.enter(unit, null);
        return unit;
    }

    private static void liveChanges() {
        Match match = match();
        Faction player = match.player;
        float x = SOUTH.x, y = SOUTH.y + 70;
        player.gold = FROG.cost;
        check(lift(player, FROG) && player.gold == FROG.cost && player.population() == 0,
            "lifting neither pays nor reserves housing");
        player.gold = 0;
        check(player.release(x, y, true).status == Placement.Status.GOLD && player.hand[0] == FROG && player.gold == 0,
            "less gold at release restores this deal's creature");
        check(player.take(0), "creature can be lifted while unaffordable");
        player.gold = FROG.cost;
        check(player.place(x, y) && player.population() == 1 && player.gold == 0, "newly gained gold enables valid release");
        player.gold = 40;
        check(lift(player, FISH), "lift with room");
        while (player.population() < START_CAP) enter(match, STICKMAN, SOUTH.x, SOUTH.y);
        check(player.release(x, y, true).status == Placement.Status.HOUSING && player.hand[0] == FISH
            && player.gold == 40, "exhausted housing rejects release");

        check(lift(player, TREE), "lift structure");
        Site first = player.resolve(x, y, true).site;
        check(first != null && player.built == 0, "preview does not claim a site");
        for (Site site : player.sites) if (site.sector == first.sector) site.type = HOUSE;
        Site fallback = player.resolve(x, y, true).site;
        check(fallback != null && fallback.sector != first.sector && player.place(x, y) && fallback.type == TREE,
            "preview and release agree on the open fallback sector");
        check(lift(player, HOUSE), "lift when sites are open");
        for (Site site : player.sites) site.type = TREE;
        int gold = player.gold;
        check(player.release(x, y, true).status == Placement.Status.SITE && player.hand[0] == HOUSE && player.gold == gold,
            "last site closing restores building");
        check(player.take(0) && player.release(x, y, false).status == Placement.Status.OUTSIDE
            && player.hand[0] == HOUSE, "HUD or out-of-viewport pointer blocks snapping");
        Hud hud = new Hud(null, new Buttons());
        check(hud.blocksPlacement(HandLayout.centerX(1), Hud.HAND_Y) && hud.blocksPlacement(110, 674)
            && !hud.blocksPlacement(640, 350), "HUD regions are distinguished from open battlefield");

        Creature stickman = player.home.stream().filter(unit -> unit.type == STICKMAN).findFirst().orElseThrow();
        check(lift(player, SWORD) && player.resolve(stickman.x, stickman.y, true).target == stickman, "live tool preview");
        float oldX = stickman.x, oldY = stickman.y;
        for (Creature unit : player.home) if (unit != stickman) unit.equipment = PICKAXE;
        stickman.x += 2 * EQUIP_REACH;
        check(!player.place(oldX, oldY) && player.hand[0] == SWORD && player.gold == gold, "moved target rejects stale highlight");
        check(player.take(0) && player.resolve(stickman.x, stickman.y, true).target == stickman, "preview finds new position");
        stickman.equipment = PICKAXE;
        check(!player.place(stickman.x, stickman.y) && player.hand[0] == SWORD && player.gold == gold,
            "equipped target rejects release");
    }

    private static void acrossRefresh() {
        for (Card card : new Card[]{FROG, TREE, SWORD, CAMP}) {
            for (boolean legal : new boolean[]{false, true}) {
                Match match = match();
                Faction player = match.player;
                Creature target = card.tool() ? enter(match, STICKMAN, SOUTH.x + 150, SOUTH.y + 50) : null;
                Collections.fill(player.bag, card);
                check(lift(player, card), "lift old " + card);
                match.ticks = CYCLE - 1;
                match.step();
                check(player.held == card && player.hand[0] == card, "reset deals an identical card into source slot");
                int balance = player.gold;
                if (target != null && !legal) target.hp = 0;
                float x = target == null ? SOUTH.x + 110 : target.x;
                float y = card == CAMP ? 0 : target == null ? SOUTH.y + 180 : target.y;
                check(player.release(x, y, legal || card.tool()).legal() == legal, "release checks live state after reset");
                for (Card current : player.hand) check(current == card, "release preserves every slot in the new deal");
                check(player.held == null && player.gold == balance - (legal ? card.cost : 0), "release charges only on commit");
                if (target != null) check((target.equipment == SWORD) == legal, "only eligible target equipped");
            }
        }
    }

    private static void crowdedAndPrepaid() {
        Match match = match();
        Faction player = match.player;
        player.extraHousing = 300;
        while (player.waiting.isEmpty() && player.home.size() < 150) enter(match, STICKMAN, SOUTH.x, SOUTH.y);
        check(!player.waiting.isEmpty(), "fixture saturates nearby spawn points");
        int population = player.population(), waiting = player.waiting.size(), gold = player.gold;
        check(lift(player, FROG) && player.place(SOUTH.x, SOUTH.y) && !player.place(SOUTH.x, SOUTH.y),
            "crowded legal play commits once");
        check(player.population() == population + 1 && player.waiting.size() == waiting + 1 && player.gold == gold - FROG.cost,
            "queued hand placement reserves housing and charges once");

        match.shop.stock[0] = HOUSE;
        int bagSize = player.bag.size();
        check(match.shop.buy(player, 0) && player.takePurchase() && player.purchased == HOUSE,
            "prepaid source stays occupied while held");
        player.draw(match.random);
        gold = player.gold;
        check(!player.place(SOUTH.x, SOUTH.y - 90) && player.purchased == HOUSE && player.bag.size() == bagSize && player.gold == gold,
            "invalid prepaid drop returns the slot after a refill");
        check(player.takePurchase() && player.place(SOUTH.x, SOUTH.y) && player.purchased == null && player.bag.size() == bagSize + 1
            && player.gold == gold && !player.place(SOUTH.x, SOUTH.y), "valid prepaid drop adds exactly one copy for free");
    }

    private static Site build(Faction player, Card card, int slot) {
        Site site = player.sites[slot];
        check(lift(player, card) && player.place(site.x, site.y) && site.type == card, "build " + card);
        return site;
    }

    private static void productionAndDemolition() {
        Match match = match();
        Faction player = match.player;
        Site tree = build(player, TREE, 0), secondTree = build(player, TREE, SITES_PER_SECTOR);
        check(tree.remaining == 936 && secondTree.remaining == 936, "full period on placement");
        player.produce();
        secondTree.remaining = TREE_PERIOD;
        for (int i = 0; i < TREE_PERIOD - 1; i++) player.produce();
        check(tree.remaining == TREE_PERIOD && secondTree.remaining == 1, "trees track independent progress");
        player.produce();
        check(secondTree.remaining == TREE_PERIOD && match.combat.marching.get(1).type == BIRD
            && match.combat.marching.get(1).road == player.lanes[secondTree.sector], "the second Tree repeats on its road");
        Site house = build(player, HOUSE, 2 * SITES_PER_SECTOR);
        Site mill = build(player, WINDMILL, 1);
        while (player.population() <= START_CAP) enter(match, STICKMAN, SOUTH.x, SOUTH.y);
        secondTree.remaining = 0;
        int gold = player.gold, population = player.population();
        check(player.demolish(house) && player.capacity() == START_CAP && player.population() == population,
            "demolishing housing can leave existing units over capacity");
        check(player.demolish(secondTree) && player.waitingRecruits() == 0 && player.population() == population && secondTree.type == null,
            "demolition forfeits the stored bird but leaves committed troops");
        check(player.demolish(mill) && player.income() == INCOME && player.gold == gold && !player.demolish(mill),
            "demolition removes income and does not refund or repeat");
        Site replacement = build(player, TREE, SITES_PER_SECTOR);
        check(replacement.remaining == TREE_PERIOD, "replacement starts at its full period");

        player.extraHousing = 300;
        while (player.waiting.isEmpty() && player.home.size() < 150) enter(match, STICKMAN, SOUTH.x, SOUTH.y);
        check(!player.waiting.isEmpty(), "fixture has a blocked entry");
        replacement.remaining = 1;
        player.produce();
        Creature committed = player.waiting.get(player.waiting.size() - 1);
        check(committed.type == BIRD && committed.road == player.lanes[replacement.sector] && player.demolish(replacement)
            && player.waiting.contains(committed), "a committed production entry survives demolition on its original road");
    }

    private static void tongue() {
        Match match = match();
        Creature frog = enter(match, FROG, SOUTH.x, SOUTH.y);
        Creature enemy = new Creature(match.at(NORTH), BIRD, NORTH.x, NORTH.y);
        enemy.hp = BIRD.health;
        enemy.x = frog.x;
        enemy.y = frog.y + REACH;
        frog.target = enemy;
        float x = frog.x, y = frog.y, distance = frog.distance;
        check(frog.hit(match.events) && frog.tongueProgress() > 0 && frog.tongueX == enemy.x && frog.tongueY == enemy.y,
            "resolved hit emits tongue direction");
        check(enemy.hp == BIRD.health - COUNTER_DAMAGE && frog.cooldown == FROG.interval
            && frog.x == x && frog.y == y && frog.distance == distance, "tongue is independent of attack rules and progress");
        frog.beginTick();
        check(frog.tongueProgress() == 1, "tongue extends quickly");
        for (int i = 1; i < TONGUE_TICKS; i++) frog.beginTick();
        check(frog.tongueProgress() == 0, "tongue retracts fully");
        enemy.hp = 0;
        check(!frog.hit(match.events) && frog.tongueProgress() == 0, "no visual for an unresolved hit");
        Road lane = match.player.lanes[1];
        frog.enter(lane);
        frog.distance = lane.length;
        frog.x = lane.x(lane.length);
        frog.y = lane.y(lane.length);
        frog.cooldown = 0;
        frog.siegeSwings = SIEGE_SWINGS - 1;
        Faction wall = match.at(NORTH);
        check(frog.advance(wall, new Spacing()) && wall.incoming == FROG.siege && frog.tongueProgress() > 0,
            "actual siege damage also shows the tongue at the existing gate cadence");
    }
}
