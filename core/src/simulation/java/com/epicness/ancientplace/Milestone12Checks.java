package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Card.*;
import static com.epicness.ancientplace.CardFixture.lift;
import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

final class Milestone12Checks {
    public static void main(String[] args) {
        ranged(CANNON);
        ranged(AIRSHIP);
        gateSiege();
        deadTarget();
        defenses();
        meleeAndFacing();
        discoveryPausesWorld();
        campPlacementAndHealing();
        campObstacle();
        handAndButtons();
        System.out.println("Milestone 12 checks passed: ranged tracking and arrival, defense eligibility and pulse, melee and facing, skulls, Camp, and input");
    }

    private static void check(boolean condition, String rule) {
        if (!condition) throw new AssertionError(rule);
    }

    private static Match match() {
        Match match = new Match(new Random(12), false);
        match.started = true;
        match.player.gold = 40;
        return match;
    }

    private static Creature march(Match match, Side owner, Card card, Road road, float distance) {
        Creature unit = match.combat.spawn(match.at(owner), card, road.x(distance), road.y(distance));
        unit.setSpawn(road.x(distance), road.y(distance));
        unit.enter(road);
        unit.distance = distance;
        match.combat.marching.add(unit);
        return unit;
    }

    private static Creature idle(Match match, Side owner, float x, float y) {
        Creature unit = match.combat.spawn(match.at(owner), STICKMAN, x, y);
        unit.setSpawn(x, y);
        unit.owner.home.add(unit);
        return unit;
    }

    private static void tick(Match match, int count) {
        for (int i = 0; i < count; i++) match.step();
    }

    private static class Events implements Match.Events {
        int launches, hits, deaths;

        @Override public void cannonShot(Creature unit) { launches++; }
        @Override public void creatureHit(Creature unit) { hits++; }
        @Override public void creatureKilled(Creature unit) { deaths++; }
    }

    private static void ranged(Card kind) {
        Match match = match();
        Events events = new Events();
        match.events = events;
        Road road = Road.between(SOUTH, NORTH);
        float start = road.length / 2 - 75;
        Creature attacker = march(match, kind == CANNON ? SOUTH : EAST, kind, road, start);
        Road reverse = Road.between(NORTH, SOUTH);
        Creature target = march(match, NORTH, STICKMAN, reverse, reverse.length - start - kind.attackRange() - 4);
        target.hp = kind.damage;
        match.step();
        check(attacker.moved > 0 && attacker.cooldown == 0 && match.combat.projectiles.isEmpty(), kind + " closes outside range");
        for (int i = 0; i < 5 && match.combat.projectiles.isEmpty(); i++) match.step();
        check(match.combat.projectiles.size() == 1 && attacker.moved == 0 && attacker.cooldown == kind.interval,
            kind + " halts and starts cooldown at launch");
        check(target.hp == kind.damage && events.hits == 0 && events.deaths == 0
            && events.launches == (kind == CANNON ? 1 : 0), "launch cue is separate from hit feedback");
        Projectile shot = match.combat.projectiles.get(0);
        float launchX = shot.x, launchY = shot.y, targetStart = target.y;
        match.step();
        float dx = shot.x - launchX, dy = shot.y - launchY;
        check(Math.abs(Math.sqrt(dx * dx + dy * dy) - kind.projectileSpeed() / (float)HZ) < .01
            && target.y != targetStart && target.hp > 0, "first flight tick moves at shot speed while target moves");
        float previousX = shot.x;
        target.x += 42;
        target.offRoad = true;
        match.step();
        check(shot.x > previousX, "shot turns as the target moves off its original bearing");
        for (int i = 0; i < 15 && !match.combat.projectiles.isEmpty(); i++) match.step();
        check(!match.combat.marching.contains(target) && target.hp == 0 && attacker.owner.kills == 1
            && events.hits == 1 && events.deaths == 1 && match.combat.deaths.size() == 1, "arrival emits one hit, death and credit");
        check(target.y != targetStart && match.combat.deaths.get(0).y == target.y, "skull uses the moving target's final position");
        tick(match, 5);
        check(events.hits == 1 && attacker.owner.kills == 1, "resolved shot cannot hit again");
    }

    private static void gateSiege() {
        for (Card kind : new Card[]{CANNON, AIRSHIP}) {
            Match match = match();
            Road road = Road.between(SOUTH, NORTH);
            Creature attacker = march(match, SOUTH, kind, road, road.length - kind.attackRange() + 1);
            tick(match, 5);
            check(!attacker.atWall(NORTH) && attacker.siegeSwings == 0 && match.at(NORTH).hp == WALL,
                kind + " cannot siege from creature firing range");
            attacker.setSpawn(road.x(road.length), road.y(road.length));
            attacker.distance = road.length;
            tick(match, (SIEGE_SWINGS - 1) * kind.interval);
            check(match.at(NORTH).hp == WALL && attacker.siegeSwings == SIEGE_SWINGS - 1, "gate siege retains its swing cadence");
            match.step();
            check(match.at(NORTH).hp == WALL - kind.siege && match.combat.projectiles.isEmpty(), "fourth gate swing applies normal wall damage");
        }
    }

    private static void deadTarget() {
        Match match = match();
        Events events = new Events();
        match.events = events;
        Road road = Road.between(SOUTH, NORTH);
        Creature attacker = march(match, SOUTH, CANNON, road, road.length / 2 - 50);
        Road reverse = Road.between(NORTH, SOUTH);
        Creature target = march(match, NORTH, STICKMAN, reverse, reverse.length / 2 - 40);
        Creature bystander = march(match, NORTH, STICKMAN, reverse, reverse.length / 2 - 80);
        match.step();
        check(match.combat.projectiles.size() == 1, "shot launches before target dies");
        target.takeDamage(match.at(WEST), target.hp, target.x, target.y + 10, events);
        match.step();
        check(match.combat.projectiles.size() == 1 && target.removed, "flight continues after target removal");
        tick(match, 12);
        check(match.combat.projectiles.isEmpty() && bystander.hp == STICKMAN.health && match.at(WEST).kills == 1
            && attacker.owner.kills == 0 && events.hits == 1 && events.deaths == 1, "dead target absorbs no new damage or credit");
    }

    private static void defenses() {
        for (Card defense : new Card[]{TOWER, SENTINEL}) {
            Match match = match();
            Faction owner = match.at(NORTH);
            Site site = owner.sites[SITES_PER_SECTOR];
            site.type = defense;
            Creature sector = idle(match, SOUTH, 0, NORTH.y - BASE_RADIUS - 20);
            Creature radial = idle(match, EAST, site.x + 80, site.y);
            Creature tied = idle(match, WEST, site.x - 80, site.y);
            check(NORTH.wallSector(sector.x, sector.y) == site.sector
                && sector.distanceSquared(site.x, site.y) > DEFENSE_RADIUS * DEFENSE_RADIUS
                && NORTH.wallSector(radial.x, radial.y) == -1, "sector and radius eligibility are independent");
            match.step();
            check(site.cooldown == TOWER_INTERVAL && site.pulse(match.ticks) > 1 && match.combat.projectiles.size() == 1
                && radial.hp == STICKMAN.health, "launch starts defensive scale pulse and cooldown");
            Projectile shot = match.combat.projectiles.get(0);
            check(shot.x == site.x && shot.y == site.y, "pulse preserves the projectile origin");
            match.step();
            check(Math.abs(shot.x - site.x - DEFENSE_SHOT_SPEED / (float)HZ) < .01f && shot.y == site.y,
                "equal distance uses spawn order and tracks the nearest eligible enemy");
            tick(match, TOWER_INTERVAL - 2);
            check(radial.hp == STICKMAN.health - defense.defenseDamage() && tied.hp == STICKMAN.health
                && sector.hp == STICKMAN.health && site.pulse(match.ticks) == 1, "one arrival, fixed damage, and pulse settles");
            radial.takeDamage(owner, radial.hp, site.x, site.y, match.events);
            tied.takeDamage(owner, tied.hp, site.x, site.y, match.events);
            tick(match, TOWER_INTERVAL);
            check(sector.hp == STICKMAN.health - defense.defenseDamage(), "far wall-sector attack also resolves on arrival");
        }
    }

    private static void meleeAndFacing() {
        Match match = match();
        Road road = Road.between(SOUTH, NORTH), reverse = Road.between(NORTH, SOUTH);
        Creature swordsman = march(match, SOUTH, STICKMAN, road, road.length / 2 - 15);
        swordsman.equipment = SWORD;
        Creature target = march(match, NORTH, STICKMAN, reverse, reverse.length / 2 - 15);
        float savedX = swordsman.x, savedY = swordsman.y, progress = swordsman.distance;
        match.step();
        check(target.hp == STICKMAN.health - STICKMAN.damage && swordsman.cooldown == STICKMAN.interval, "melee still hits immediately");
        tick(match, 3);
        check(swordsman.drawY() > savedY && swordsman.x == savedX && swordsman.y == savedY
            && swordsman.distance == progress, "equipped attacker lunges only in presentation");
        tick(match, LUNGE_TICKS);
        check(swordsman.drawX() == savedX && swordsman.drawY() == savedY, "lunge returns to the footprint");

        Match ending = match();
        ending.at(WEST).hp = ending.at(EAST).hp = 0;
        Creature a = march(ending, SOUTH, BIRD, road, road.length / 2 - 15);
        Creature b = march(ending, NORTH, BIRD, reverse, reverse.length / 2 - 15);
        a.hp = b.hp = BIRD.damage;
        ending.ticks = LIMIT - 1;
        ending.step();
        check(ending.finished && ending.combat.marching.isEmpty() && ending.combat.deaths.size() == 2
            && ending.combat.deaths.get(0).y != ending.combat.deaths.get(1).y
            && a.owner.kills == 1 && b.owner.kills == 1, "simultaneous final kills each leave an independent skull");
        ending.step();
        check(ending.combat.deaths.size() == 2, "final effects persist after match ticks stop");

        for (Card card : Card.values()) {
            if (!card.creature()) continue;
            Creature moving = match.combat.spawn(match.player, card, 0, SOUTH.y + 100);
            Spacing spacing = new Spacing();
            int nativeFacing = card == AIRSHIP ? -1 : card == FROG || card == STICKMAN || card == GOLEM || card == SPIDER ? 0 : 1;
            for (int direction : new int[]{-1, 1}) {
                moving.beginTick();
                moving.walkTo(moving.x + 30 * direction, moving.y, spacing, null);
                check(moving.facingLeft == (direction < 0)
                    && Battlefield.spriteFacing(card, moving.facingLeft) == (nativeFacing == 0 ? 1 : nativeFacing * direction),
                    card + " renders its native pose in either direction");
            }
        }
    }

    private static void campPlacementAndHealing() {
        Match match = match();
        Faction player = match.player;
        Creature ally = idle(match, SOUTH, 30, 60), enemy = idle(match, NORTH, 60, 60);
        ally.hp -= 2;
        enemy.hp -= 2;
        int gold = player.gold;
        check(CAMP.cost == 3 && !CAMP.building() && !CAMP.producer() && !CAMP.creature(), "Camp is a separate placement");
        check(lift(player, CAMP) && player.resolve(0, 0, true).legal() && player.resolve(SOUTH.x, SOUTH.y + 105, true).legal(),
            "Camp previews on clear ground inside or outside the base");
        Creature blocker = idle(match, NORTH, 0, 0);
        check(player.release(0, 0, true).status == Placement.Status.BLOCKED && player.gold == gold && player.hand[0] == CAMP,
            "a creature entering the preview invalidates release without payment");
        blocker.setSpawn(300, 300);
        check(player.take(0) && player.place(0, 0) && player.gold == gold - CAMP.cost && player.built == 0,
            "valid release spends gold and leaves plots free");
        check(lift(player, CAMP) && player.resolve(28, 0, true).status == Placement.Status.BLOCKED
            && player.resolve(SOUTH.x, SOUTH.y, true).status == Placement.Status.BLOCKED
            && player.resolve(SOUTH.gateX(NORTH), SOUTH.gateY(NORTH) + 36, true).status == Placement.Status.BLOCKED
            && player.resolve(player.sites[0].x, player.sites[0].y, true).status == Placement.Status.BLOCKED
            && player.resolve(match.shop.layout.x, match.shop.layout.y, true).status == Placement.Status.BLOCKED,
            "occupied fire, castle spawn, gate, plot, and market are blocked");
        check(player.place(60, 0) && match.combat.campfires.size() == 2 && player.waitingRecruits() == 0,
            "healing circles can overlap");
        int wounded = ally.hp;
        tick(match, HZ - 1);
        check(ally.hp == wounded, "the first heal takes a second");
        match.step();
        check(ally.hp == wounded + 1 && enemy.hp == wounded, "overlap heals a friendly creature only once per second");
        tick(match, 2 * HZ);
        check(ally.hp == ally.type.health && enemy.hp == wounded, "healing caps at maximum HP");
        tick(match, CAMP_DURATION - 3 * HZ);
        check(match.combat.campfires.isEmpty() && player.waitingRecruits() == 0, "both fires expire at twelve seconds");
    }

    private static void discoveryPausesWorld() {
        Match match = new Match(new Random(12) {
            @Override public int nextInt(int bound) { return bound == 100 ? 0 : super.nextInt(bound); }
        }, false);
        match.started = true;
        Creature miner = match.combat.spawn(match.player, DRAGON, SOUTH.x, SOUTH.y);
        miner.equipment = PICKAXE;
        match.combat.enter(miner, null);
        check(lift(match.player, CAMP) && match.player.place(250, 110), "place fire before a discovery");
        Campfire fire = match.combat.campfires.get(0);
        Road road = Road.between(SOUTH, NORTH), reverse = Road.between(NORTH, SOUTH);
        march(match, SOUTH, CANNON, road, road.length / 2 - 45);
        Creature target = march(match, NORTH, STICKMAN, reverse, reverse.length / 2 - 45);
        match.ticks = CYCLE - 2;
        tick(match, 2);
        check(match.discovery() != null && match.combat.projectiles.size() == 1 && miner.removed
            && match.combat.deaths.isEmpty(), "the reveal queues at tick end with the shot and its own effect separate");
        Projectile shot = match.combat.projectiles.get(0);
        float x = shot.x, y = shot.y;
        int remaining = fire.remaining;
        tick(match, HZ);
        check(match.ticks == CYCLE && shot.x == x && shot.y == y && target.hp == STICKMAN.health
            && fire.remaining == remaining, "a queued reveal freezes flight, damage and fire lifetime");
        match.dismissDiscovery();
        tick(match, 12);
        check(target.hp == STICKMAN.health - CANNON.damage && fire.remaining == remaining - 12,
            "flight and Camp resume on match ticks");
    }

    private static void campObstacle() {
        Match match = match();
        Road road = Road.between(SOUTH, NORTH);
        float center = road.length / 2;
        check(lift(match.player, CAMP) && match.player.place(road.x(center), road.y(center)), "campfire can be placed on open road");
        Creature horse = march(match, SOUTH, HORSE, road, center - 60);
        float minimum = Float.MAX_VALUE;
        for (int i = 0; i < 85; i++) {
            match.step();
            minimum = Math.min(minimum, horse.distanceSquared(road.x(center), road.y(center)));
        }
        check(minimum >= (CAMP_SOLID + FOOTPRINT - .01f) * (CAMP_SOLID + FOOTPRINT - .01f)
            && horse.distance > center + 36, "swept movement avoids the solid footprint and passes on the road");
        Spacing spacing = new Spacing(match.combat.campfires);
        check(!spacing.free(horse, road.x(center), road.y(center)), "active campfire blocks entry");
        tick(match, CAMP_DURATION - 85);
        check(spacing.free(horse, road.x(center), road.y(center)), "expiration releases the obstacle");
    }

    private static void handAndButtons() {
        HandLayout hand = new HandLayout();
        Card[] cards = {FROG, TREE, CAMP, HORSE};
        int x = HandLayout.centerX(0), y = HandLayout.centerY(0);
        check(!HandLayout.contains(0, x + 49, y + 59, false), "rotated corner outside the visible card misses");
        int overlapX = HandLayout.centerX(1) - 47;
        check(HandLayout.contains(0, overlapX, y, false) && HandLayout.baseSlot(overlapX, y, cards) == 1,
            "static overlap selects the card rendered on top");
        hand.hover(x, y, cards);
        hand.hover(overlapX, y, cards);
        check(hand.hovered() == 0 && hand.slotAt(overlapX, y, cards) == 0, "lifted card stays above its neighbor");
        int raised = y + 70;
        check(hand.slotAt(x, raised, cards) == 0 && hand.blocks(x, raised)
            && !hand.blocks(Hud.PURCHASE_X, Hud.HAND_Y) && Hud.purchaseSlot(Hud.PURCHASE_X, Hud.HAND_Y),
            "lifted geometry is interactive and the purchase slot is separate");
        Buttons buttons = new Buttons();
        int[] actions = {0};
        buttons.add(Controls.GEAR, () -> actions[0]++);
        buttons.add(Controls.HELP, () -> actions[0] += 10);
        buttons.move(Controls.GEAR.x, Controls.GEAR.y);
        float hover = buttons.highlight(Controls.GEAR);
        check(hover > 0 && buttons.press(Controls.GEAR.x, Controls.GEAR.y) && buttons.highlight(Controls.GEAR) > hover,
            "hover and press brighten an enabled control");
        buttons.move(Controls.HELP.x, Controls.HELP.y);
        check(buttons.highlight(Controls.GEAR) == 0 && buttons.highlight(Controls.HELP) == 0, "drag out restores normal appearance");
        check(buttons.release(Controls.HELP.x, Controls.HELP.y) && actions[0] == 0, "release over a different control never activates it");
        buttons.press(Controls.GEAR.x, Controls.GEAR.y);
        buttons.move(1000, 39);
        buttons.move(Controls.GEAR.x, Controls.GEAR.y);
        check(buttons.highlight(Controls.GEAR) > hover && buttons.release(Controls.GEAR.x, Controls.GEAR.y)
            && actions[0] == 1 && buttons.highlight(Controls.GEAR) == hover, "dragging back restores press and activates once on release");
        buttons.press(Controls.GEAR.x, Controls.GEAR.y);
        buttons.clearLayout();
        check(buttons.release(Controls.GEAR.x, Controls.GEAR.y) && actions[0] == 1
            && !buttons.press(Controls.GEAR.x, Controls.GEAR.y), "a button disabled mid-gesture cannot activate");
        check(Controls.isButton(Controls.GEAR.x, Controls.GEAR.y) && Controls.isButton(Controls.HELP.x, Controls.HELP.y),
            "both corner controls exclude battlefield drops");
    }
}
