package com.epicness.ancientplace;

import com.badlogic.gdx.Input.Keys;

import java.util.Random;

import static com.epicness.ancientplace.Card.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

final class Milestone13Checks {
    public static void main(String[] args) {
        continuousDeployment();
        backyardQueue();
        meleeImpact();
        cardEffects();
        roadsAndStall();
        defeatAndTimer();
        System.out.println("Milestone 13 checks passed: continuous deployment, backyard queues, impact timing, card effects, route and stall geometry, Enter, defeat and timer");
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
    }

    private static Match match() {
        Match match = new Match(new Random(13), false);
        match.started = true;
        match.player.gold = 40;
        return match;
    }

    private static void continuousDeployment() {
        Match match = match();
        Faction player = match.player;
        player.route = player.lanes[1];
        float x = 18, y = SOUTH.y + 95;
        check(lift(player, HORSE) && player.place(x, y), "direct placement commits");
        Creature horse = player.home.get(0);
        check(horse.distanceSquared(x, y) < .0001f && player.population() == 1, "creature appears at its accepted position");
        for (int i = 0; i < 160 && !horse.onRoad(); i++) {
            x = horse.x;
            y = horse.y;
            match.step();
            float travel = (float)Math.sqrt(horse.distanceSquared(x, y));
            check(travel <= HORSE.speed / (float)HZ + .001f, "departure tick moved " + travel + " world units");
        }
        check(horse.road == player.route && horse.onRoad() && player.population() == 1
            && player.gold == 40 - HORSE.cost, "one dispatch reaches the selected road with one payment and housing slot");
    }

    private static void backyardQueue() {
        Match match = match();
        Faction player = match.player;
        float x = 24, y = SOUTH.y - 310;
        player.extraHousing = 100;
        check(lift(player, HOUSE) && player.release(x, y, true).status == Placement.Status.AREA,
            "the backyard remains outside plot placement");
        check(lift(player, HORSE) && player.resolve(x, y, true).y == y, "preview keeps the backyard coordinate");
        check(player.release(0, SOUTH.y - BASE_RADIUS - 1, true).status == Placement.Status.AREA
            && BattleScreen.releaseCue(HORSE, Placement.Status.AREA, true) == GameAudio.Cue.BLOCKED
            && player.gold == 40 && player.hand[0] == HORSE, "outside a base plays refusal and returns the same deal");
        player.purchased = HORSE;
        check(player.takePurchase() && player.release(x, y, false).status == Placement.Status.OUTSIDE
            && player.purchased == HORSE, "invalid HUD drop returns prepaid card");

        while (player.waiting.isEmpty() && player.home.size() < 100) {
            match.combat.enter(match.combat.spawn(player, STICKMAN, x, y), null);
        }
        check(player.waiting.size() == 1 && player.home.stream().allMatch(unit -> unit.y < SOUTH.y), "nearby search stays in backyard");
        int population = player.population();
        check(lift(player, HORSE) && player.place(x, y) && player.waiting.size() == 2
            && player.population() == population + 1 && player.gold == 40 - HORSE.cost, "crowded placement commits exactly once");
        Creature queued = player.waiting.get(1);
        player.route = player.lanes[1];
        match.step();
        check(player.waiting.contains(queued) && queued.x == x && queued.y == y, "blocked admission retains original drop point");
        for (Creature unit : player.home) unit.hp = 0;
        match.step();
        check(player.waiting.isEmpty() && match.combat.marching.contains(queued) && queued.distance < 0
            && queued.distanceSquared(x, y) < 32 * 32 && player.population() == 2 && player.gold == 40 - HORSE.cost,
            "queued horse is admitted once and begins normal gate movement in its backyard");
        for (int i = 0; i < 260 && !queued.onRoad(); i++) {
            float beforeX = queued.x, beforeY = queued.y;
            match.step();
            check(queued.distanceSquared(beforeX, beforeY) <= 10, "no teleport along the full backyard approach");
        }
        check(queued.onRoad(), "queued Horse eventually reaches the selected lane");
    }

    private static Creature march(Match match, Side owner, Card card, Road road, float along) {
        Creature unit = match.combat.spawn(match.at(owner), card, road.x(along), road.y(along));
        unit.enter(road);
        unit.distance = along;
        match.combat.marching.add(unit);
        return unit;
    }

    private static void tick(Match match, int count) {
        for (int i = 0; i < count; i++) match.step();
    }

    private static void meleeImpact() {
        for (Card card : new Card[]{FROG, DRAGON}) {
            Match match = match();
            Road road = match.player.lanes[1];
            int windup = card == FROG ? TONGUE_EXTEND : LUNGE_WINDUP;
            Creature unit = march(match, SOUTH, card, road, road.length);
            float x = unit.x, y = unit.y;
            int[] hits = {0};
            match.events = new Match.Events() {
                @Override public void wallDamaged(Faction faction, boolean player, int tick) { hits[0]++; }
            };
            tick(match, windup);
            check(match.at(NORTH).hp == WALL && hits[0] == 0, card + " wall windup deals no early damage");
            match.step();
            check(match.at(NORTH).hp == WALL - card.damage && hits[0] == 1 && unit.x == x && unit.y == y
                && unit.distance == road.length && (card == FROG ? unit.tongueProgress() == 1 : unit.drawY() > y),
                card + " hits the wall at the animation peak without moving its footprint");
            tick(match, card.interval - 1);
            check(hits[0] == 1, "wall attack respects the regular cooldown");
            match.step();
            check(hits[0] == 2, "wall receives a second impact one cooldown after the first");
        }

        for (boolean dies : new boolean[]{false, true}) {
            Match match = match();
            Road road = match.player.lanes[1], reverse = Road.between(NORTH, SOUTH);
            Creature attacker = march(match, SOUTH, DRAGON, road, road.length / 2 - 15);
            Creature original = march(match, NORTH, STICKMAN, reverse, reverse.length / 2 - 13);
            Creature alternate = march(match, NORTH, STICKMAN, reverse, reverse.length / 2 - 65);
            match.step();
            check(attacker.strikeTarget == original && original.hp == STICKMAN.health, "windup captures its original target");
            if (dies) original.takeDamage(match.at(EAST), original.hp, original.x, original.y, match.events);
            else original.setSpawn(original.x + 90, original.y);
            alternate.setSpawn(attacker.x, attacker.y + 29);
            tick(match, LUNGE_WINDUP);
            check(alternate.hp == STICKMAN.health && attacker.owner.kills == 0 && !attacker.windingUp(),
                "dead or out-of-reach target cancels a swing without retargeting");
        }
    }

    private static void cardEffects() {
        Match green = new Match(new Random(13), WEST, Faction.preset(), false, new Codex(null));
        green.started = true;
        Faction player = green.player;
        Site site = player.sites[0];
        check(lift(player, HOUSE) && player.place(site.x, site.y) && player.capacity() == 12
            && player.demolish(site) && player.capacity() == START_CAP, "House adds and removes four housing");
        Creature dragon = green.combat.spawn(player, DRAGON, WEST.x + 120, WEST.y);
        green.combat.enter(dragon, null);
        dragon.equipment = PICKAXE;
        check(lift(player, MUSHROOM) && player.resolve(dragon.x, dragon.y, true).target == dragon
            && player.place(dragon.x, dragon.y) && dragon.mushroom && dragon.equipment == PICKAXE
            && dragon.battlefieldSize() == 234 && player.built == 0, "Mushroom buffs equipped friends without a plot");
        int gold = player.gold;
        check(lift(player, MUSHROOM) && player.release(dragon.x, dragon.y, true).status == Placement.Status.TARGET
            && player.gold == gold, "invalid repeat preserves gold");
        check(player.take(0) && player.release(NORTH.x, NORTH.y, true).status == Placement.Status.TARGET,
            "empty enemy area has no Mushroom target");
        check(GOLEM.battlefieldSize() == 78 && AIRSHIP.battlefieldSize() == 78 && FROG.battlefieldSize() == 26,
            "visual multipliers retain the ordinary creature baseline");

        Match combat = match();
        Road road = combat.player.lanes[1], reverse = Road.between(NORTH, SOUTH);
        Creature frog = march(combat, SOUTH, FROG, road, road.length / 2 - 15);
        Creature bird = march(combat, NORTH, BIRD, reverse, reverse.length / 2 - 15);
        frog.mushroom = true;
        tick(combat, TONGUE_EXTEND + 1);
        check(bird.hp == BIRD.health - 2 * COUNTER_DAMAGE, "landed counter damage is doubled");
        Match siege = match();
        Creature cannon = march(siege, SOUTH, CANNON, road, road.length - 70);
        cannon.mushroom = true;
        tick(siege, 12);
        check(siege.at(NORTH).hp == WALL - 18, "landed wall bonus is included in the Mushroom multiplier");

        Match defenses = match();
        Site near = defenses.player.sites[0], far = defenses.player.sites[1];
        near.type = TOWER;
        far.type = SENTINEL;
        Creature enemy = new Creature(defenses.at(NORTH), STICKMAN, far.x, far.y - 194);
        enemy.owner.home.add(enemy);
        check(SOUTH.wallSector(enemy.x, enemy.y) == -1 && enemy.distanceSquared(near.x, near.y) > TOWER_RADIUS * TOWER_RADIUS,
            "defense fixture is local-only");
        tick(defenses, 16);
        check(enemy.hp == STICKMAN.health - SENTINEL.defenseDamage() && near.cooldown == 0, "only Sentinel reaches a local target beyond 120 units");
    }

    private static void roadsAndStall() {
        for (Side side : Side.ALL) {
            Road road = Road.between(side, side.destination(1));
            Road reverse = Road.between(road.to, road.from);
            check(road.distanceSquaredTo(0, 0) < .001f && Math.abs(road.length - Road.between(side, side.destination(0)).length) <= .5f,
                "middle curves share the center and stay within the equal-length tolerance");
            for (int i = 1; i + 1 < road.xs.length; i++) {
                float a = road.distances[i], b = reverse.length - a;
                check(Math.hypot(road.x(a) - reverse.x(b), road.y(a) - reverse.y(b)) < .01,
                    "the reversed approach traces the same road");
                float ax = road.xs[i] - road.xs[i - 1], ay = road.ys[i] - road.ys[i - 1];
                float bx = road.xs[i + 1] - road.xs[i], by = road.ys[i + 1] - road.ys[i];
                check(Math.abs(Math.atan2(ax * by - ay * bx, ax * bx + ay * by)) < .16, "middle route tangent changes gradually");
            }
            MarketLayout layout = new MarketLayout(side);
            for (int slot = 0; slot < OFFERS; slot++) {
                int x = layout.offerX(slot), y = layout.offerY(slot);
                check(layout.offerAt(x, y) == slot && layout.offerAt(x, y + 70) == -1, "offer hit areas stay clear of the awning");
            }
        }
    }

    private static void defeatAndTimer() {
        Match match = match();
        int[] recorded = {0};
        match.onComplete = () -> recorded[0]++;
        check(match.matchFraction() == 0 && !match.finalMinute(), "timer starts empty at 0:00");
        match.ticks = LIMIT - 60 * HZ - 1;
        check(!match.finalMinute(), "glow starts at exactly 9:00");
        match.step();
        check(match.matchFraction() == .9f && match.finalMinute(), "9:00 marks 90 percent and lights the glow");
        match.player.incoming = WALL;
        match.step();
        check(match.defeatChoice() && recorded[0] == 1, "early Play Again is available after the defeat is recorded");
        match.spectating = true;
        match.step();
        check(!match.finished && !match.defeatChoice() && recorded[0] == 1, "spectating continues without recording again");
        match.ticks = LIMIT - 1;
        match.step();
        check(match.finished && match.matchFraction() == 1 && match.finalMinute() && recorded[0] == 1,
            "10:00 fills the entire ring and completes without duplicate defeat");

        Match earlyFinish = match();
        earlyFinish.ticks = 300 * HZ - 1;
        for (Side side : Side.ALL) if (side != NORTH) earlyFinish.at(side).incoming = WALL;
        tick(earlyFinish, HZ);
        check(earlyFinish.finished && !earlyFinish.defeatChoice() && earlyFinish.matchFraction() == .5f
            && !earlyFinish.finalMinute(), "same-tick finish uses normal results and freezes a partial ring");
        check(BattleScreen.isConfirmKey(Keys.ENTER) && BattleScreen.isConfirmKey(Keys.NUMPAD_ENTER)
            && !BattleScreen.isConfirmKey(Keys.SPACE), "main and keypad Enter share the confirmation route");
    }
}
