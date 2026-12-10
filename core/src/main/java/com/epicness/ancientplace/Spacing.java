package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.epicness.ancientplace.Rules.*;

/** Fixed-grid broad phase for ground footprints. Each footprint is indexed by its center. */
final class Spacing {
    private static final int HALF_GRID = (BASE_DISTANCE + BASE_RADIUS + 2 * GRID_CELL) / GRID_CELL + 1;
    private static final int GRID_WIDTH = 2 * HALF_GRID + 1;
    private static final int SEPARATION = 2 * FOOTPRINT;
    private static final float SEPARATION_SQUARED = SEPARATION * SEPARATION;
    private static final float CLEARANCE = .02f;
    private static final float DIAGONAL = .70710677f;
    private final List<List<Creature>> cells = new ArrayList<>(GRID_WIDTH * GRID_WIDTH);
    private final List<Campfire> campfires;
    private Creature contact;
    private Campfire campContact;

    Spacing() {
        this(Collections.emptyList());
    }

    Spacing(List<Campfire> campfires) {
        this.campfires = campfires;
        for (int i = 0; i < GRID_WIDTH * GRID_WIDTH; i++) cells.add(new ArrayList<>());
    }

    void rebuild(Faction[] factions, List<Creature> marching) {
        for (List<Creature> cell : cells) cell.clear();
        for (Faction faction : factions) {
            for (Creature unit : faction.home) if (unit.hp > 0) add(unit);
        }
        for (Creature unit : marching) if (unit.hp > 0) add(unit);
    }

    private int axis(float position) {
        return Math.max(0, Math.min(GRID_WIDTH - 1, (int)Math.floor(position / GRID_CELL) + HALF_GRID));
    }

    private int cell(float x, float y) {
        return axis(y) * GRID_WIDTH + axis(x);
    }

    void add(Creature unit) {
        cells.get(cell(unit.x, unit.y)).add(unit);
    }

    void remove(Creature unit) {
        cells.get(cell(unit.x, unit.y)).remove(unit);
    }

    private void relocate(Creature unit, float x, float y) {
        int from = cell(unit.x, unit.y), to = cell(x, y);
        if (from != to) {
            cells.get(from).remove(unit);
            cells.get(to).add(unit);
        }
        unit.x = x;
        unit.y = y;
    }

    boolean free(Creature unit, float x, float y) {
        for (Campfire campfire : campfires) {
            if (campfire.within(x, y, CAMP_SOLID + FOOTPRINT)) return false;
        }
        int minX = axis(x - SEPARATION), maxX = axis(x + SEPARATION);
        int minY = axis(y - SEPARATION), maxY = axis(y + SEPARATION);
        for (int row = minY; row <= maxY; row++) {
            for (int col = minX; col <= maxX; col++) {
                for (Creature other : cells.get(row * GRID_WIDTH + col)) {
                    if (other != unit && other.hp > 0 && other.distanceSquared(x, y) < SEPARATION_SQUARED) return false;
                }
            }
        }
        return true;
    }

    boolean spawn(Creature unit) {
        float originX = unit.x, originY = unit.y;
        if (free(unit, originX, originY)) return true;
        Side base = unit.owner.side;
        for (int ring = 1; ring <= 3; ring++) {
            float radius = ring * (SEPARATION + 1);
            for (int point = 0; point < ring * 8; point++) {
                double angle = point * (Math.PI / (ring * 4));
                float x = originX + radius * (float)Math.cos(angle);
                float y = originY + radius * (float)Math.sin(angle);
                float dx = x - base.x, dy = y - base.y;
                if (dx * base.forwardX + dy * base.forwardY < 0 || dx * dx + dy * dy > BASE_RADIUS * BASE_RADIUS
                    || !free(unit, x, y)) continue;
                unit.setSpawn(x, y);
                return true;
            }
        }
        return false;
    }

    private static final int[] PASS_SIDES = {1, -1};

    boolean depart(Creature unit, Road road) {
        int slot = gateSlot(unit, road, false);
        if (slot == Integer.MIN_VALUE) return false;
        relocate(unit, road.gateX(false, slot), road.gateY(false, slot));
        unit.enter(road);
        return true;
    }

    int gateSlot(Creature unit, Road road, boolean end) {
        if (free(unit, road.gateX(end, 0), road.gateY(end, 0))) return 0;
        for (int side : PASS_SIDES) {
            int offset = side * (SEPARATION + 1);
            if (free(unit, road.gateX(end, offset), road.gateY(end, offset))) return offset;
        }
        return Integer.MIN_VALUE;
    }

    void move(Creature unit, float dx, float dy, Road lane) {
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        if (length == 0) return;
        float fraction = fraction(unit, dx, dy, lane, length);
        if (lane != null && contact != null) unit.yieldTo(contact, dx, dy);
        if (lane != null && campContact != null) unit.yieldTo(campContact);
        relocate(unit, unit.x + dx * fraction, unit.y + dy * fraction);
        float budget = 1 - fraction;
        if (budget <= 0) return;
        // Try forward-right, then a full right sidestep, then the corresponding left moves.
        // A fixed drive side keeps opposing traffic from making mirrored avoidance decisions.
        for (int side : PASS_SIDES) {
            float rightX = side * dy * budget, rightY = -side * dx * budget;
            if (slide(unit, (dx * budget + rightX) * DIAGONAL, (dy * budget + rightY) * DIAGONAL, lane, length * budget)
                || slide(unit, rightX, rightY, lane, length * budget)) return;
        }
    }

    private boolean slide(Creature unit, float dx, float dy, Road lane, float length) {
        float fraction = fraction(unit, dx, dy, lane, length);
        if (fraction * length <= CLEARANCE) return false;
        relocate(unit, unit.x + fraction * dx, unit.y + fraction * dy);
        return true;
    }

    private float fraction(Creature unit, float dx, float dy, Road lane, float length) {
        contact = null;
        campContact = null;
        float x = unit.x, y = unit.y;
        if (lane != null && lane.distanceSquaredTo(x + dx, y + dy) > LANE_WIDTH * LANE_WIDTH) return 0;
        int minX = axis(Math.min(x, x + dx) - SEPARATION), maxX = axis(Math.max(x, x + dx) + SEPARATION);
        int minY = axis(Math.min(y, y + dy) - SEPARATION), maxY = axis(Math.max(y, y + dy) + SEPARATION);
        float best = 1, lengthSquared = length * length;
        for (int row = minY; row <= maxY; row++) {
            for (int col = minX; col <= maxX; col++) {
                for (Creature other : cells.get(row * GRID_WIDTH + col)) {
                    if (other == unit || other.hp <= 0) continue;
                    float contact = sweep(x - other.x, y - other.y, dx, dy, lengthSquared, SEPARATION);
                    if (contact < best) {
                        best = Math.max(0, contact - CLEARANCE / length);
                        this.contact = other;
                    }
                }
            }
        }
        for (Campfire campfire : campfires) {
            float contact = sweep(x - campfire.x, y - campfire.y, dx, dy, lengthSquared, CAMP_SOLID + FOOTPRINT);
            if (contact < best) {
                best = Math.max(0, contact - CLEARANCE / length);
                this.contact = null;
                campContact = campfire;
            }
        }
        return best;
    }

    private float sweep(float ox, float oy, float dx, float dy, float lengthSquared, float radius) {
        float dot = ox * dx + oy * dy;
        if (dot >= 0) return 1;
        float gap = ox * ox + oy * oy - radius * radius;
        float discriminant = dot * dot - lengthSquared * gap;
        if (discriminant < 0) return 1;
        return (-dot - (float)Math.sqrt(discriminant)) / lengthSquared;
    }
}
