package com.epicness.ancientplace;

import java.util.Collections;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Side.*;

/** Focused fixtures only. No match is played from start to finish. */
public final class Milestone7Checks {
    public static void main(String[] args) {
        market();
        roadsAndChests();
        tools();
        dragonsAndPreset();
        System.out.println("Milestone 7 checks passed: market, routes and chests, equipment, dragons and preset");
    }

    private static Match match(Random random, boolean ai) {
        Match match = new Match(random, SOUTH, Faction.preset(), ai);
        match.start();
        match.combat.marching.clear();
        return match;
    }

    private static Match match() {
        return match(new Random(39), false);
    }

    private static void check(boolean valid, String label) {
        if (!valid) throw new AssertionError(label);
    }

    private static Creature place(Faction faction, Card card, float offset) {
        Side side = faction.side;
        check(lift(faction, card) && faction.place(side.x + side.forwardY * offset, side.y - side.forwardX * offset), "place " + card);
        return faction.home.get(faction.home.size() - 1);
    }

    private static boolean take(Faction faction, Card tool) {
        faction.hand[0] = tool;
        return faction.take(0);
    }

    private static Creature march(Match match, Road road, float distance) {
        Creature unit = new Creature(match.at(road.from), Card.FROG, road.from.x, road.from.y);
        unit.enter(road);
        unit.distance = distance;
        unit.x = road.x(distance);
        unit.y = road.y(distance);
        match.combat.marching.add(unit);
        return unit;
    }

    private static void market() {
        Match match = match();
        Faction player = match.player;
        check(player.gold == 5, "opening gold");
        player.gold = 1;
        player.hand[0] = null;
        match.shop.stock[0] = Card.TREE;
        match.shop.stock[1] = Card.TREE;
        check(match.shop.state(player, 0) == Shop.OfferState.NO_GOLD, "offer starts unaffordable");
        check(Hud.handSlot(Hud.cardX(0), Hud.HAND_Y, player.hand) < 0, "an empty hand slot does not intercept the offer");
        player.hand[0] = Card.HOUSE;
        check(Hud.handSlot(Hud.cardX(0), Hud.HAND_Y, player.hand) == 0, "a drawn card still accepts input");

        Chest chest = new Chest(Chest.SITES[0]);
        chest.claimant = player;
        chest.progress = CAPTURE - 1;
        match.chests.add(chest);
        march(match, chest.road, chest.distance + RADIUS + 20);
        match.ticks = CYCLE / 2;
        match.step();
        check(match.ticks < CYCLE && match.chests.isEmpty() && player.chests == 1 && player.gold == 3,
            "real mid-cycle chest award credits the current balance");
        check(match.shop.state(player, 0) == Shop.OfferState.AVAILABLE, "the displayed offer immediately turns buyable");
        check(match.shop.buy(player, 0) && player.gold == 0 && player.purchased() == Card.TREE
            && match.shop.buyers[0] == player, "exact-gold click claims and delivers once");
        Faction rival = match.at(EAST);
        check(match.shop.state(rival, 0) == Shop.OfferState.SOLD && !match.shop.buy(rival, 0)
            && rival.gold == START_GOLD, "sold offer does not charge a rival");
        player.gold = 3;
        check(match.shop.state(player, 1) == Shop.OfferState.AVAILABLE && match.shop.buy(player, 1)
            && player.gold == 0 && match.shop.buyers[0] == player && match.shop.buyers[1] == player,
            "affordable offer replaces the occupied slot and both offers stay sold");
    }

    private static void roadsAndChests() {
        float min = Float.MAX_VALUE, max = 0;
        for (Side from : ALL) {
            for (Side to : ALL) {
                if (from == to) continue;
                Road road = new Road(from, to), reverse = new Road(to, from);
                min = Math.min(min, road.length);
                max = Math.max(max, road.length);
                check(Math.abs(road.x(0) - from.gateX(to)) < .01f && Math.abs(road.y(0) - from.gateY(to)) < .01f,
                    "road starts at its marked gate");
                check(road.startX == reverse.endX && road.startY == reverse.endY, "gates reverse exactly");
                for (Road site : Chest.SITES) {
                    Chest chest = new Chest(site);
                    boolean same = chest.onRoad(from, to);
                    check(Math.abs(Math.abs(chest.x) - BASE_DISTANCE / 2f) < .01f
                        && Math.abs(Math.abs(chest.y) - BASE_DISTANCE / 2f) < .01f, "perimeter midpoint");
                    check(same || road.distanceSquaredTo(chest.x, chest.y) > (RADIUS + ROAD_HALF) * (RADIUS + ROAD_HALF),
                        "unrelated roads clear even the edge of the contest circle");
                }
            }
        }
        check(Math.abs(max - 2 * (BASE_DISTANCE - BASE_RADIUS)) <= .01f
            && Math.abs(min - (Math.sqrt(2) * BASE_DISTANCE - 2 * BASE_RADIUS)) <= .01f, "direct gate-to-gate distances");

        Match waves = match();
        waves.ticks = 3 * CYCLE - 2;
        waves.step();
        check(waves.chests.isEmpty(), "corner wave waits until 72 seconds");
        waves.step();
        check(waves.chests.size() == 4, "first wave fills all four corners");
        Chest retained = waves.chests.get(0);
        waves.chests.subList(1, 4).clear();
        waves.ticks = 6 * CYCLE - 1;
        waves.step();
        check(waves.chests.size() == 4 && waves.chests.contains(retained), "next wave fills only empty corners");

        Match match = match();
        Chest chest = new Chest(Chest.SITES[1]);
        Creature claimant = march(match, chest.road, chest.distance + RADIUS + 10);
        check(!chest.step(match.combat.marching) && chest.progress == 1, "coverage after corner from outside circle");
        Creature unrelated = march(match, new Road(NORTH, WEST), 1200);
        unrelated.x = chest.x;
        unrelated.y = chest.y;
        Chest empty = new Chest(chest.road);
        empty.step(Collections.singletonList(unrelated));
        check(empty.progress == 0 && empty.claimant == null, "another road cannot capture");
        claimant.x = chest.x;
        claimant.y = chest.y;
        check(!chest.step(match.combat.marching) && chest.contested && chest.progress == 1, "other road may physically contest");
        Road reverse = new Road(chest.road.to, chest.road.from);
        Creature takeover = march(match, reverse, reverse.length - chest.distance + RADIUS + 15);
        match.combat.marching.remove(claimant);
        match.combat.marching.remove(unrelated);
        check(!chest.step(match.combat.marching) && chest.progress == 0 && chest.claimant == null, "old claim must drain");
        for (int i = 1; i < 12 * HZ; i++) check(!chest.step(match.combat.marching), "twelve seconds to capture");
        check(chest.step(match.combat.marching) && takeover.owner.chests == 1, "reverse coverage completes capture");
        System.out.printf("Gate-to-gate centerlines: %.3f to %.3f world units%n", min, max);
    }

    private static void tools() {
        Match match = match();
        Faction player = match.player;
        Creature stick = place(player, Card.STICKMAN, 0);
        int before = player.gold;
        check(take(player, Card.SWORD) && player.gold == before, "no charge at pickup");
        player.draw(match.random);
        Card newDeal = player.hand[0];
        check(!player.place(stick.x + 37, stick.y) && player.hand[0] == newDeal && player.gold == before,
            "invalid sword leaves the refill intact");
        check(take(player, Card.SWORD) && player.place(stick.x + 36, stick.y) && stick.canFight(), "sword accepts exact range");
        check(!player.canEquip(Card.SWORD, stick), "equipment is permanent");

        Creature worker = place(player, Card.STICKMAN, 20);
        player.receivePurchase(Card.SWORD);
        int copies = player.bag.size(), gold = player.gold;
        check(player.takePurchase() && !player.place(worker.x, worker.y + 37)
            && player.purchased() == Card.SWORD && player.bag.size() == copies, "invalid purchased tool stays in slot");
        check(player.takePurchase() && player.place(worker.x, worker.y) && player.gold == gold && player.bag.size() == copies + 1,
            "purchased tool equips free and adds exactly one copy");
        player.gold = 10;
        check(lift(player, Card.STICKMAN) && player.place(player.side.x + 60, player.side.y), "place another creature");
        Creature other = player.home.get(player.home.size() - 1);
        check(take(player, Card.SWORD), "pick up with a living target");
        other.hp = 0;
        check(!player.place(other.x, other.y) && player.hand[0] == Card.SWORD, "drop rechecks that target is alive");
    }

    private static void dragonsAndPreset() {
        Match match = match();
        for (int i = 1; i <= 9; i++) {
            Faction faction = match.factions[(i - 1) % ALL.length];
            faction.gold = Card.DRAGON.cost - 1;
            check(lift(faction, Card.DRAGON) && !faction.place(faction.side.x, faction.side.y), "failed dragon does not spawn");
            faction.gold++;
            check(place(faction, Card.DRAGON, i).goofy == (i % 3 == 0), "single match-wide third-spawn count");
        }
        Match rematch = match();
        rematch.player.gold = 10;
        check(!place(rematch.player, Card.DRAGON, 0).goofy, "a new match resets the dragon counter");
        check(Faction.preset().size() == 25, "25-card preset");
        for (Card card : Card.values()) {
            check(Faction.preset().contains(card) == (card.faction == null), "only shared cards in the preset: " + card);
        }
        for (Card card : SHOP_POOL) check(!card.tool(), "market excludes tools");
    }

}
