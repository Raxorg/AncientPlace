package com.epicness.ancientplace;

import static com.epicness.ancientplace.Rules.*;

/** Simple wave orders. Green's all-frog preference is intentional. */
class Opponent {
    final Faction faction;
    private int nextPlay;
    int shopTick, bid;

    Opponent(Faction faction) {
        this.faction = faction;
        if (faction.side == Side.WEST) {
            for (int i = 0; i < faction.bag.size(); i++) faction.bag.set(i, Card.FROG);
        }
    }

    void plan(Match m) {
        if (!faction.alive()) return;
        chooseRoad(m);
        nextPlay = m.ticks + AI_FIRST;
        shopTick = m.ticks + SHOP_MIN + m.random.nextInt(SHOP_MAX - SHOP_MIN + 1);
    }

    int chooseOffer(Shop shop, int ticks) {
        if (ticks < shopTick || !faction.alive()) return -1;
        shopTick += AI_INTERVAL;
        for (int i = 0; i < OFFERS; i++) {
            Card card = shop.stock[i];
            if (shop.buyers[i] != null || !faction.canBuy(card)) continue;
            return i;
        }
        return -1;
    }

    private void chooseRoad(Match m) {
        Side target = null;
        int choices = 0;
        for (Faction rival : m.factions) {
            if (rival != faction && rival.alive() && m.random.nextInt(++choices) == 0) target = rival.side;
        }
        if (target != null) faction.route = faction.lanes[faction.side.sector(target)];
    }

    private void deploy(Match m) {
        if (faction.held == Card.SWORD) {
            Creature target = faction.unarmedStickman();
            faction.place(target.x, target.y);
        } else if (faction.held == Card.TREE && faction.route != null) {
            // Supply this wave's road even after a later direct order changes.
            faction.place(faction.route.x(0), faction.route.y(0));
        } else if (faction.held.building()) {
            Site site = faction.sites[m.random.nextInt(faction.sites.length)];
            faction.place(site.x, site.y);
        } else {
            faction.place(faction.side.x, faction.side.y);
        }
    }

    void placePurchase(Match m) {
        if (faction.takePurchase()) deploy(m);
    }

    void step(Match m) {
        if (!faction.alive()) return;
        if (faction.route == null || !m.at(faction.route.to).alive()) chooseRoad(m);
        if (m.ticks < nextPlay) return;
        nextPlay += AI_INTERVAL;
        placePurchase(m);
        if (faction.side == Side.WEST) {
            for (int i = 0; i < HAND; i++) {
                if (faction.hand[i] != Card.FROG || !faction.take(i)) continue;
                deploy(m);
                return;
            }
        }
        for (int i = 0; i < HAND; i++) {
            if (faction.take(i)) {
                deploy(m);
                break;
            }
        }
    }
}
