package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;

class Faction {
    final Side side;
    final List<Card> bag = new ArrayList<>();
    final Card[] hand = new Card[HAND];
    final List<Creature> home = new ArrayList<>();
    final List<Creature> waiting = new ArrayList<>();
    final Combat combat;
    final Site[] sites = new Site[3 * SITES_PER_SECTOR];
    final Road[] lanes = new Road[3];
    Opponent opponent;
    int extraHousing, buildingIncome, built, lastIncome;
    Card held;
    private Shop.Purchase purchase, heldPurchase;
    private int sourceSlot = -1;
    private long deal, sourceDeal;
    Road route;
    int departure, kills, chests;
    int hp = WALL, gold = START_GOLD, incoming;
    private float hitGateX, hitGateY;
    private boolean gateHit, rangedWallHit;

    Faction(Side side, Combat combat, List<Card> startingBag) {
        this.side = side;
        this.combat = combat;
        for (int i = 0; i < lanes.length; i++) lanes[i] = Road.between(side, side.destination(i));
        for (int i = 0; i < sites.length; i++) sites[i] = new Site(side, i);
        for (Card card : startingBag) bag.add(card.forSide(side));
    }

    static List<Card> preset() {
        List<Card> cards = new ArrayList<>(BAG_SIZE);
        cards.addAll(Collections.nCopies(3, Card.BIRD));
        cards.addAll(Collections.nCopies(3, Card.FISH));
        cards.addAll(Collections.nCopies(3, Card.FROG));
        cards.addAll(Collections.nCopies(4, Card.HOUSE));
        cards.addAll(Collections.nCopies(2, Card.TREE));
        cards.addAll(Collections.nCopies(2, Card.STICKMAN));
        Collections.addAll(cards, Card.SWORD, Card.HORSE, Card.CANNON, Card.GOLEM, Card.DRAGON,
            Card.TOWER, Card.WINDMILL, Card.SWORD);
        return cards;
    }

    void draw(Random random) {
        // Shuffle entries, keeping duplicates as distinct bag slots.
        deal++;
        for (int i = 0; i < HAND; i++) hand[i] = drawEntry(random, i);
    }

    Card drawEntry(Random random, int i) {
        Collections.swap(bag, i, i + random.nextInt(bag.size() - i));
        return bag.get(i);
    }

    int capacity() {
        return START_CAP + extraHousing;
    }

    int income() {
        return INCOME + buildingIncome;
    }

    void collectIncome() {
        lastIncome = income();
        gold += lastIncome;
    }

    void hitWall(int damage, float x, float y, boolean ranged) {
        // Anchor the ranged ring to the gate that actually received a projectile.
        if (!gateHit || ranged && !rangedWallHit) {
            hitGateX = x;
            hitGateY = y;
            gateHit = true;
        }
        rangedWallHit |= ranged;
        incoming += damage;
    }

    void wallFeedback() {
        combat.effects.add(alive() ? BattleEffects.Kind.WALL_HIT : BattleEffects.Kind.COLLAPSE,
            gateHit ? hitGateX : side.x, gateHit ? hitGateY : side.y, side, rangedWallHit);
    }

    void clearIncoming() {
        incoming = 0;
        gateHit = rangedWallHit = false;
    }

    int population() {
        int count = home.size() + waiting.size();
        for (Creature unit : combat.marching) {
            if (unit.owner == this) count++;
        }
        return count;
    }

    int readyAttackers() {
        int ready = 0;
        for (Creature unit : home) if (unit.hp > 0 && unit.canFight()) ready++;
        return ready;
    }

    Site openSite(int sector) {
        for (Site site : sites) if (site.sector == sector && site.type == null) return site;
        return null;
    }

    boolean canPlace(Card card) {
        if (!alive() || held != null || card == null || !card.matches(side)) return false;
        if (card.targeted()) return preferredToolTarget(card) != null;
        if (card.battlefieldPlacement()) return true;
        return card.building() ? built < sites.length : population() < capacity();
    }

    boolean canTake(Card card) {
        return canPlace(card) && gold >= card.cost;
    }

    boolean take(int index) {
        Card card = hand[index];
        if (!canLift(card)) return false;
        held = card;
        sourceSlot = index;
        sourceDeal = deal;
        hand[index] = null;
        return true;
    }

    private boolean canLift(Card card) {
        return alive() && held == null && card != null && card.matches(side);
    }

    boolean canTakePurchase() {
        return canPlace(purchased());
    }

    Card purchased() { return purchase == null ? null : purchase.card; }
    boolean placingPurchase() { return heldPurchase != null; }
    Shop.Purchase heldPurchase() { return heldPurchase; }

    boolean ownsPurchase(Shop.Purchase expected) { return expected != null && purchase == expected; }

    Shop.Purchase receivePurchase(Card card) {
        discardPurchase();
        purchase = new Shop.Purchase(card);
        return purchase;
    }

    void discardPurchase() {
        if (purchase != null) purchase.discarded = true;
        if (heldPurchase != null) clearPlacement();
        purchase = null;
    }

    boolean takePurchase() {
        if (!canLift(purchased())) return false;
        held = purchase.card;
        heldPurchase = purchase;
        return true;
    }

    boolean place(float x, float y) {
        return release(x, y, true).legal();
    }

    Placement resolve(float x, float y, boolean battlefield) {
        Placement.Status status = Placement.Status.VALID;
        Site site = null;
        Creature target = null;
        if (!battlefield || !alive() || held == null || !held.matches(side)
            || heldPurchase != null && !ownsPurchase(heldPurchase)) {
            status = Placement.Status.OUTSIDE;
        } else if (held.creature() && !side.creaturePlacementArea(x, y) || held.building() && !side.placementArea(x, y)
            || held.battlefieldPlacement() && !(Math.abs(x) <= BATTLEFIELD_EDGE && Math.abs(y) <= BATTLEFIELD_EDGE)) {
            status = Placement.Status.AREA;
        } else if (!placingPurchase() && gold < held.cost) {
            status = Placement.Status.GOLD;
        } else if (held.targeted()) {
            target = toolTarget(held, x, y);
            if (target == null) status = Placement.Status.TARGET;
        } else if (held.building()) {
            site = nearestOpenSite(x, y);
            if (site == null) status = Placement.Status.SITE;
        } else if (held.creature() && population() >= capacity()) {
            status = Placement.Status.HOUSING;
        }
        return new Placement(status, x, y, site, target);
    }

    Placement release(float x, float y, boolean battlefield) {
        Placement placement = resolve(x, y, battlefield);
        if (!placement.legal()) {
            cancelPlacement();
            return placement;
        }
        if (!placingPurchase()) gold -= held.cost;
        if (placement.target != null) {
            if (held == Card.MUSHROOM) placement.target.mushroom = true;
            else placement.target.equipment = held;
            combat.effects.add(BattleEffects.Kind.EQUIP, placement.target.x, placement.target.y, side);
        } else if (placement.site != null) {
            build(placement.site);
            combat.effects.add(BattleEffects.Kind.PLACE, placement.site.x, placement.site.y, side);
        } else if (held == Card.CAMP) {
            combat.campfires.add(new Campfire(this, placement.x, placement.y));
            combat.effects.add(BattleEffects.Kind.PLACE, placement.x, placement.y, side);
        } else if (held == Card.WHEAT) {
            combat.placeWheat(this, placement.x, placement.y);
        } else {
            Creature unit = combat.spawn(this, held, placement.x, placement.y);
            unit.placementPending = true;
            combat.enter(unit, null);
        }
        if (placingPurchase()) {
            bag.add(heldPurchase.card);
            purchase = null;
        }
        clearPlacement();
        return placement;
    }

    Placement releasePurchase(Shop.Purchase expected, float x, float y, boolean battlefield) {
        if (heldPurchase != expected || !ownsPurchase(expected)) {
            return new Placement(Placement.Status.OUTSIDE, x, y, null, null);
        }
        return release(x, y, battlefield);
    }

    boolean canReturnHeld() {
        return held != null && (ownsPurchase(heldPurchase) || sourceSlot >= 0 && sourceDeal == deal);
    }

    void cancelPlacement() {
        if (held != null && sourceSlot >= 0 && sourceDeal == deal) hand[sourceSlot] = held;
        clearPlacement();
    }

    void clearPlacement() {
        held = null;
        sourceSlot = -1;
        heldPurchase = null;
    }

    boolean canEquip(Card tool, Creature unit) {
        if (!alive() || unit.owner != this || unit.hp <= 0 || unit.removed) return false;
        if (tool == Card.MUSHROOM) return !unit.mushroom;
        return tool == Card.SWORD && unit.equipment == null;
    }

    Creature preferredToolTarget(Card tool) {
        return preferredToolTarget(tool, combat.marching, preferredToolTarget(tool, home, null));
    }

    private Creature preferredToolTarget(Card tool, List<Creature> units, Creature best) {
        for (Creature unit : units) {
            if (!canEquip(tool, unit)) continue;
            if (best == null) {
                best = unit;
                continue;
            }
            boolean stickman = tool == Card.SWORD && unit.type == Card.STICKMAN;
            boolean bestStickman = tool == Card.SWORD && best.type == Card.STICKMAN;
            if (stickman && !bestStickman || stickman == bestStickman && unit.spawnOrder < best.spawnOrder) best = unit;
        }
        return best;
    }

    Creature toolTarget(Card tool, float x, float y) {
        Creature target = nearestToolTarget(tool, home, x, y, null);
        return nearestToolTarget(tool, combat.marching, x, y, target);
    }

    private Creature nearestToolTarget(Card tool, List<Creature> units, float x, float y, Creature target) {
        float best = target == null ? EQUIP_REACH * EQUIP_REACH : target.distanceSquared(x, y);
        for (Creature unit : units) {
            if (!canEquip(tool, unit)) continue;
            float distance = unit.distanceSquared(x, y);
            if (distance > best || distance == best && target != null) continue;
            best = distance;
            target = unit;
        }
        return target;
    }

    private Site nearestOpenSite(float x, float y) {
        int sector = side.sector(x, y);
        Site nearest = null;
        float best = Float.MAX_VALUE;
        for (Site site : sites) {
            if (site.type != null) continue;
            if (nearest != null && nearest.sector == sector && site.sector != sector) continue;
            float dx = site.x - x, dy = site.y - y;
            if (nearest == null || dx * dx + dy * dy < best || site.sector == sector && nearest.sector != sector) {
                best = dx * dx + dy * dy;
                nearest = site;
            }
        }
        return nearest;
    }

    private void build(Site site) {
        site.type = held;
        site.remaining = held.productionPeriod();
        built++;
        buildingIncome += held.incomeBonus();
        if (held.housingBonus() > 0) {
            extraHousing += held.housingBonus();
            releaseReady();
        }
    }

    boolean demolish(Site site) {
        if (!alive() || held != null || site == null || site.type == null) return false;
        for (Site owned : sites) {
            if (owned != site) continue;
            buildingIncome -= site.type.incomeBonus();
            extraHousing -= site.type.housingBonus();
            built--;
            site.type = null;
            site.remaining = site.cooldown = 0;
            site.shotTick = -DEFENSE_PULSE_TICKS;
            return true;
        }
        return false;
    }

    Site buildingAt(float x, float y) {
        Site nearest = null;
        float best = 39 * 39;
        for (Site site : sites) {
            float dx = x - site.x, dy = y - site.y;
            float distance = dx * dx + dy * dy;
            if (site.type != null && distance < best) {
                best = distance;
                nearest = site;
            }
        }
        return nearest;
    }

    void produce() {
        for (Site b : sites) {
            if (b.produces() && b.remaining > 0) b.remaining--;
        }
        releaseReady();
    }

    int waitingRecruits() {
        int count = 0;
        for (Site b : sites) {
            if (b.produces() && b.remaining == 0) count++;
        }
        return count;
    }

    private void releaseReady() {
        // One housing check for the entire batch, including recruits held at zero.
        if (population() >= capacity()) return;
        for (Site b : sites) {
            if (!b.produces() || b.remaining > 0) continue;
            b.remaining = b.type.productionPeriod();
            send(b.type.recruit(), b.x, b.y, lanes[b.sector]);
        }
    }

    void recruit(Random random) {
        // Castle production ignores both housing and direct deployment orders.
        releaseReady();
        for (int lane : CASTLE_LANES) {
            send(RECRUITS[random.nextInt(RECRUITS.length)], side.x, side.y, lanes[lane]);
        }
    }

    private void send(Card card, float x, float y, Road lane) {
        combat.enter(combat.spawn(this, card, x, y), lane);
    }

    boolean alive() {
        return hp > 0;
    }

    int score() {
        return hp * HP_POINTS + kills * KILL_POINTS + chestPoints();
    }

    int chestPoints() {
        return chests * CHEST_POINTS;
    }
}
