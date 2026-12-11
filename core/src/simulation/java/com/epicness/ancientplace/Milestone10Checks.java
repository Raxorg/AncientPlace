package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Card.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

/** Small setup, profile and deployment fixtures with no active graphics context. */
final class Milestone10Checks {
    public static void main(String[] args) {
        startingBags();
        cavalryOffer();
        completionAndHue();
        buildingsAndTroops();
        wheatPickup();
        greenSupport();
        System.out.println("Milestone 10 checks passed: faction cards, starting bags, match completion, hue gestures, and Green support");
    }

    private static void check(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }

    private static void startingBags() {
        StartingBag bag = new StartingBag();
        Card[] first = {STAG, SPIDER, LODGE, WHEAT};
        Card[] unlock = {CAMP, MUSHROOM, SENTINEL, AIRSHIP};
        for (Side side : ALL) {
            bag.choose(side);
            int shared = side == NORTH || side == SOUTH ? 12 : 13;
            check(bag.choiceCount() == shared + 2 && bag.choice(shared) == first[side.ordinal()]
                    && bag.choice(shared + 1) == unlock[side.ordinal()],
                "exactly two roster cards for " + side);
            for (int i = 0; i < shared; i++) {
                check(bag.choice(i).faction == null && (side != NORTH || bag.choice(i) != HOUSE), "legal shared choices");
            }
            bag.clear();
            bag.add(unlock[side.ordinal()], false);
            bag.add(first[side.destination(1).ordinal()], true);
            check(bag.size() == 0, "locked and foreign additions are rejected");
            for (int i = 0; i < BAG_SIZE + 1; i++) bag.add(first[side.ordinal()], false);
            check(bag.valid(false) && bag.count(first[side.ordinal()]) == BAG_SIZE, "fresh legal duplicates fill the bag");
            for (boolean completed : new boolean[]{false, true}) {
                bag.preset(completed);
                check(bag.valid(completed) && bag.count(first[side.ordinal()]) == 1
                        && bag.count(unlock[side.ordinal()]) == (completed ? 1 : 0),
                    "preset includes one copy of each available faction card for " + side);
            }
        }
        bag.choose(SOUTH);
        bag.preset(false);
        bag.remove(BIRD);
        bag.remove(FISH);
        bag.add(BIRD, true);
        bag.add(CAMP, true);
        check(bag.valid(true) && !bag.valid(false), "every starting slot is validated for unlock");
        check(bag.choose(NORTH) == 1 && bag.size() == 24 && bag.count(BIRD) == 3 && !bag.valid(true)
                && bag.count(HOUSE) == 0 && bag.count(LODGE) == 4,
            "switching to North keeps shared cards and replaces House with Lodge");
        bag.add(HOUSE, true);
        check(bag.count(HOUSE) == 0 && bag.choose(SOUTH) == 0 && bag.count(HOUSE) == 4 && bag.count(LODGE) == 0,
            "North cannot add a House and switching away restores shared housing");
        List<Card> illegal = new ArrayList<>(Faction.preset());
        check(!StartingBag.valid(illegal, NORTH, true), "North cannot start with House in the bag");
        illegal.set(0, CAMP);
        check(!StartingBag.valid(illegal, NORTH, true), "a full bag can still be illegal");
        illegal.set(0, null);
        check(!StartingBag.valid(illegal, SOUTH, true), "null is not a legal bag entry");

        Setup setup = new Setup(null, new HueProfile(new Saves()));
        check(!press(setup, 835, 56) && setup.startingCards() == null, "mouse Start and Enter both require a legal bag");
        press(setup, 640, 56);
        check(press(setup, 835, 56) && setup.startingCards().size() == BAG_SIZE, "both start paths accept the full legal preset");
        setup.startingCards().clear();
        check(setup.startingCards().size() == BAG_SIZE, "shuffling the match bag cannot mutate setup");
    }

    private static void completionAndHue() {
        for (int outcome = 0; outcome < 3; outcome++) {
            Saves saves = new Saves();
            HueProfile profile = new HueProfile(saves);
            Match live = fixture(SOUTH);
            live.onComplete = profile::completeMatch;
            live.step();
            check(!profile.unlocked() && !new HueGesture(profile).begin(.5f), "a fresh or abandoned match leaves both unlocks locked");
            live.ticks = LIMIT - 1;
            if (outcome == 0) live.player.kills++;
            if (outcome == 1) live.at(NORTH).kills++;
            live.step();
            check(live.finished && (outcome == 2 ? live.winner == null : live.winner == live.at(outcome == 0 ? SOUTH : NORTH)),
                "the fixture resolves a win, defeat or draw");
            HueProfile returning = new HueProfile(saves);
            StartingBag bag = new StartingBag();
            for (int i = 0; i < BAG_SIZE; i++) bag.add(CAMP, returning.unlocked());
            check(bag.valid(returning.unlocked()) && saves.unlocks == 1, "returning profiles have completion cards immediately");

            Setup setup = new Setup(null, returning);
            press(setup, 640, 56);
            check(setup.beginHue(1047, 626) && setup.hue.hue() == 180 && setup.startingCards() == null,
                "press previews and captures the gesture including Enter");
            check(!press(setup, 445, 56) && !press(setup, 271, 510) && setup.side() == SOUTH,
                "captured motion cannot clear the bag or choose a different faction");
            setup.hue.drag(Setup.hueFraction(700));
            check(setup.hue.hue() == 0 && saves.hueWrites == 0, "drag clamps at left and stays unsaved");
            setup.hue.drag(Setup.hueFraction(1280));
            check(setup.hue.hue() == 359 && saves.hueWrites == 0, "drag clamps at right and stays unsaved");
            setup.hue.release(Setup.hueFraction(1280));
            check(setup.startingCards() != null && new HueProfile(saves).hue() == 359 && saves.hueWrites == 1,
                "release ends capture and writes only the final choice");
            check(setup.beginHue(1047, 626), "a later gesture can begin");
            setup.hue.cancel();
            check(setup.hue.hue() == 359 && saves.hueWrites == 1, "cancellation restores the saved hue");
            press(setup, 1199, 626);
            check(new HueProfile(saves).hue() == HueProfile.DEFAULT && saves.hueWrites == 2, "Reset persists the faction default");
            returning.select(120);
            check(setup.startingCards().contains(CAMP) && press(setup, 164, 56)
                    && setup.startingCards() == null && !setup.beginHue(1047, 626),
                "Reset Progress removes selected locked cards and disables hue editing");
            HueProfile reset = new HueProfile(saves);
            check(!reset.unlocked() && reset.hue() == HueProfile.DEFAULT, "progress reset survives reload");
            press(setup, 640, 56);
            check(setup.startingCards().contains(STAG) && !setup.startingCards().contains(CAMP),
                "locked preset remains playable after reset");
            reset.completeMatch();
            check(reset.unlocked() && reset.hue() == HueProfile.DEFAULT, "unlocking again starts with the default hue");
        }
    }

    private static void cavalryOffer() {
        Match match = fixture(SOUTH);
        match.shop.stock[0] = HORSE;
        Faction south = match.player, east = match.at(EAST);
        south.gold = STAG.cost;
        east.gold = STAG.cost;
        check(match.shop.offer(south, 0) == STAG && match.shop.state(east, 0) == Shop.OfferState.NO_GOLD
            && match.shop.buy(south, 0) && south.gold == 0 && south.purchased() == STAG
            && match.shop.state(east, 0) == Shop.OfferState.SOLD, "South buys Stag from the shared cavalry slot at its own price");
    }

    private static boolean press(Setup setup, int x, int y) {
        Buttons buttons = new Buttons();
        setup.layoutButtons(buttons, () -> {});
        return buttons.press(x, y) && buttons.release(x, y);
    }

    private static Match fixture(Side side) {
        Match match = new Match(new Random(3), side, Faction.preset(), false);
        match.started = true;
        match.player.gold = 30;
        return match;
    }

    private static Site build(Faction faction, Card card, int sector) {
        Site site = faction.openSite(sector);
        int balance = faction.gold;
        check(site != null && lift(faction, card) && faction.place(site.x, site.y) && site.type == card
            && faction.gold == balance - card.cost, card + " uses a normal sector site and payment");
        return site;
    }

    private static void buildingsAndTroops() {
        Match north = fixture(NORTH);
        Match west = fixture(WEST);
        check(LODGE.cost == 2, "Lodge costs the same as House");
        for (Match match : Arrays.asList(north, west)) {
            Faction owner = match.player;
            while (owner.population() < START_CAP) {
                match.combat.enter(match.combat.spawn(owner, STICKMAN, owner.side.x, owner.side.y), null);
            }
            Site tree = build(owner, TREE, 1);
            tree.remaining = 0;
            Card variant = owner.side == NORTH ? LODGE : HOUSE;
            build(owner, variant, 2);
            check(owner.capacity() == START_CAP + (variant == LODGE ? 5 : HOUSE_CAP)
                && owner.population() == START_CAP + 1 && tree.remaining == TREE_PERIOD,
                variant + " immediately releases a waiting recruit");
        }
        Site sentinel = build(north.player, SENTINEL, 1);
        Road invasion = Road.between(SOUTH, NORTH);
        Creature target = new Creature(north.at(SOUTH), STAG, SOUTH.x, SOUTH.y);
        target.enter(invasion);
        target.distance = invasion.length;
        target.setSpawn(invasion.x(invasion.length), invasion.y(invasion.length));
        target.hp = 4;
        north.combat.marching.add(target);
        north.combat.step(north);
        check(target.hp == 4 && north.player.kills == 0 && sentinel.cooldown == HZ && north.combat.projectiles.size() == 1,
            "Sentinel's wall-sector shot launches on the Tower cooldown");
        for (int i = 0; i < HZ - 1 && !north.combat.projectiles.isEmpty(); i++) north.step();
        check(target.hp == 0 && north.player.kills == 1, "Sentinel's projectile credits its four damage on arrival");
        Opponent raider = new Opponent(north.at(SOUTH), Opponent.Style.RAIDER);
        north.player.hp = 30;
        raider.plan(north);
        check(raider.faction.route.to != NORTH, "Raider counts the Sentinel defending its approach");

        Match east = fixture(EAST);
        build(east.player, WINDMILL, 0);
        int gold = east.player.gold;
        check(east.player.income() == INCOME + WINDMILL_INCOME, "total income includes Windmill");
        east.ticks = CYCLE - 1;
        east.step();
        check(east.player.gold == gold + INCOME + WINDMILL_INCOME, "Windmill pays at the subsequent reset");

        Match south = fixture(SOUTH);
        Faction blue = south.player;
        Site tree = build(blue, TREE, 0), secondTree = build(blue, TREE, 2);
        for (int i = 0; i < START_CAP - 1; i++) south.combat.enter(south.combat.spawn(blue, STICKMAN, SOUTH.x, SOUTH.y), null);
        tree.remaining = secondTree.remaining = 1;
        blue.route = blue.lanes[1];
        blue.produce();
        check(blue.population() == START_CAP + 1 && blue.waitingRecruits() == 0, "Trees release as one batch");
        check(south.combat.marching.stream().anyMatch(unit -> unit.type == BIRD && unit.road == blue.lanes[2]),
            "The second Tree's bird keeps its placement sector");
        check(south.combat.marching.stream().anyMatch(unit -> unit.type == BIRD && unit.road == blue.lanes[0]),
            "Tree's bird retains its own sector");

        checkTroop(EAST, AIRSHIP, 5, 30, 52.8f, 4, 36, 9);
        checkTroop(SOUTH, STAG, 2, 22, 99.2f, 3, 25, 3);
        checkTroop(WEST, SPIDER, 2, 18, 60.8f, 3, 20, 3);
        for (Card card : SHOP_POOL) check(card.faction == null, "no exclusives in the market");
        for (Card card : RECRUITS) check(card == BIRD || card == FISH || card == FROG, "no exclusives in castle recruits");
    }

    private static void wheatPickup() {
        Match match = fixture(EAST);
        Faction owner = match.player;
        Creature ally = match.combat.spawn(owner, STICKMAN, EAST.x, EAST.y);
        match.combat.enter(ally, null);
        int gold = owner.gold;
        ally.hp -= 1;
        check(WHEAT.cost == 1 && !WHEAT.targeted() && lift(owner, WHEAT)
                && owner.place(ally.x, ally.y) && ally.hp == ally.type.health && match.combat.wheat.isEmpty()
                && owner.gold == gold - 1 && owner.built == 0 && owner.income() == INCOME,
            "Wheat heals instantly on contact, caps HP and uses no site");

        Road road = Road.between(EAST, WEST);
        float middle = road.length / 2;
        float x = road.x(middle), y = road.y(middle);
        Creature enemy = match.combat.spawn(match.at(WEST), STICKMAN, x, y);
        match.combat.enter(enemy, null);
        enemy.hp -= 6;
        check(lift(owner, WHEAT) && owner.place(x, y) && match.combat.wheat.size() == 1,
            "Wheat can be dropped outside the base on an enemy");
        match.step();
        check(enemy.hp == enemy.type.health - 6 && match.combat.wheat.size() == 1, "enemies cannot eat Wheat");
        enemy.owner.home.remove(enemy);
        match.combat.removeFootprint(enemy);
        Creature marcher = match.combat.spawn(owner, HORSE, road.x(middle - 52), road.y(middle - 52));
        Creature woundedLarge = match.combat.spawn(owner, GOLEM, EAST.x, EAST.y + 48);
        match.combat.enter(woundedLarge, null);
        woundedLarge.hp -= 26;
        check(lift(owner, WHEAT) && owner.place(woundedLarge.x, woundedLarge.y)
                && woundedLarge.hp == GOLEM.health - 6, "Wheat restores exactly 20 HP when none is wasted");
        marcher.enter(road);
        marcher.distance = middle - 52;
        match.combat.marching.add(marcher);
        marcher.hp -= 6;
        for (int i = 0; i < HZ && !match.combat.wheat.isEmpty(); i++) match.step();
        check(match.combat.wheat.isEmpty() && marcher.hp == HORSE.health, "a moving ally eats Wheat once on contact");
        marcher.hp--;
        match.step();
        check(marcher.hp == HORSE.health - 1, "consumed Wheat cannot heal again");
        check(lift(owner, WHEAT) && owner.place(ally.x, ally.y) && match.combat.wheat.isEmpty(),
            "a full-health ally still consumes Wheat");
        gold = owner.gold;
        check(lift(owner, WHEAT) && owner.release(BATTLEFIELD_EDGE + 1, 0, true).status == Placement.Status.AREA
                && owner.gold == gold && owner.hand[0] == WHEAT, "a drop beyond the battlefield returns Wheat");
    }

    private static void checkTroop(Side side, Card card, int cost, int hp, float speed, int damage, int cooldown, int wall) {
        Match match = fixture(side);
        Faction owner = match.player;
        int balance = owner.gold;
        check(card.cost == cost && card.health == hp && card.speed == speed && card.damage == damage
            && card.interval == cooldown && card.damage + card.wallBonus == wall, card + " ships its specified stats");
        check(lift(owner, card) && owner.place(side.x, side.y) && owner.population() == 1 && owner.gold == balance - cost,
            card + " uses normal placement and housing");
        owner.route = owner.lanes[1];
        match.step();
        Creature unit = match.combat.marching.get(0);
        check(!unit.onRoad() && unit.hp == hp && unit.distance < 0 && unit.moved > 0, card + " walks toward the gate after dispatch");
        unit.distance = unit.road.length;
        unit.x = unit.road.x(unit.distance);
        unit.y = unit.road.y(unit.distance);
        match.step();
        check(match.at(unit.road.to).hp == WALL, card + " starts a siege attack before damage");
        for (int i = 0; i < LUNGE_WINDUP; i++) match.step();
        check(match.at(unit.road.to).hp == WALL - wall, card + " applies its wall attack on impact");
    }

    private static void greenSupport() {
        for (Opponent.Style style : Opponent.Style.values()) {
            Match match = fixture(SOUTH);
            Faction green = match.at(WEST);
            Opponent ai = new Opponent(green, style);
            check(green.bag.size() == BAG_SIZE && Collections.frequency(green.bag, FROG) == 20
                && Collections.frequency(green.bag, HOUSE) == 3 && Collections.frequency(green.bag, WINDMILL) == 2,
                "exact Green bag for " + style);
            while (green.population() < START_CAP) {
                match.combat.enter(match.combat.spawn(green, STICKMAN, WEST.x, WEST.y), null);
            }
            Arrays.fill(green.hand, null);
            green.hand[0] = WINDMILL;
            green.hand[1] = HOUSE;
            ai.plan(match);
            match.ticks = AI_FIRST;
            ai.step(match);
            check(green.capacity() == START_CAP + HOUSE_CAP && green.income() == INCOME, style + " prioritizes useful housing");
            match.ticks += AI_INTERVAL;
            ai.step(match);
            check(green.income() == INCOME + WINDMILL_INCOME, style + " can use a legal windmill");
            if (style == Opponent.Style.RAIDER) {
                green.gold = 10;
                green.hand[0] = WINDMILL;
                match.ticks += AI_INTERVAL;
                ai.step(match);
                check(green.income() == INCOME + WINDMILL_INCOME, "Raider saves after its first income upgrade");
            }
        }
        Match humanGreen = new Match(new Random(3), WEST, Collections.nCopies(BAG_SIZE, MUSHROOM));
        check(Collections.frequency(humanGreen.player.bag, MUSHROOM) == BAG_SIZE, "human Green keeps normal custom cards");
    }

    private static final class Saves implements HueProfile.Storage {
        int unlocks, hueWrites, hue = HueProfile.DEFAULT;
        @Override public boolean unlocked() { return unlocks > 0; }
        @Override public int hue() { return hue; }
        @Override public void saveUnlock() { unlocks++; }
        @Override public void saveHue(int hue) { this.hue = hue; hueWrites++; }
        @Override public void clearProgress() { unlocks = 0; hue = HueProfile.DEFAULT; }
    }
}
