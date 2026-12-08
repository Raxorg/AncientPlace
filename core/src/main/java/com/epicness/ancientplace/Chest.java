package com.epicness.ancientplace;

import java.util.List;

import static com.epicness.ancientplace.Rules.*;

class Chest {
    static final Road[] SITES = {
        new Road(Side.SOUTH, Side.WEST), new Road(Side.SOUTH, Side.EAST),
        new Road(Side.NORTH, Side.WEST), new Road(Side.NORTH, Side.EAST)
    };
    final Road road;
    final float distance, x, y;
    Faction claimant;
    int progress;
    boolean contested;

    Chest(Road road) {
        this.road = road;
        distance = road.length / 2;
        x = road.x(distance);
        y = road.y(distance);
    }

    boolean onRoad(Side a, Side b) {
        return (road.from == a && road.to == b) || (road.from == b && road.to == a);
    }

    boolean step(List<Creature> units) {
        Faction nearby = null, covering = null;
        contested = false;
        for (Creature c : units) {
            float dx = x - c.x, dy = y - c.y;
            if (dx * dx + dy * dy <= RADIUS * RADIUS) {
                if (nearby != null && nearby != c.owner) contested = true;
                nearby = c.owner;
            }
            if (!onRoad(c.road.from, c.road.to)) continue;
            float needed = c.road.from == road.from ? distance : road.length - distance;
            if (c.distance >= needed && (covering == null || c.owner == claimant)) covering = c.owner;
        }
        if (contested) return false;
        // A takeover must drain the old bar before the rival can advance.
        if (claimant != null && covering != claimant) {
            progress = Math.max(0, progress - DECAY);
            if (progress == 0) claimant = null;
        } else if (covering != null) {
            claimant = covering;
            if (++progress == CAPTURE) {
                claimant.gold += PAYOUT;
                claimant.chests++;
                return true;
            }
        }
        return false;
    }
}
