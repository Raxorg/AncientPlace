package com.epicness.ancientplace;

import java.util.List;

import static com.epicness.ancientplace.Rules.*;

class Chest {
    static final Road[] SITES = {
        Road.between(Side.SOUTH, Side.WEST), Road.between(Side.SOUTH, Side.EAST),
        Road.between(Side.NORTH, Side.WEST), Road.between(Side.NORTH, Side.EAST)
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

    boolean inside(Creature unit) {
        return unit.distanceSquared(x, y) <= RADIUS * RADIUS;
    }

    boolean covers(Creature unit) {
        if (!unit.onRoad() || !onRoad(unit.road.from, unit.road.to)) return false;
        float needed = unit.road.from == road.from ? distance : unit.road.length - distance;
        return unit.distance >= needed;
    }

    boolean step(List<Creature> units) {
        Faction nearby = null, covering = null;
        contested = false;
        for (Creature c : units) {
            if (inside(c)) {
                if (nearby != null && nearby != c.owner) contested = true;
                nearby = c.owner;
            }
            if (covers(c) && (covering == null || c.owner == claimant)) covering = c.owner;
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
