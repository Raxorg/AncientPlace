package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

/** Focused fixed-tick fixtures for spacing, feedback, and first-match completion. */
final class Milestone9Checks {
    public static void main(String[] args) {
        blockedSpawn();
        crossingAndPassing();
        siegeQueue();
        chestWidth();
        builderQueue();
        frogTravel();
        resolvedFeedback();
        huePersistence();
        System.out.println("Milestone 9 checks passed: spawn queues, crossings, passing, siege, chests, Builder waves, frogs, hit events and hues");
    }

    private static Match fixture() {
        Match match = new Match(new Random(39), false);
        match.started = true;
        return match;
    }

    private static void check(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }

    private static Creature marcher(Match match, Side owner, Road road, Card card, float along, float lateral) {
        Creature unit = new Creature(match.at(owner), card, owner.x, owner.y);
        unit.enter(road);
        unit.distance = along;
        float angleFrom = Math.min(along, road.length - 1);
        float dx = road.x(angleFrom + 1) - road.x(angleFrom), dy = road.y(angleFrom + 1) - road.y(angleFrom);
        unit.x = road.x(along) + lateral * dy;
        unit.y = road.y(along) - lateral * dx;
        match.combat.marching.add(unit);
        return unit;
    }

    private static void separated(Match match) {
        List<Creature> units = new ArrayList<>(match.combat.marching);
        for (Faction faction : match.factions) units.addAll(faction.home);
        for (int i = 0; i < units.size(); i++) {
            for (int j = i + 1; j < units.size(); j++) {
                Creature a = units.get(i), b = units.get(j);
                int separation = a.separation(b);
                check(a.distanceSquared(b.x, b.y) >= separation * separation - .06f, "live footprints must stay separate");
            }
        }
    }

    private static void blockedSpawn() {
        Match match = fixture();
        Faction player = match.player;
        player.extraHousing = 100 * HOUSE_CAP;
        while (player.waiting.isEmpty() && player.home.size() < 100) {
            match.combat.enter(match.combat.spawn(player, Card.STICKMAN, SOUTH.x, SOUTH.y), null);
        }
        check(player.waiting.size() == 1, "saturated drop area delays admission");
        int population = player.population(), bagSize = player.bag.size(), gold = player.gold;
        player.receivePurchase(Card.FISH);
        check(player.takePurchase() && player.place(SOUTH.x, SOUTH.y), "blocked prepaid placement commits");
        check(player.purchased() == null && player.waiting.size() == 2 && player.bag.size() == bagSize
            && player.population() == population + 1 && player.gold == gold, "pending card consumes slot and occupies housing once");
        player.recruit(new Random(8));
        check(player.waiting.size() == 2 + CASTLE_LANES.length &&
            player.population() == population + 1 + CASTLE_LANES.length, "all free recruits retain reservations");
        for (int i = 0; i < 3; i++) match.step();
        check(player.waiting.size() == 2 + CASTLE_LANES.length && match.combat.marching.isEmpty(), "crowding keeps entries queued");
        for (Creature blocker : player.home) blocker.hp = 0;
        match.step();
        check(player.waiting.isEmpty() && player.home.size() == 2 && match.combat.marching.size() == CASTLE_LANES.length,
            "all committed entries drain");
        for (int i = 0; i < CASTLE_LANES.length; i++) {
            check(match.combat.marching.get(i).road == player.lanes[CASTLE_LANES[i]], "queued recruits keep fixed lanes");
        }
        for (int i = 0; i < 30; i++) {
            match.step();
            separated(match);
        }
        check(player.population() == 2 + CASTLE_LANES.length && player.bag.size() == bagSize && player.gold == gold,
            "draining never duplicates a recruitment, card, or payment");
    }

    private static void crossingAndPassing() {
        Match fight = fixture();
        for (Side side : ALL) {
            Road road = Road.between(side, side.destination(1));
            marcher(fight, side, road, Card.HORSE, road.length / 2 - 84, 0);
            marcher(fight, side, road, Card.HORSE, road.length / 2 - 121, 0);
        }
        for (int i = 0; i < 420; i++) {
            fight.step();
            separated(fight);
        }
        int kills = 0;
        for (Faction faction : fight.factions) kills += faction.kills;
        check(kills > 0 && fight.combat.marching.stream().noneMatch(unit -> unit.distanceSquared(0, 0) < 140 * 140),
            "four opposing groups close to attack without permanently jamming the crossing");

        Match pass = fixture();
        Road lane = pass.player.lanes[1];
        float center = lane.length / 2;
        Creature golem = marcher(pass, SOUTH, lane, Card.GOLEM, center, 0);
        Creature rider = marcher(pass, SOUTH, lane, Card.HORSE, center - 36, 0);
        for (int i = 0; i < 125; i++) {
            pass.step();
            separated(pass);
            check(rider.onRoad(), "an ally passing within lane width remains on its road");
        }
        check(rider.distance > golem.distance + FOOTPRINT, "fast rider passes a slower ally where the road is wide");

        Match merge = fixture();
        Road northbound = Road.between(SOUTH, NORTH);
        Road southbound = Road.between(NORTH, SOUTH);
        for (int i = 0; i < 4; i++) {
            marcher(merge, WEST, northbound, Card.BIRD, northbound.length / 2 - i * 33, 0);
        }
        Creature returning = marcher(merge, WEST, southbound, Card.BIRD, southbound.length / 2 - 48, 75);
        returning.offRoad = true;
        returning.rejoinRoad = southbound;
        returning.rejoinDistance = returning.distance;
        for (int i = 0; i < 180; i++) {
            merge.step();
            separated(merge);
        }
        check(returning.onRoad() && returning.y < -140
                && merge.combat.marching.stream().filter(unit -> unit != returning).allMatch(unit -> unit.y > 140),
            "a returning ally merges and clears a column marching the opposite way");

        Match perimeter = fixture();
        Road corner = Road.between(SOUTH, WEST);
        for (int i = 0; i < 3; i++) {
            marcher(perimeter, SOUTH, corner, Card.STAG, corner.firstLength - 40 - i * 37, 0);
        }
        for (int i = 0; i < 60; i++) {
            perimeter.step();
            separated(perimeter);
        }
        check(perimeter.combat.marching.stream().allMatch(unit -> unit.onRoad() && unit.distance > corner.firstLength + 50),
            "a column rounds a square corner and continues along the next straight leg");
    }

    private static void siegeQueue() {
        Match match = fixture();
        Road lane = match.player.lanes[1];
        Creature[] front = new Creature[3];
        for (int i = 0; i < front.length; i++) {
            front[i] = marcher(match, SOUTH, lane, Card.GOLEM, lane.length, (i - 1) * 33);
            front[i].cooldown = 300;
        }
        Creature rear = marcher(match, SOUTH, lane, Card.DRAGON, lane.length - 43, 0);
        for (int i = 0; i < 50; i++) {
            match.step();
            separated(match);
        }
        check(!rear.atWall(NORTH) && match.at(NORTH).hp == WALL, "siege queue cannot hit from behind the gate line");
        front[1].hp = 0;
        for (int i = 0; i < 120 && match.at(NORTH).hp == WALL; i++) {
            match.step();
            separated(match);
        }
        check(rear.atWall(NORTH) && match.at(NORTH).hp == WALL - Card.DRAGON.damage, "released siege queue reaches the gate and hits once");
    }

    private static void chestWidth() {
        Match match = fixture();
        Chest chest = new Chest(Chest.SITES[0]);
        Creature wing = marcher(match, SOUTH, chest.road, Card.BIRD, chest.distance + 112, 32);
        match.step();
        check(wing.onRoad() && chest.covers(wing) && !chest.inside(wing), "a wide runner covers a chest past its corner from outside the circle");
        wing.offRoad = true;
        wing.x = chest.x + 60;
        wing.y = chest.y + 45;
        Creature rival = marcher(match, WEST, Road.between(WEST, SOUTH), Card.FISH,
            chest.road.length - chest.distance + 12, 0);
        check(chest.inside(wing) && !chest.covers(wing) && chest.covers(rival), "off-road pursuit can contest but loses route coverage");
        chest.step(match.combat.marching);
        check(chest.contested && chest.progress == 0, "contest uses physical positions");
    }

    private static void builderQueue() {
        Match match = fixture();
        Faction builder = match.at(NORTH);
        Opponent style = new Opponent(builder, Opponent.Style.BUILDER);
        List<Creature> wave = new ArrayList<>();
        for (int i = 0; i < BUILDER_WAVE; i++) {
            Creature unit = match.combat.spawn(builder, Card.FISH, NORTH.x + i * 32, NORTH.y);
            match.combat.enter(unit, null);
            wave.add(unit);
        }
        style.plan(match);
        Road route = builder.route;
        check(route != null, "Builder releases the three ready units");
        List<Creature> blockers = new ArrayList<>();
        for (int offset = -27; offset <= 27; offset += 27) {
            Creature post = new Creature(builder, Card.STICKMAN, route.gateX(false, offset), route.gateY(false, offset));
            post.setSpawn(route.gateX(false, offset), route.gateY(false, offset));
            builder.home.add(post);
            blockers.add(post);
        }
        Creature late = match.combat.spawn(builder, Card.FISH, NORTH.x - 40, NORTH.y);
        match.combat.enter(late, null);
        for (int i = 0; i < DISPATCH; i++) match.step();
        check(builder.route == route && match.combat.marching.isEmpty() && builder.home.containsAll(wave),
            "blocked gate delays the wave without marking a departure");
        for (Creature blocker : blockers) blocker.hp = 0;
        for (int i = 0; i < 4 * DISPATCH; i++) {
            match.step();
            separated(match);
        }
        check(builder.route == null && builder.home.size() == 1 && builder.home.get(0) == late
            && match.combat.marching.equals(wave), "exactly the three released attackers depart once before Hold resumes");
    }

    private static void frogTravel() {
        check(HOP_CYCLE == 24 && HOP_TICKS == 14, "14 moving ticks and ten grounded ticks");
        Match match = fixture();
        Road lane = match.player.lanes[1];
        Creature frog = marcher(match, SOUTH, lane, Card.FROG, lane.length / 2 - 100, 0);
        float start = frog.distance;
        for (int i = 0; i < HOP_CYCLE; i++) {
            match.step();
            check((frog.moved > 0) == (i < HOP_TICKS), "frog simulation hops then pauses");
        }
        check(Math.abs(frog.distance - start - 32.64f) < .003f && Card.FROG.speed == 40.8f,
            "a complete unobstructed hop-and-pause cycle preserves average travel");
    }

    private static void resolvedFeedback() {
        Match match = fixture();
        Road northbound = match.player.lanes[1], southbound = Road.between(NORTH, SOUTH);
        marcher(match, SOUTH, northbound, Card.CANNON, northbound.length / 2 - 14, 0);
        Creature north = marcher(match, NORTH, southbound, Card.FROG, southbound.length / 2 - 14, 0);
        Feedback events = new Feedback();
        match.events = events;
        float x = north.x, y = north.y, along = north.distance;
        match.step();
        check(events.hits == 0 && events.shots == 1 && events.deaths.isEmpty(), "windup and launch precede both impacts");
        for (int i = 0; i < 4 && events.hits < 2; i++) match.step();
        check(events.hits == 2 && events.shots == 1 && events.deaths.isEmpty(), "one impact each at tongue extension and shot arrival");
        check(north.x == x && north.y == y && north.distance == along && north.recoilY() != 0, "recoil is presentation only");

        Match melee = fixture();
        Creature south = marcher(melee, SOUTH, northbound, Card.BIRD, northbound.length / 2 - 14, 0);
        north = marcher(melee, NORTH, southbound, Card.BIRD, southbound.length / 2 - 14, 0);
        north.hp = south.hp = 1;
        Feedback lethal = new Feedback();
        melee.events = lethal;
        for (int i = 0; i <= LUNGE_WINDUP; i++) melee.step();
        check(lethal.hits == 2 && lethal.shots == 0 && lethal.deaths.size() == 2
            && lethal.deaths.contains(north) && lethal.deaths.contains(south), "simultaneous lethal hits emit one death per creature");
        check(melee.player.kills == 1 && melee.at(NORTH).kills == 1, "both same-tick attacks keep their kill credit");
    }

    private static final class Feedback implements Match.Events {
        int hits, shots;
        final List<Creature> deaths = new ArrayList<>();
        @Override public void creatureHit(Creature target) { hits++; }
        @Override public void cannonShot(Creature unit) { shots++; }
        @Override public void creatureKilled(Creature unit) { deaths.add(unit); }
    }

    private static void huePersistence() {
        for (int result = 0; result < 4; result++) {
            ProfileStorage storage = new ProfileStorage();
            HueProfile profile = new HueProfile(storage);
            profile.select(75);
            check(!profile.unlocked() && profile.hue() == HueProfile.DEFAULT, "fresh profile locks the picker");
            Match match = fixture();
            match.onComplete = profile::completeMatch;
            if (result == 0) {
                for (Side side : ALL) if (side != SOUTH) match.at(side).hp = 0;
            } else {
                match.ticks = LIMIT - 1;
                if (result == 1) match.player.kills++;
                if (result == 2) match.at(NORTH).kills++;
            }
            match.step();
            Faction winner = result < 2 ? match.player : result == 2 ? match.at(NORTH) : null;
            check(match.finished && match.winner == winner && profile.unlocked(), "both wins, defeat and draw unlock on completion");
            match.step();
            check(storage.unlocks == 1, "result writes unlock only once");
            profile.select(123);
            HueProfile restarted = new HueProfile(storage);
            check(restarted.unlocked() && restarted.hue() == 123, "restart retains the unlocked picker and hue");
            restarted.select(HueProfile.DEFAULT);
            check(new HueProfile(storage).hue() == HueProfile.DEFAULT, "default choice also persists");
        }
    }

    private static final class ProfileStorage implements HueProfile.Storage {
        int unlocks, hue = HueProfile.DEFAULT;
        @Override public boolean unlocked() { return unlocks > 0; }
        @Override public int hue() { return hue; }
        @Override public void saveUnlock() { unlocks++; }
        @Override public void saveHue(int hue) { this.hue = hue; }
        @Override public void clearProgress() { unlocks = 0; hue = HueProfile.DEFAULT; }
    }
}
