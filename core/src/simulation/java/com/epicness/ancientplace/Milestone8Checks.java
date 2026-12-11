package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

/** Tactical and geometry fixtures without playing matches end to end. */
final class Milestone8Checks {
    // Pin the randomized seats for scenarios that refer to a particular map corner.
    private static final int TACTICS_SEED = 3;
    public static void main(String[] args) {
        seatsAndGreen();
        raider();
        builder();
        opportunist();
        pursuit();
        towers();
        marketAndCrossing();
        System.out.println("Milestone 8 checks passed: seats, Green, tactics, pursuit, rejoining, towers, shared market and crossing");
    }

    private static void check(boolean result, String rule) {
        if (!result) throw new AssertionError(rule);
    }

    private static Match match(Side human, boolean ai) {
        return match(human, ai, TACTICS_SEED);
    }

    private static Match match(Side human, boolean ai, int seed) {
        Match match = new Match(new Random(seed), human, Faction.preset(), ai);
        match.start();
        match.combat.marching.clear();
        for (Faction faction : match.factions) hand(faction);
        return match;
    }

    private static void hand(Faction faction, Card... cards) {
        Arrays.fill(faction.hand, null);
        System.arraycopy(cards, 0, faction.hand, 0, cards.length);
    }

    private static void stock(Match match, Card... cards) {
        Arrays.fill(match.shop.stock, null);
        Arrays.fill(match.shop.buyers, null);
        System.arraycopy(cards, 0, match.shop.stock, 0, cards.length);
    }

    private static Creature home(Faction faction, Card card, float x, float y) {
        Creature unit = new Creature(faction, card, x, y);
        faction.home.add(unit);
        return unit;
    }

    private static Creature home(Faction faction, Card card) {
        return home(faction, card, faction.side.x, faction.side.y);
    }

    private static Creature march(Match match, Side owner, Card card, Road road, float along) {
        Creature unit = new Creature(match.at(owner), card, owner.x, owner.y);
        unit.enter(road);
        unit.distance = along;
        unit.x = road.x(along);
        unit.y = road.y(along);
        match.combat.marching.add(unit);
        return unit;
    }

    private static void decide(Match match, Opponent opponent, int tick) {
        match.ticks = tick;
        opponent.step(match);
    }

    private static void seatsAndGreen() {
        for (Side human : ALL) {
            EnumSet<Opponent.Style> firstSeat = EnumSet.noneOf(Opponent.Style.class);
            EnumSet<Opponent.Style> greenStyles = EnumSet.noneOf(Opponent.Style.class);
            for (int seed = 0; seed < 9; seed++) seatsAndGreen(human, seed, firstSeat, greenStyles);
            check(firstSeat.size() > 1 && (human == WEST || greenStyles.size() == 3), "style varies independently of compass position");
        }
    }

    private static void seatsAndGreen(Side human, int seed, EnumSet<Opponent.Style> firstSeat,
                                      EnumSet<Opponent.Style> greenStyles) {
        Match match = match(human, true, seed);
        check(match.player.opponent == null && match.opponents.length == 3, "one human and three rivals");
        EnumSet<Opponent.Style> assigned = EnumSet.noneOf(Opponent.Style.class);
        firstSeat.add(match.opponents[0].style);
        for (Opponent ai : match.opponents) {
            Opponent.Style style = ai.style;
            check(ai.faction.side != human && assigned.add(style), "one of each randomized style for " + human);
            ai.plan(match);
            check(ai.faction.opponent == ai && ai.style == style, "planning keeps style and seat");
        }
        Faction green = match.at(WEST);
        if (human == WEST) {
            List<Card> custom = Collections.nCopies(BAG_SIZE, Card.SWORD);
            Match chosen = new Match(new Random(39), WEST, custom);
            check(chosen.player.bag.equals(custom), "human Green keeps its customized bag");
            return;
        }
        greenStyles.add(green.opponent.style);
        check(Collections.frequency(green.bag, Card.FROG) == 20, "AI Green starts with a frog-heavy bag");
        hand(green, Card.BIRD, Card.FROG);
        decide(match, green.opponent, AI_FIRST);
        check(green.home.size() == 1 && green.home.get(0).type == Card.FROG, "Green prefers frogs as " + green.opponent.style);
        if (green.opponent.style == Opponent.Style.BUILDER) {
            hand(green, Card.FROG, Card.TREE);
            decide(match, green.opponent, AI_FIRST + AI_INTERVAL);
            check(green.built == 1 && green.route == null, "Green Builder still ranks investment over troops and holds");
        }
    }

    private static void raider() {
        Match match = match(SOUTH, true);
        Opponent ai = match.opponents[0];
        Faction raid = ai.faction;
        Faction north = match.at(NORTH), east = match.at(EAST);
        home(match.player, Card.FROG);
        Site northTower = north.openSite(north.side.sector(WEST));
        northTower.type = Card.TOWER;
        east.hp = 70;
        north.hp = 50;
        ai.plan(match);
        check(raid.route.to == EAST, "Raider values defended gate before weaker wall");
        northTower.type = null;
        ai.plan(match);
        check(raid.route.to == NORTH, "Raider breaks defense tie by lower wall HP");
        east.hp = north.hp;
        ai.plan(match);
        check(raid.route.to == NORTH, "Raider retains tied current road");

        raid.gold = 8;
        hand(raid, Card.DRAGON, Card.BIRD, Card.WINDMILL);
        north.hp = 0;
        decide(match, ai, AI_FIRST);
        check(raid.route.to == EAST && raid.home.get(0).type == Card.BIRD, "Raider replaces fallen target and plays cheap troop first");
        for (int i = 1; i < START_CAP; i++) home(raid, Card.STICKMAN);
        hand(raid, Card.FROG, Card.HOUSE);
        decide(match, ai, AI_FIRST + AI_INTERVAL);
        check(raid.capacity() == START_CAP + HOUSE_CAP && raid.hand[0] == Card.FROG, "Raider falls back to housing at capacity");
        hand(raid, Card.WINDMILL);
        int gold = raid.gold;
        decide(match, ai, AI_FIRST + 2 * AI_INTERVAL);
        check(raid.gold == gold - Card.WINDMILL.cost && raid.income() == INCOME + WINDMILL_INCOME,
            "Raider takes a first windmill after higher-priority support");
        stock(match, Card.WINDMILL, Card.DRAGON, Card.HORSE);
        match.ticks = ai.shopTick;
        check(ai.chooseOffer(match) == 2, "shop uses the same cheap-attacker ranking");
        stock(match, Card.TREE, Card.WINDMILL);
        match.ticks = ai.shopTick;
        check(ai.chooseOffer(match) == -1, "Raider can pass in the shop");
    }

    private static void builder() {
        Match match = match(SOUTH, true);
        Opponent ai = match.opponents[1];
        Faction build = ai.faction;
        check(build.route == null, "Builder opens on Hold");
        match.at(WEST).hp = 0;
        match.player.hp = 40;
        build.gold = 12;
        stock(match, Card.WINDMILL, Card.TREE, Card.HORSE);
        ai.shopTick = 0;
        check(ai.chooseOffer(match) == 1, "Builder prefers productive trees in the shop when there is room");
        hand(build, Card.BIRD, Card.TREE);
        decide(match, ai, AI_FIRST);
        check(build.route == null && build.built == 1 && build.hand[0] == Card.BIRD, "Builder invests while holding");
        for (Site site : build.sites) {
            if (site.type == Card.TREE) check(build.side.destination(site.sector) == SOUTH, "held tree supplies a living target");
        }
        Creature ready = home(build, Card.FROG);
        for (int i = 1; i < START_CAP; i++) march(match, build.side, Card.FROG, build.lanes[0], 15 + i);
        check(build.population() == build.capacity(), "marchers keep housing full");
        stock(match, Card.WINDMILL, Card.TREE, Card.HOUSE);
        ai.shopTick = match.ticks;
        check(ai.chooseOffer(match) == 2, "Builder shop gives urgent housing top priority");
        hand(build, Card.HOUSE, Card.TREE);
        decide(match, ai, AI_FIRST + AI_INTERVAL);
        check(build.route != null && build.capacity() == START_CAP + HOUSE_CAP, "full housing releases one ready attacker and favors a house");
        match.combat.step(match);
        check(ready.road != null && build.route == null && build.population() == START_CAP, "last queued attacker leaves and returns to Hold");

        match.combat.marching.clear();
        home(build, Card.FROG);
        hand(build, Card.WINDMILL);
        decide(match, ai, AI_FIRST + 2 * AI_INTERVAL);
        check(build.income() == INCOME + WINDMILL_INCOME && build.route == null, "Builder takes a legal investment and holds a small wave");
        match.ticks = CYCLE;
        ai.plan(match);
        check(build.route != null, "reset releases a small wave");
        build.departure = 0;
        match.combat.step(match);
        check(build.route == null, "reset wave also returns to Hold");

        for (int i = 0; i < BUILDER_WAVE; i++) home(build, Card.FROG);
        hand(build);
        decide(match, ai, CYCLE + AI_FIRST);
        check(build.route != null, "three ready attackers release with room remaining");
        Faction fallen = match.at(build.route.to);
        fallen.hp = 0;
        build.departure = 0;
        match.combat.step(match);
        check(build.readyAttackers() == BUILDER_WAVE, "waiting wave does not depart for a fallen target before the next decision");
        decide(match, ai, CYCLE + AI_FIRST + AI_INTERVAL);
        check(build.route != null && build.route.to != fallen.side, "Builder replaces a fallen target mid-wave");
        Creature later = home(build, Card.FROG);
        for (int i = 0; i <= 3 * DISPATCH + HZ; i++) match.combat.step(match);
        check(build.route == null && later.road == null && build.home.contains(later), "only the released group leaves at normal cadence");
    }

    private static void opportunist() {
        Match match = new Match(new Random(TACTICS_SEED), SOUTH, Faction.preset());
        match.at(WEST).hp = 50;
        match.start();
        match.combat.marching.clear();
        Opponent ai = match.opponents[2];
        Faction scout = ai.faction;
        hand(scout);
        check(scout.route.to == WEST, "Opportunist opens on the exposed, weaker wall");
        home(scout, Card.FROG);
        Chest north = new Chest(Road.between(NORTH, EAST));
        Chest south = new Chest(Road.between(SOUTH, EAST));
        match.chests.add(north);
        decide(match, ai, HZ);
        decide(match, ai, 3 * HZ);
        decide(match, ai, 5 * HZ);
        check(scout.route.to == WEST, "higher priority waits six seconds between road switches");
        decide(match, ai, 7 * HZ);
        check(scout.route.to == NORTH, "eligible corner outranks exposed wall once cooldown clears");
        stock(match, Card.WINDMILL, Card.HORSE);
        ai.shopTick = match.ticks;
        check(ai.chooseOffer(match) == 1, "Opportunist shop favors deployable troops for its corner");

        north.claimant = match.at(NORTH);
        north.progress = 10;
        match.chests.add(south);
        decide(match, ai, 9 * HZ);
        decide(match, ai, 11 * HZ);
        decide(match, ai, 13 * HZ);
        check(scout.route.to == NORTH, "another chest of the same priority cannot replace a valid goal");
        match.chests.remove(north);
        decide(match, ai, 15 * HZ);
        check(scout.route.to == SOUTH, "disappearing chest permits a new goal");
        match.at(SOUTH).hp = 0;
        match.chests.add(north);
        decide(match, ai, 17 * HZ);
        check(scout.route.to == NORTH, "fallen target bypasses switch delay at the next decision");

        Match fallback = match(SOUTH, true);
        Opponent waiting = fallback.opponents[2];
        Faction army = waiting.faction;
        Side current = army.route.to;
        Faction west = fallback.at(WEST);
        home(west, Card.FROG, WEST.gateX(EAST), WEST.gateY(EAST));
        home(west, Card.FROG, WEST.gateX(EAST), WEST.gateY(EAST));
        home(fallback.player, Card.FROG, SOUTH.gateX(EAST), SOUTH.gateY(EAST));
        home(fallback.player, Card.FROG, SOUTH.gateX(EAST), SOUTH.gateY(EAST));
        Faction defended = fallback.at(NORTH);
        home(defended, Card.FROG, NORTH.gateX(EAST), NORTH.gateY(EAST));
        home(defended, Card.FROG, NORTH.gateX(EAST), NORTH.gateY(EAST));
        Chest claimed = new Chest(north.road), contested = new Chest(south.road);
        fallback.chests.add(claimed);
        fallback.chests.add(contested);
        march(fallback, EAST, Card.FROG, Road.between(EAST, NORTH), claimed.road.length - claimed.distance + RADIUS + 20);
        for (int i = 0; i < 2; i++) march(fallback, SOUTH, Card.FROG, contested.road, contested.distance);
        army.gold = 10;
        hand(army, Card.DRAGON, Card.WINDMILL);
        decide(fallback, waiting, 7 * HZ);
        check(army.route.to == current && army.income() == INCOME + WINDMILL_INCOME,
            "covered and outnumbered corners fall back to the current living road and support");
        stock(fallback, Card.HORSE, Card.WINDMILL);
        waiting.shopTick = fallback.ticks;
        check(waiting.chooseOffer(fallback) == 1, "Opportunist shop also favors investment on its fallback road");
    }

    private static void pursuit() {
        Match fight = match(SOUTH, false);
        Road prior = Road.between(SOUTH, NORTH), crossing = Road.between(WEST, EAST);
        Match early = match(SOUTH, false);
        Creature scout = march(early, SOUTH, Card.BIRD, prior, prior.length / 2);
        Creature incoming = march(early, WEST, Card.FISH, crossing, crossing.length / 2 + 160);
        early.combat.step(early);
        check(scout.target == incoming && scout.x > 0 && incoming.hp == Card.FISH.health,
            "a marcher starts pursuing at 160 units, ahead of the old detection limit");
        Creature bird = march(fight, SOUTH, Card.BIRD, prior, prior.length / 2 - 65);
        Creature fish = march(fight, WEST, Card.FISH, crossing, crossing.length / 2 + 70);
        int hp = fish.hp;
        fight.combat.step(fight);
        check(bird.onRoad() && bird.x > 0 && fish.hp == hp, "pursuit can use lane width and cannot strike at detection range");
        for (int i = 0; i < 35 && fish.hp == hp; i++) fight.combat.step(fight);
        check(fish.hp < hp && bird.cooldown > 0, "pursuer closes to real attack range and uses cooldown");

        fight.combat.marching.remove(fish);
        bird.x = 105;
        bird.y = 40;
        bird.offRoad = true;
        bird.distance = prior.length;
        check(!bird.atWall(NORTH), "stale end-of-road distance cannot siege");
        fight.combat.step(fight);
        check(bird.road == prior && bird.rejoinRoad == crossing && bird.y > 0 && bird.y < 40, "walk to closest different lane without teleporting");
        for (int i = 0; i < 24 && bird.offRoad; i++) fight.combat.step(fight);
        check(bird.onRoad() && bird.road == crossing && Math.abs(bird.x - 105) < .01f, "rejoin sets projected progress on the new route");
        float progress = bird.distance;
        fight.combat.step(fight);
        check(bird.distance > progress && bird.road.to != SOUTH, "rejoined troop proceeds toward its rival");
        bird.road = prior;
        bird.offRoad = true;
        bird.x = bird.y = 0;
        fight.combat.step(fight);
        check(bird.road == prior && bird.onRoad(), "exact crossing tie prefers prior road");

        Chest chest = new Chest(Road.between(SOUTH, EAST));
        Creature cover = march(fight, SOUTH, Card.FROG, chest.road, chest.distance + 10);
        check(chest.covers(cover), "centerline troop supplies coverage");
        cover.offRoad = true;
        check(chest.inside(cover) && !chest.covers(cover), "pursuer can contest but not cover with stale distance");
        march(fight, EAST, Card.FROG, Road.between(EAST, SOUTH), chest.road.length - chest.distance);
        check(!chest.step(fight.combat.marching) && chest.contested, "off-road pursuer still freezes actual nearby opposition");

        Match straight = match(SOUTH, false);
        Creature aligned = march(straight, SOUTH, Card.BIRD, prior, prior.length / 2 - 90);
        Road reverse = Road.between(NORTH, SOUTH);
        march(straight, NORTH, Card.FISH, reverse, reverse.length / 2 + 30);
        float distance = aligned.distance;
        straight.combat.step(straight);
        check(aligned.onRoad() && aligned.distance > distance, "pursuit on the centerline tracks real coverage progress");

        Match ruins = match(SOUTH, false);
        ruins.at(NORTH).hp = 0;
        Creature onward = march(ruins, SOUTH, Card.FROG, prior, prior.length);
        onward.offRoad = true;
        ruins.combat.step(ruins);
        ruins.combat.resolveFalls(ruins);
        check(onward.road.from == NORTH && onward.road.to != SOUTH && onward.distance < 0,
            "rejoining a fallen gate still continues through the ruins");

        Match guards = match(SOUTH, false);
        Creature guard = home(guards.player, Card.FROG);
        Road attack = Road.between(NORTH, SOUTH);
        Creature invader = march(guards, NORTH, Card.BIRD, attack, attack.length);
        guards.combat.step(guards);
        check(guard.target == invader && guard.road == null && guard.y > SOUTH.y && invader.hp == Card.BIRD.health,
            "held guard closes locally without dispatch or remote hit");
        invader.hp = 0;
        for (int i = 0; i < 350 && guard.road == null; i++) guards.combat.step(guards);
        check(guard.road == prior && guards.combat.marching.contains(guard) && !guard.owner.home.contains(guard),
            "a held defender that pursued a defeated enemy joins the nearest road once");

        Match victory = match(SOUTH, false);
        Road westbound = Road.between(EAST, WEST);
        Creature pursuer = march(victory, SOUTH, Card.BIRD, prior, prior.length / 2 + 4);
        pursuer.x = -20;
        Creature runner = march(victory, EAST, Card.FISH, westbound, westbound.length / 2 + 66);
        runner.hp = 1;
        for (int i = 0; i < 80 && runner.hp > 0; i++) victory.combat.step(victory);
        check(runner.hp <= 0 && pursuer.onRoad() && pursuer.road == prior,
            "pursuer can finish the chase inside its old lane");
        float defeatX = pursuer.x;
        for (int i = 0; i < 3; i++) victory.combat.step(victory);
        check(pursuer.road == westbound && pursuer.x < defeatX,
            "on victory the pursuer continues west along the closest road in its chase direction");
    }

    private static void towers() {
        Match match = match(SOUTH, false);
        Site tower = match.player.sites[SITES_PER_SECTOR + 2];
        tower.type = Card.TOWER;
        Creature wrong = wallEnemy(match, 0, .12, BASE_RADIUS + 35);
        Creature near = wallEnemy(match, 1, .62, BASE_RADIUS + 36);
        Creature far = wallEnemy(match, 1, 1.25, BASE_RADIUS + 60);
        check(SOUTH.wallSector(wrong.x, wrong.y) == 0 && SOUTH.wallSector(near.x, near.y) == 1, "fixtures straddle a sector line");
        check(wrong.distanceSquared(tower.x, tower.y) > TOWER_RADIUS * TOWER_RADIUS,
            "wrong sector is outside the building radius");
        near.hp = TOWER_DAMAGE;
        match.combat.step(match);
        check(near.hp == TOWER_DAMAGE && match.player.kills == 0 && match.combat.projectiles.size() == 1,
            "tower fires at the wall sector before dealing damage");
        for (int i = 0; i < TOWER_INTERVAL && !match.combat.projectiles.isEmpty(); i++) {
            match.ticks++;
            match.combat.step(match);
        }
        check(match.combat.projectiles.isEmpty() && near.hp == 0 && match.player.kills == 1
            && wrong.hp == Card.GOLEM.health && far.hp == Card.GOLEM.health, "nearest eligible arrival alone damages and credits the kill");
        tower.cooldown = 0;
        match.player.hp = 0;
        match.combat.step(match);
        check(match.combat.projectiles.isEmpty(), "defeated towers stop firing");
    }

    private static Creature wallEnemy(Match match, int lane, double sector, float radius) {
        Road road = Road.between(SOUTH.destination(lane), SOUTH);
        Creature unit = march(match, road.from, Card.GOLEM, road, road.length);
        double angle = SOUTH.angle((float)sector);
        unit.x = SOUTH.x + (float)Math.cos(angle) * radius;
        unit.y = SOUTH.y + (float)Math.sin(angle) * radius;
        unit.offRoad = true;
        return unit;
    }

    private static void marketAndCrossing() {
        for (Side human : ALL) {
            Match match = match(human, true);
            MarketLayout layout = match.shop.layout;
            int rearExtent = human.forwardX == 0 ? MarketLayout.HEIGHT / 2 : MarketLayout.WIDTH / 2;
            check((layout.x - human.x) * human.forwardX + (layout.y - human.y) * human.forwardY < -rearExtent,
                "full market footprint behind player wall");
            for (Side side : ALL) {
                check(layout.distanceSquaredTo(side.x, side.y) > 85 * 85, "market clears castle");
                for (Road road : match.at(side).lanes) {
                    for (float d = 0; d <= road.length; d += 4) {
                        check(layout.distanceSquaredTo(road.x(d), road.y(d)) > ROAD_HALF * ROAD_HALF, "market clears every road and gate");
                    }
                    if (side.destination(1) == road.to) check(road.distanceSquaredTo(0, 0) < .01f, "both middles cross at open center");
                    check(road.length == Math.abs(road.endX - road.startX) + Math.abs(road.endY - road.startY),
                        "roads use axis-aligned segments between gates");
                }
                for (Site site : match.at(side).sites) check(layout.distanceSquaredTo(site.x, site.y) > 39 * 39, "market clears plots");
            }
            for (int i = 0; i < OFFERS; i++) {
                check(layout.offerAt(layout.offerX(i), layout.offerY(i)) == i, "offer hitbox uses rendered position");
                int edgeX = Math.abs(layout.offerX(i) - layout.x) + MarketLayout.OFFER_WIDTH / 2;
                int edgeY = Math.abs(layout.offerY(i) - layout.y) + MarketLayout.OFFER_HEIGHT / 2;
                check(edgeX < MarketLayout.WIDTH / 2 && edgeY < MarketLayout.HEIGHT / 2, "full card fits market footprint");
            }
            check(layout.offerAt(0, 0) == -1, "old market position is open");
            stock(match, Card.TREE, Card.HORSE);
            List<Side> buyers = new ArrayList<>();
            match.shop.purchases = (card, buyer, x, y) -> {
                int slot = buyers.size();
                check(x == layout.offerX(slot) && y == layout.offerY(slot), "human and AI events use same relocated geometry");
                buyers.add(buyer.side);
            };
            match.player.gold = Card.TREE.cost;
            check(match.shop.buy(match.player, layout.offerAt(layout.offerX(0), layout.offerY(0)))
                && match.player.gold == 0 && match.player.purchased() == Card.TREE, "human purchase uses shared stock and delivery slot");
            Opponent rival = match.opponents[0];
            for (Opponent ai : match.opponents) ai.shopTick = SHOP_MAX + 1;
            rival.shopTick = SHOP_MIN;
            match.ticks = SHOP_MIN - 1;
            match.shop.resolve(match);
            check(buyers.size() == 1, "AI grace persists");
            match.ticks++;
            match.shop.resolve(match);
            check(buyers.size() == 2 && buyers.get(1) == rival.faction.side && match.shop.buyers[1] == rival.faction,
                "AI pays for another offer in the same shared inventory");
            check(match.shop.state(rival.faction, 0) == Shop.OfferState.SOLD, "AI cannot buy the sold human offer");
        }
    }

}
