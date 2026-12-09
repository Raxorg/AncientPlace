package com.epicness.ancientplace;

/** Gate-to-gate polyline shared by movement, rendering and road selection. */
class Road {
    private static final float CORNER_APPROACH = 80, STRAIGHT_CENTER = 260;
    private static final int ROUND_STEPS = 6;
    private static final float[][] MIDDLE = middle();
    private static final Road[][] ROUTES = routes();
    final Side from, to;
    final float[] xs, ys, distances;
    final float length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        if (from.destination(1) == to) {
            boolean vertical = from.x == 0;
            int direction = vertical ? from.forwardY : from.forwardX;
            float[] across = new float[MIDDLE[0].length], along = new float[across.length];
            for (int i = 0; i < along.length; i++) {
                along[i] = MIDDLE[1][i] * direction;
                across[i] = MIDDLE[0][i] * (vertical ? direction : -direction);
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

    private static float[][] middle() {
        float tangent = Side.SOUTH.gateX(Side.EAST);
        float inset = Side.SOUTH.gateY(Side.EAST) - Side.SOUTH.y;
        float target = Rules.BASE_DISTANCE - tangent - CORNER_APPROACH + length(CORNER_APPROACH, inset);
        float[][] points = new float[2][2 * (1 + 2 * (ROUND_STEPS + 1))];
        float low = 0, high = Rules.BASE_RADIUS;
        for (int iteration = 0; iteration < 24; iteration++) {
            float offset = (low + high) / 2;
            float gate = Rules.BASE_DISTANCE - Rules.BASE_RADIUS;
            float bend = (gate + STRAIGHT_CENTER) / 2;
            points[1][0] = -gate;
            round(points, 1, 0, -gate, offset, -bend, 0, -STRAIGHT_CENTER);
            round(points, ROUND_STEPS + 2, offset, -bend, 0, -STRAIGHT_CENTER, 0, STRAIGHT_CENTER);
            int half = points[0].length / 2;
            float measured = -points[1][half - 1];
            for (int i = 1; i < half; i++) {
                measured += length(points[0][i] - points[0][i - 1], points[1][i] - points[1][i - 1]);
            }
            if (measured < target) low = offset;
            else high = offset;
            for (int i = 0; i < half; i++) {
                points[0][points[0].length - 1 - i] = -points[0][i];
                points[1][points[1].length - 1 - i] = -points[1][i];
            }
        }
        return points;
    }

    private static void round(float[][] points, int index, float ax, float ay, float bx, float by, float cx, float cy) {
        float start = 58 / length(ax - bx, ay - by), end = 58 / length(cx - bx, cy - by);
        for (int i = 0; i <= ROUND_STEPS; i++) {
            float t = i / (float)ROUND_STEPS;
            float lead = (1 - t) * (1 - t) * start, tail = t * t * end;
            points[0][index + i] = bx + lead * (ax - bx) + tail * (cx - bx);
            points[1][index + i] = by + lead * (ay - by) + tail * (cy - by);
        }
    }

    private static float length(float dx, float dy) {
        return (float)Math.sqrt(dx * dx + dy * dy);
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

    float gateX(boolean end, int across) {
        float gate = end ? length : 0;
        float inside = end ? length - 1 : 1;
        return x(gate) + across * (end ? y(gate) - y(inside) : y(inside) - y(gate));
    }

    float gateY(boolean end, int across) {
        float gate = end ? length : 0;
        float inside = end ? length - 1 : 1;
        return y(gate) - across * (end ? x(gate) - x(inside) : x(inside) - x(gate));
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

    float steeringDistance(float along) {
        // Look ahead on the current segment, so a marcher at lane width rounds each bend into the next segment.
        for (int i = 1; i < distances.length; i++) {
            if (along < distances[i] - .05f) return Math.min(distances[i], along + Rules.LANE_WIDTH);
        }
        return length;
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
