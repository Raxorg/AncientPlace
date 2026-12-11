package com.epicness.ancientplace;

import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.BattleEffects.Kind.*;
import static com.epicness.ancientplace.Card.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

final class Milestone14Checks {
    public static void main(String[] args) {
        pulseAndProfile();
        equipment();
        rangedDamage();
        purchaseReplacement();
        fieldEvents();
        coalescingAndBudget();
        System.out.println("Milestone 14 checks passed: cycle pulse, unlocks, Sword attacks, purchase identity and field feedback");
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
    }

    private static Match match() {
        Match match = new Match(new Random(14), false);
        match.started = true;
        match.player.gold = 40;
        return match;
    }

    private static void tick(Match match, int count) {
        for (int i = 0; i < count; i++) match.step();
    }

    private static void pulseAndProfile() {
        Match match = match();
        match.ticks = LIMIT - CYCLE - 1;
        check(match.finalCyclePulse() == 0 && match.finalMinute(), "final minute and final-cycle boundary are distinct");
        match.step();
        check(match.finalCyclePulse() == 0, "9:36 starts at gold");
        tick(match, HZ / 2);
        float phase = match.finalCyclePulse();
        check(Math.abs(phase - .5f) < .001f && match.finalCyclePulse() == phase, "paused reads hold the active tick's phase");
        tick(match, HZ / 2);
        check(match.finalCyclePulse() == 1, "one second reaches red");
        tick(match, HZ);
        check(match.finalCyclePulse() == 0, "two seconds returns to gold");
        tick(match, 10);
        for (Side side : Side.ALL) if (side != SOUTH) match.at(side).incoming = WALL;
        match.step();
        check(match.finished && match.finalCyclePulse() == 0, "early finish stops an already active pulse");
        Match timed = match();
        timed.ticks = LIMIT - 1;
        timed.step();
        check(timed.matchFraction() == 1 && timed.finalCyclePulse() == 0, "timed finish keeps a full purple ring and stops the pulse");

        List<Card> preset = Faction.preset();
        check(StartingBag.valid(preset, SOUTH, false), "the shared recipe remains legal for South");
        check(Collections.frequency(preset, SWORD) == 2 && Card.values().length == 21, "two Swords replace the removed slot");
        HueProfile profile = new HueProfile(new HueProfile.Storage() {
            @Override public boolean unlocked() { return true; }
            @Override public int hue() { return 217; }
            @Override public void saveUnlock() { throw new AssertionError("existing completion flag was already set"); }
            @Override public void saveHue(int hue) { throw new AssertionError("saved hue was not changed"); }
            @Override public void clearProgress() { throw new AssertionError("progress was not reset"); }
        });
        profile.completeMatch();
        check(profile.unlocked() && profile.hue() == 217 && StartingBag.valid(Collections.nCopies(BAG_SIZE, AIRSHIP), EAST, profile.unlocked()),
            "existing profile completion still unlocks hue and faction cards");
    }

    private static Creature march(Match match, Faction owner, Card card, Road road, float along) {
        Creature unit = match.combat.spawn(owner, card, road.x(along), road.y(along));
        unit.enter(road);
        unit.distance = along;
        match.combat.marching.add(unit);
        return unit;
    }

    private static void equipment() {
        Match match = match();
        Faction player = match.player;
        Road road = player.lanes[1], reverse = Road.between(NORTH, SOUTH);
        Creature frog = march(match, player, FROG, road, road.length / 2 - 15);
        Creature bird = march(match, match.at(NORTH), BIRD, reverse, reverse.length / 2 - 15);
        check(!player.canEquip(SWORD, bird) && player.canEquip(SWORD, frog), "Sword accepts marching allies and excludes enemies");
        check(lift(player, SWORD) && player.resolve(frog.x + 36, frog.y, true).target == frog
            && player.place(frog.x + 36, frog.y) && count(match, EQUIP) == 1, "preview and release accept the same 36-unit boundary");
        int gold = player.gold;
        check(lift(player, SWORD) && !player.place(frog.x, frog.y) && player.gold == gold && count(match, EQUIP) == 1,
            "a repeat equip has no payment or effect");
        frog.mushroom = true;
        match.step();
        check(count(match, IMPACT) == 0 && bird.hp == BIRD.health, "windup has no hit effect");
        tick(match, TONGUE_EXTEND);
        check(bird.hp == BIRD.health - (COUNTER_DAMAGE + 1) * 2 && count(match, IMPACT) == 1,
            "counter is doubled after adding the Sword and one effect accompanies the actual hit");

        Match aiMatch = match();
        Faction rival = aiMatch.at(NORTH);
        Creature early = aiMatch.combat.spawn(rival, DRAGON, NORTH.x + 90, NORTH.y);
        Creature late = aiMatch.combat.spawn(rival, STICKMAN, NORTH.x - 90, NORTH.y - 100);
        aiMatch.combat.enter(early, null);
        aiMatch.combat.enter(late, null);
        check(rival.preferredToolTarget(SWORD) == late && !late.canFight(), "AI prefers an unarmed Stickman over an older ally");
        Opponent ai = new Opponent(rival, Opponent.Style.BUILDER);
        for (int i = 0; i < HAND; i++) rival.hand[i] = null;
        rival.hand[0] = SWORD;
        ai.step(aiMatch);
        check(late.canFight() && late.attackDamage(early) == 6 && rival.preferredToolTarget(SWORD) == early, "AI equips legally and falls back by spawn order");
        late.mushroom = true;
        check(late.attackDamage(early) == 12 && late.attackDamage(null) == 12, "armed Stickman doubles from 6 to 12");
    }

    private static void rangedDamage() {
        Match match = match();
        Faction player = match.player;
        Road road = player.lanes[1], reverse = Road.between(NORTH, SOUTH);
        Creature cannon = march(match, player, CANNON, road, road.length / 2 - 45);
        Creature target = march(match, match.at(NORTH), STICKMAN, reverse, reverse.length / 2 - 45);
        match.step();
        check(match.combat.projectiles.size() == 1 && count(match, RANGED_IMPACT) == 0, "launch precedes impact");
        check(lift(player, SWORD) && player.place(cannon.x, cannon.y), "equip the ranged attacker during flight");
        cannon.mushroom = true;
        while (target.hp == STICKMAN.health && match.ticks < 15) match.step();
        check(target.hp == STICKMAN.health - 2 && count(match, RANGED_IMPACT) == 1, "in-flight shot retains its launch damage");
        while (target.hp == STICKMAN.health - 2 && match.ticks < 60) match.step();
        check(target.hp == STICKMAN.health - 2 - 6, "next shot snapshots Sword plus Mushroom");

        Match siege = match();
        cannon = march(siege, siege.player, CANNON, road, road.length - 78);
        cannon.equipment = SWORD;
        cannon.mushroom = true;
        tick(siege, 12);
        check(siege.at(NORTH).hp == WALL - (2 + 7 + 1) * 2, "wall value applies Sword after the siege bonus and doubles the total");
    }

    private static void purchaseReplacement() {
        Match match = match();
        Faction buyer = match.player;
        PurchaseDelivery delivery = new PurchaseDelivery();
        Shop.Purchase[] latest = {null};
        match.shop.purchases = (purchase, owner, x, y) -> {
            check(owner.ownsPurchase(purchase), "new purchase is current before delivery starts");
            latest[0] = purchase;
            delivery.start(purchase);
        };
        match.shop.stock[0] = match.shop.stock[1] = HORSE;
        match.shop.stock[2] = DRAGON;
        int startingBag = buyer.bag.size();
        buyer.gold = 2 * HORSE.cost;
        check(match.shop.buy(buyer, 0) && !delivery.advance(buyer, .35f), "first copy starts delivery");
        Shop.Purchase first = latest[0];
        check(match.shop.buy(buyer, 1) && first.discarded && latest[0] != first && !buyer.ownsPurchase(first)
            && delivery.progress() == 0, "same-card replacement cancels the first delivery and restarts the clock");
        check(!match.shop.buy(buyer, 2) && !match.shop.buy(buyer, 0) && buyer.ownsPurchase(latest[0]) && delivery.active(buyer),
            "unaffordable and sold attempts preserve the new card and its delivery");
        check(!delivery.advance(buyer, .14f) && delivery.advance(buyer, .35f) && !delivery.advance(buyer, 1),
            "only the replacement reaches the slot and cues once");
        check(buyer.takePurchase(), "lift the latest prepaid card");
        Shop.Purchase dragged = buyer.heldPurchase();
        buyer.gold = DRAGON.cost;
        check(match.shop.buy(buyer, 2) && dragged.discarded && buyer.held == null && buyer.bag.size() == startingBag,
            "replacement cancels a held card without a bag copy or refund");
        check(buyer.takePurchase() && !buyer.releasePurchase(dragged, 0, SOUTH.y - 100, true).legal() && buyer.held == DRAGON,
            "stale release cannot commit or cancel the current prepaid drag");
        check(!buyer.place(0, 0) && buyer.purchased() == DRAGON && buyer.takePurchase() && buyer.place(0, SOUTH.y - 100)
            && buyer.purchased() == null && buyer.gold == 0 && buyer.bag.size() == startingBag + 1
            && buyer.bag.get(startingBag) == DRAGON, "only the final committed card is added to the bag");
    }

    private static long count(Match match, BattleEffects.Kind kind) {
        return match.combat.effects.active.stream().filter(effect -> effect.kind == kind).count();
    }

    private static void fieldEvents() {
        Match match = match();
        Faction player = match.player;
        float x = 30, y = SOUTH.y - 285;
        player.extraHousing = 100;
        while (player.waiting.isEmpty() && player.home.size() < 100) {
            match.combat.enter(match.combat.spawn(player, STICKMAN, x, y), null);
        }
        check(lift(player, HORSE) && player.place(x, y) && count(match, PLACE) == 0, "queued play has no premature confirmation");
        Creature queued = player.waiting.get(player.waiting.size() - 1);
        for (Creature unit : player.home) unit.hp = 0;
        match.step();
        check(count(match, PLACE) == 1 && match.combat.effects.active.get(0).x == queued.x
            && match.combat.effects.active.get(0).y == queued.y && queued.y < SOUTH.y, "queued effect uses real backyard admission coordinates");
        check(lift(player, CAMP) && player.place(queued.x, queued.y), "Camp can share occupied backyard ground");
        tick(match, HZ);
        check(count(match, HEAL) == 0, "full health gives no heal effect");
        queued.hp--;
        tick(match, HZ);
        check(queued.hp == queued.type.health && count(match, HEAL) == 1, "effective healing emits one arc for the healed ally");
        Chest chest = new Chest(Chest.SITES[0]);
        chest.progress = CAPTURE - 1;
        chest.claimant = player;
        match.chests.add(chest);
        march(match, player, HORSE, chest.road, chest.distance + RADIUS + 10);
        int gold = player.gold;
        match.step();
        check(player.gold == gold + PAYOUT && count(match, CHEST) == 1, "chest burst waits for the actual payout");
        match.ticks = CYCLE - 1;
        match.step();
        check(count(match, RESTOCK) == 1, "market restock glints fire at the reset");
    }

    private static void coalescingAndBudget() {
        Match match = match();
        float x = NORTH.gateX(SOUTH), y = NORTH.gateY(SOUTH);
        Faction wall = match.at(NORTH);
        wall.hitWall(3, NORTH.gateX(EAST), NORTH.gateY(EAST), false);
        match.combat.projectiles.add(new Projectile(match.player, wall, 3, 300, x, y, x, y));
        match.step();
        BattleEffects.Effect wallHit = match.combat.effects.active.get(0);
        check(wall.hp == WALL - 6 && count(match, WALL_HIT) == 1 && wallHit.ranged && wallHit.x == x && wallHit.y == y,
            "same-tick hits emit one burst with the projectile ring at its own impacted gate");
        wall.hp = 2;
        tick(match, 12);
        for (int i = 0; i < 2; i++) match.combat.projectiles.add(new Projectile(match.player, wall, 2, 300, x, y, x, y));
        match.step();
        check(wall.hp == 0 && count(match, COLLAPSE) == 1 && count(match, WALL_HIT) == 0, "collapse replaces routine chips");

        Creature first = match.combat.spawn(wall, BIRD, 0, 50), second = match.combat.spawn(wall, BIRD, 30, 50);
        match.combat.death(first);
        check(count(match, DEATH_DOTS) == 1, "isolated death adds secondary dots");
        match.combat.death(second);
        check(count(match, DEATH_DOTS) == 0 && match.combat.deaths.size() == 2, "cluster suppresses dots and keeps both skulls");
        BattleEffects effects = match.combat.effects;
        for (int i = 0; i < 120; i++) effects.add(IMPACT, i, 0, SOUTH);
        check(effects.active.size() == BattleEffects.CAPACITY - BattleEffects.RESERVED, "routine sparks leave capacity available");
        for (int i = 0; i < 12; i++) effects.add(CHEST, i, 0, SOUTH);
        check(effects.active.size() == BattleEffects.CAPACITY && count(match, COLLAPSE) == 1 && count(match, CHEST) == 12,
            "critical feedback claims reserved space and evicts routine sparks");
        for (int i = 0; i < 90; i++) effects.add(IMPACT, i, 0, SOUTH);
        check(count(match, COLLAPSE) == 1 && count(match, CHEST) == 12 && effects.active.size() == BattleEffects.CAPACITY,
            "routine sparks cannot displace critical events under load");
    }
}
