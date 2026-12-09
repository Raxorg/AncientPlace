package com.epicness.ancientplace;

/** Gate-to-gate polyline shared by movement, rendering and road selection. */
class Road {
    private static final float CORNER_APPROACH = 80, STRAIGHT_CENTER = 260;
    private static final Road[][] ROUTES = routes();
    final Side from, to;
    final float[] xs, ys, distances;
    final float length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        if (from.destination(1) == to) {
            // Each approach has two equal legs. Add the perimeter's extra length outside the central crossing.
            float tangent = Side.SOUTH.gateX(Side.EAST);
            float inset = Side.SOUTH.gateY(Side.EAST) - Side.SOUTH.y;
            float approachLength = (float)Math.sqrt(CORNER_APPROACH * CORNER_APPROACH + inset * inset);
            float extra = Rules.BASE_RADIUS - tangent - CORNER_APPROACH + approachLength;
            boolean vertical = from.x == 0;
            int direction = vertical ? from.forwardY : from.forwardX;
            float gate = Rules.BASE_DISTANCE - Rules.BASE_RADIUS;
            float run = (gate - STRAIGHT_CENTER) / 2;
            float leg = run + extra / 2;
            float offset = (float)Math.sqrt(leg * leg - run * run);
            float bend = STRAIGHT_CENTER + run;
            float[] across = {0, offset, 0, 0, -offset, 0};
            float[] along = {-gate, -bend, -STRAIGHT_CENTER, STRAIGHT_CENTER, bend, gate};
            for (int i = 0; i < along.length; i++) {
                along[i] *= direction;
                across[i] *= vertical ? direction : -direction;
            }
            xs = vertical ? across : along;
            ys = vertical ? along : across;
        } else {
            float fromX = from.gateX(to), fromY = from.gateY(to);
            float toX = to.gateX(from), toY = to.gateY(from);
            int cornerX = from.x + to.x, cornerY = from.y + to.y;
            boolean fromVertical = from.x == 0;
            xs = new float[]{fromX, fromVertical ? fromX + CORNER_APPROACH * Integer.signum(cornerX) : cornerX,
                cornerX, fromVertical ? cornerX : toX + CORNER_APPROACH * Integer.signum(cornerX), toX};
            ys = new float[]{fromY, fromVertical ? cornerY : fromY + CORNER_APPROACH * Integer.signum(cornerY),
                cornerY, fromVertical ? toY + CORNER_APPROACH * Integer.signum(cornerY) : cornerY, toY};
        }
        distances = new float[xs.length];
        for (int i = 1; i < xs.length; i++) {
            float dx = xs[i] - xs[i - 1], dy = ys[i] - ys[i - 1];
            distances[i] = distances[i - 1] + (float)Math.sqrt(dx * dx + dy * dy);
        }
        length = distances[distances.length - 1];
    }

    static Road between(Side from, Side to) {
        return ROUTES[from.ordinal()][to.ordinal()];
    }

    private static Road[][] routes() {
        Road[][] roads = new Road[Side.ALL.length][Side.ALL.length];
        for (Side from : Side.ALL) {
            for (Side to : Side.ALL) {
                if (from != to) roads[from.ordinal()][to.ordinal()] = new Road(from, to);
            }
        }
        return roads;
    }

    float x(float distance) {
        return sample(xs, distance);
    }

    float y(float distance) {
        return sample(ys, distance);
    }

    private float sample(float[] points, float distance) {
        for (int i = 1; i < distances.length; i++) {
            if (distance > distances[i]) continue;
            float fraction = (distance - distances[i - 1]) / (distances[i] - distances[i - 1]);
            return points[i - 1] + fraction * (points[i] - points[i - 1]);
        }
        return points[points.length - 1];
    }

    boolean contains(float x, float y) {
        return distanceSquaredTo(x, y) <= Rules.ROAD_HALF * Rules.ROAD_HALF;
    }

    float distanceSquaredTo(float x, float y) {
        float along = project(x, y);
        float dx = x - x(along), dy = y - y(along);
        return dx * dx + dy * dy;
    }

    float project(float x, float y) {
        float nearest = Float.MAX_VALUE;
        float along = 0;
        for (int i = 1; i < xs.length; i++) {
            float dx = xs[i] - xs[i - 1], dy = ys[i] - ys[i - 1];
            float px = x - xs[i - 1], py = y - ys[i - 1];
            float t = Math.max(0, Math.min(1, (px * dx + py * dy) / (dx * dx + dy * dy)));
            px -= t * dx;
            py -= t * dy;
            float distance = px * px + py * py;
            if (distance < nearest) {
                nearest = distance;
                along = distances[i - 1] + (distances[i] - distances[i - 1]) * t;
            }
        }
        return along;
    }
}
