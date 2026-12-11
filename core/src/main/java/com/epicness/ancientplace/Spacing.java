package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.List;

import static com.epicness.ancientplace.Rules.*;

/** Fixed-grid broad phase for ground footprints. Each footprint is indexed by its center. */
final class Spacing {
    private static final int HALF_GRID = (BASE_DISTANCE + BASE_RADIUS + 2 * GRID_CELL) / GRID_CELL + 1;
    private static final int GRID_WIDTH = 2 * HALF_GRID + 1;
    private static final float CLEARANCE = .02f;
    private static final float DIAGONAL = .70710677f;
    private final List<List<Creature>> cells = new ArrayList<>(GRID_WIDTH * GRID_WIDTH);
    private Creature contact;

    Spacing() {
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
        int search = unit.type.footprint() + CAVALRY_FOOTPRINT;
        int minX = axis(x - search), maxX = axis(x + search);
        int minY = axis(y - search), maxY = axis(y + search);
        for (int row = minY; row <= maxY; row++) {
            for (int col = minX; col <= maxX; col++) {
                for (Creature other : cells.get(row * GRID_WIDTH + col)) {
                    if (other == unit || other.hp <= 0) continue;
                    int separation = unit.separation(other);
                    if (other.distanceSquared(x, y) < separation * separation) return false;
                }
            }
        }
        return true;
    }

    boolean spawn(Creature unit) {
        float originX = unit.x, originY = unit.y;
        Side base = unit.owner.side;
        if (base.creaturePlacementArea(originX, originY) && free(unit, originX, originY)) return true;
        for (int ring = 1; ring <= 3; ring++) {
            float radius = ring * (2 * unit.type.footprint() + 1);
            for (int point = 0; point < ring * 8; point++) {
                double angle = point * (Math.PI / (ring * 4));
                float x = originX + radius * (float)Math.cos(angle);
                float y = originY + radius * (float)Math.sin(angle);
                if (!base.creaturePlacementArea(x, y) || !free(unit, x, y)) continue;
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
        unit.marchToGate(road);
        return true;
    }

    int gateSlot(Creature unit, Road road, boolean end) {
        if (free(unit, road.gateX(end, 0), road.gateY(end, 0))) return 0;
        for (int side : PASS_SIDES) {
            int offset = side * (unit.type.footprint() + CAVALRY_FOOTPRINT + 1);
            if (free(unit, road.gateX(end, offset), road.gateY(end, offset))) return offset;
        }
        return Integer.MIN_VALUE;
    }

    void move(Creature unit, float dx, float dy, Road lane) {
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        if (length == 0) return;
        float fraction = fraction(unit, dx, dy, lane, length);
        Creature blocker = contact;
        if (lane != null && blocker != null) unit.yieldTo(blocker);
        relocate(unit, unit.x + dx * fraction, unit.y + dy * fraction);
        float budget = 1 - fraction;
        if (budget <= 0) return;
        if (blocker != null) {
            // Follow the edge of the blocking footprint even on a diagonal approach.
            float ox = blocker.x - unit.x, oy = blocker.y - unit.y;
            float tangent = budget * length / Math.max(.01f, (float)Math.sqrt(ox * ox + oy * oy));
            int side = oy * dx - ox * dy >= 0 ? 1 : -1;
            if (slide(unit, side * oy * tangent, -side * ox * tangent, lane, length * budget)
                || slide(unit, -side * oy * tangent, side * ox * tangent, lane, length * budget)) return;
        }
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
        float x = unit.x, y = unit.y;
        int search = unit.type.footprint() + CAVALRY_FOOTPRINT;
        int minX = axis(Math.min(x, x + dx) - search), maxX = axis(Math.max(x, x + dx) + search);
        int minY = axis(Math.min(y, y + dy) - search), maxY = axis(Math.max(y, y + dy) + search);
        float best = 1, lengthSquared = length * length;
        if (lane != null && lane.distanceSquaredTo(x + dx, y + dy) > LANE_WIDTH * LANE_WIDTH) {
            float low = 0, high = 1;
            for (int i = 0; i < 8; i++) {
                float mid = (low + high) / 2;
                if (lane.distanceSquaredTo(x + dx * mid, y + dy * mid) <= LANE_WIDTH * LANE_WIDTH) low = mid;
                else high = mid;
            }
            best = low;
        }
        for (int row = minY; row <= maxY; row++) {
            for (int col = minX; col <= maxX; col++) {
                for (Creature other : cells.get(row * GRID_WIDTH + col)) {
                    if (other == unit || other.hp <= 0) continue;
                    float contact = sweep(x - other.x, y - other.y, dx, dy, lengthSquared, unit.separation(other));
                    if (contact < best) {
                        best = Math.max(0, contact - CLEARANCE / length);
                        this.contact = other;
                    }
                }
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
