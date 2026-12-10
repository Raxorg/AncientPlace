package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.epicness.ancientplace.Rules.*;

/** Direct orders and purchases use the same preferences as plays from the hand. */
final class Opponent {
    enum Style {
        RAIDER("Raider"), BUILDER("Builder"), OPPORTUNIST("Opportunist");

        final String label;

        Style(String label) {
            this.label = label;
        }
    }

    private enum Goal { PRESSURE, EXPOSED, CHEST }

    final Faction faction;
    final Style style;
    private final List<Creature> wave = new ArrayList<>();
    private int nextPlay, lastSwitch = -OPPORTUNIST_SWITCH;
    private Goal goal = Goal.PRESSURE;
    private Chest targetChest;
    int shopTick, bid;

    Opponent(Faction faction, Style style) {
        this.faction = faction;
        this.style = style;
        faction.opponent = this;
        if (faction.side == Side.WEST) {
            faction.bag.clear();
            faction.bag.addAll(Collections.nCopies(20, Card.FROG));
            faction.bag.addAll(Collections.nCopies(3, Card.HOUSE));
            faction.bag.addAll(Collections.nCopies(2, Card.WINDMILL));
        }
    }

    void plan(Match match) {
        if (!faction.alive()) return;
        order(match, true);
        nextPlay = match.ticks + AI_FIRST;
        shopTick = match.ticks + SHOP_MIN + match.random.nextInt(SHOP_MAX - SHOP_MIN + 1);
    }

    int chooseOffer(Match match) {
        if (match.ticks < shopTick || !faction.alive()) return -1;
        shopTick += AI_INTERVAL;
        int best = 0, offer = -1, room = room();
        for (int i = 0; i < OFFERS; i++) {
            Card card = match.shop.stock[i];
            if (match.shop.state(faction, i) != Shop.OfferState.AVAILABLE || !faction.canPlace(card)) continue;
            int score = rank(match, card, room);
            if (score > best) {
                best = score;
                offer = i;
            }
        }
        return offer;
    }

    void step(Match match) {
        if (!faction.alive() || match.ticks < nextPlay) return;
        nextPlay += AI_INTERVAL;
        order(match, false);
        placePurchase(match);
        int best = 0, slot = -1, room = room();
        for (int i = 0; i < HAND; i++) {
            Card card = faction.hand[i];
            if (!faction.canTake(card)) continue;
            int score = rank(match, card, room);
            if (score > best) {
                best = score;
                slot = i;
            }
        }
        if (slot >= 0 && faction.take(slot)) deploy(match);
        if (style == Style.BUILDER) orderBuilder(match, false);
    }

    private int room() {
        return faction.capacity() - faction.population();
    }

    private int rank(Match match, Card card, int room) {
        boolean troop = attacker(card);
        int tier;
        switch (style) {
            case RAIDER:
                tier = troop ? 10 : raiderSupport(match, card, room);
                break;
            case BUILDER:
                tier = troop ? 1 : investment(match, card, room);
                break;
            default:
                tier = troop ? (goal == Goal.PRESSURE ? 1 : 13) : investment(match, card, room);
                break;
        }
        if (tier == 0) return 0;
        int frogBonus = faction.side == Side.WEST && card == Card.FROG ? 20 : 0;
        return tier * 100 + frogBonus - card.cost;
    }

    private int raiderSupport(Match match, Card card, int room) {
        if (card.housingBonus() > 0 && room <= 1) return 8;
        if (card == Card.SWORD) return 7;
        if (card == Card.STICKMAN && has(Card.SWORD)) return 6;
        // Keep saving for pressure unless this buys the first income upgrade with a reset left to pay it.
        return card.incomeBonus() > 0 && faction.buildingIncome == 0 && match.ticks < LIMIT - CYCLE ? 1 : 0;
    }

    private int investment(Match match, Card card, int room) {
        if (card.housingBonus() > 0) return room <= 1 ? (faction.waitingRecruits() > 0 ? 12 : 11) : 4;
        if (card.producer()) return room > 0 && productionSite(match) != null ? 10 : 0;
        if (card.incomeBonus() > 0) return 8;
        if (card.defenseDamage() > 0) return 5;
        switch (card) {
            case PICKAXE:
                Creature target = faction.preferredToolTarget(card);
                return target != null && target.type == Card.STICKMAN ? 9 : 0;
            case SWORD: return 7;
            case STICKMAN: return has(Card.SWORD) || faction.mine.available() && has(Card.PICKAXE) ? 6 : 0;
            default: return 0;
        }
    }

    private boolean has(Card card) {
        for (Card held : faction.hand) if (held == card) return true;
        return false;
    }

    private static boolean attacker(Card card) {
        return !card.building() && !card.tool() && card != Card.STICKMAN;
    }

    private void order(Match match, boolean atCycle) {
        switch (style) {
            case RAIDER:
                if (atCycle || !living(match, faction.route)) faction.route = leastDefended(match, false, false);
                break;
            case BUILDER:
                orderBuilder(match, atCycle && match.ticks > 0);
                break;
            default:
                orderOpportunist(match);
                break;
        }
    }

    private void orderBuilder(Match match, boolean reset) {
        if (!wave.isEmpty()) {
            if (!living(match, faction.route)) faction.route = leastDefended(match, false, false);
            return;
        }
        int ready = faction.readyAttackers();
        if (ready == 0 || ready < BUILDER_WAVE && room() > 0 && !reset) return;
        faction.route = leastDefended(match, false, false);
        if (faction.route == null) return;
        for (Creature unit : faction.home) {
            if (unit.hp > 0 && unit.canFight()) wave.add(unit);
        }
    }

    boolean canDispatch(Creature unit) {
        return style != Style.BUILDER || wave.contains(unit);
    }

    void departed(Creature unit) {
        if (style == Style.BUILDER && wave.remove(unit) && wave.isEmpty()) faction.route = null;
    }

    void clearCasualties() {
        if (!wave.isEmpty() && wave.removeIf(unit -> unit.hp <= 0) && wave.isEmpty()) faction.route = null;
    }

    private void orderOpportunist(Match match) {
        Road current = faction.route;
        boolean living = living(match, current);
        int ready = faction.readyAttackers() + (hasPlayableAttacker() ? 1 : 0);
        Chest chest = bestChest(match, ready);
        Road next;
        Goal nextGoal;
        if (chest != null) {
            next = chestLane(chest);
            nextGoal = Goal.CHEST;
        } else {
            next = leastDefended(match, true, false);
            if (next != null && defenders(match, next, true) <= EXPOSED_DEFENDERS) nextGoal = Goal.EXPOSED;
            else {
                next = living ? current : next;
                nextGoal = Goal.PRESSURE;
            }
        }
        if (living && next != current) {
            boolean stillValid = goal == Goal.CHEST
                ? match.chests.contains(targetChest) && chestMargin(match, targetChest, ready) >= 0
                : goal == Goal.PRESSURE || defenders(match, current, true) <= EXPOSED_DEFENDERS;
            if (match.ticks - lastSwitch < OPPORTUNIST_SWITCH) {
                if (!stillValid) {
                    goal = defenders(match, current, true) <= EXPOSED_DEFENDERS ? Goal.EXPOSED : Goal.PRESSURE;
                    targetChest = null;
                }
                return;
            }
            if (stillValid && nextGoal.ordinal() <= goal.ordinal()) return;
        }
        if (current != next) lastSwitch = match.ticks;
        faction.route = next;
        goal = nextGoal;
        targetChest = chest;
    }

    private boolean hasPlayableAttacker() {
        for (Card card : faction.hand) if (faction.canTake(card) && attacker(card)) return true;
        return false;
    }

    private Chest bestChest(Match match, int ready) {
        Chest best = null;
        int bestMargin = -1;
        for (Chest chest : match.chests) {
            if (!living(match, chestLane(chest))) continue;
            int margin = chestMargin(match, chest, ready);
            if (margin < 0) continue;
            if (margin > bestMargin || margin == bestMargin && hostileProgress(chest) < hostileProgress(best)) {
                best = chest;
                bestMargin = margin;
            }
        }
        return best;
    }

    private int hostileProgress(Chest chest) {
        return chest.claimant == null || chest.claimant == faction ? 0 : chest.progress;
    }

    private int chestMargin(Match match, Chest chest, int ready) {
        int incoming = 0, nearby = 0, rivals = 0;
        for (Creature unit : match.combat.marching) {
            if (unit.hp <= 0) continue;
            if (unit.owner != faction) {
                if (chest.inside(unit)) rivals++;
            } else {
                if (chest.covers(unit)) return -1;
                if (!unit.offRoad && chest.onRoad(unit.road.from, unit.road.to)) incoming++;
                else if (chest.inside(unit)) nearby++;
            }
        }
        return ready + incoming == 0 ? -1 : ready + incoming + nearby - rivals;
    }

    private Road chestLane(Chest chest) {
        if (chest.road.from == faction.side) return Road.between(faction.side, chest.road.to);
        if (chest.road.to == faction.side) return Road.between(faction.side, chest.road.from);
        return null;
    }

    private static boolean living(Match match, Road road) {
        return road != null && match.at(road.to).alive();
    }

    private Road leastDefended(Match match, boolean local, boolean needsSite) {
        Road best = null;
        int least = Integer.MAX_VALUE, wall = Integer.MAX_VALUE;
        for (Road lane : faction.lanes) {
            if (!living(match, lane) || needsSite && faction.openSite(faction.side.sector(lane.to)) == null) continue;
            int defense = defenders(match, lane, local), hp = match.at(lane.to).hp;
            if (defense < least || defense == least && (hp < wall || hp == wall && lane == faction.route)) {
                best = lane;
                least = defense;
                wall = hp;
            }
        }
        return best;
    }

    private int defenders(Match match, Road lane, boolean local) {
        Faction rival = match.at(lane.to);
        int sector = rival.side.sector(faction.side), count = 0;
        for (Creature unit : rival.home) {
            if (unit.hp > 0 && unit.canFight() && (!local || rival.side.sector(unit.x, unit.y) == sector)) count++;
        }
        for (Site site : rival.sites) if (site.defenseDamage() > 0 && site.sector == sector) count++;
        if (local) {
            float gateX = rival.side.gateX(faction.side), gateY = rival.side.gateY(faction.side);
            for (Creature unit : match.combat.marching) {
                if (unit.owner == rival && unit.hp > 0 && unit.distanceSquared(gateX, gateY) <= DETECTION * DETECTION) count++;
            }
        }
        return count;
    }

    private Site productionSite(Match match) {
        if (living(match, faction.route)) {
            Site site = faction.openSite(faction.side.sector(faction.route.to));
            if (site != null) return site;
        }
        Road supply = leastDefended(match, false, true);
        return supply == null ? null : faction.openSite(faction.side.sector(supply.to));
    }

    private Site towerSite(Match match) {
        Site best = null;
        int pressure = -1;
        for (int sector = 0; sector < faction.lanes.length; sector++) {
            Site site = faction.openSite(sector);
            if (site == null) continue;
            int incoming = 0;
            for (Creature unit : match.combat.marching) {
                if (unit.owner == faction || unit.hp <= 0) continue;
                int adjacent = faction.side.wallSector(unit.x, unit.y);
                if (adjacent >= 0 ? adjacent == sector
                    : unit.road.to == faction.side && unit.road.from == faction.lanes[sector].to) incoming++;
            }
            if (incoming > pressure) {
                best = site;
                pressure = incoming;
            }
        }
        return best;
    }

    private void deploy(Match match) {
        Card card = faction.held;
        if (card.tool()) {
            Creature target = faction.preferredToolTarget(card);
            if (target == null) faction.cancelPlacement();
            else faction.place(target.x, target.y);
        } else if (card.building()) {
            Site site = card.producer() ? productionSite(match) : card.defenseDamage() > 0 ? towerSite(match) : null;
            if (site == null) faction.place(faction.side.x, faction.side.y);
            else faction.place(site.x, site.y);
        } else {
            faction.place(faction.side.x, faction.side.y);
        }
    }

    void placePurchase(Match match) {
        if (faction.takePurchase()) deploy(match);
    }
}
