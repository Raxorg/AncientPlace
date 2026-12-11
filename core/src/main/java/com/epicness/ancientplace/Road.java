package com.epicness.ancientplace;

/** Gate-to-gate polyline shared by movement, rendering and road selection. */
class Road {
    private static final float CORNER_APPROACH = 80, STRAIGHT_CENTER = 215;
    private static final int CURVE_SAMPLES = 128;
    private static final float[][] MIDDLE = middle();
    private static final Road[][] ROUTES = routes();
    final Side from, to;
    final float[] xs, ys, distances;
    final float length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        if (middleRoute()) {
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
        float gate = Rules.BASE_DISTANCE - Rules.BASE_RADIUS;
        float[][] points = new float[2][2 * CURVE_SAMPLES + 1];
        float low = 0, high = Rules.BASE_RADIUS;
        for (int iteration = 0; iteration < 24; iteration++) {
            float amplitude = (low + high) / 2;
            float measured = 0, lastAcross = 0, lastAlong = 0;
            // Cubed sine keeps slope and curvature at zero where the bend joins the gate and crossing.
            for (int i = 1; i <= CURVE_SAMPLES; i++) {
                float along = gate * i / CURVE_SAMPLES;
                float u = Math.max(0, (along - STRAIGHT_CENTER) / (gate - STRAIGHT_CENTER));
                float wave = (float)Math.sin(Math.PI * u);
                float across = i == CURVE_SAMPLES ? 0 : amplitude * wave * wave * wave;
                int front = CURVE_SAMPLES - i, back = CURVE_SAMPLES + i;
                points[0][front] = across;
                points[1][front] = -along;
                points[0][back] = -across;
                points[1][back] = along;
                measured += length(across - lastAcross, along - lastAlong);
                lastAcross = across;
                lastAlong = along;
            }
            if (measured < target) low = amplitude;
            else high = amplitude;
        }
        return points;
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
        if (distance >= length) return points[points.length - 1];
        int lo = 0, hi = distances.length - 1;
        while (hi - lo > 1) {
            int mid = (lo + hi) / 2;
            if (distance <= distances[mid]) hi = mid;
            else lo = mid;
        }
        float fraction = (distance - distances[lo]) / (distances[hi] - distances[lo]);
        return points[lo] + fraction * (points[hi] - points[lo]);
    }

    boolean contains(float x, float y) {
        return distanceSquaredTo(x, y) <= Rules.ROAD_HALF * Rules.ROAD_HALF;
    }

    float steeringDistance(float along) {
        if (middleRoute()) return Math.min(length, along + Rules.LANE_WIDTH);
        // Look ahead on the current segment, so a marcher at lane width rounds each bend into the next segment.
        for (int i = 1; i < distances.length; i++) {
            if (along < distances[i] - .05f) return Math.min(distances[i], along + Rules.LANE_WIDTH);
        }
        return length;
    }

    private boolean middleRoute() { return from.destination(1) == to; }

    float distanceSquaredTo(float x, float y) {
        float along = project(x, y);
        float dx = x - x(along), dy = y - y(along);
        return dx * dx + dy * dy;
    }

    float project(float x, float y) {
        float nearest = Float.MAX_VALUE;
        float along = 0;
        int first = 1, last = xs.length - 1;
        if (middleRoute()) {
            // A nearby sample gives an upper bound, so distant segments along the main axis can be skipped.
            float gate = Rules.BASE_DISTANCE - Rules.BASE_RADIUS;
            float position = (x * from.forwardX + y * from.forwardY + gate) * CURVE_SAMPLES / gate;
            int sample = Math.max(0, Math.min(last, Math.round(position)));
            float dx = x - xs[sample], dy = y - ys[sample];
            float window = length(dx, dy) * CURVE_SAMPLES / gate;
            first = Math.max(1, (int)Math.floor(position - window));
            last = Math.min(last, (int)Math.ceil(position + window) + 1);
        }
        for (int i = first; i <= last; i++) {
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
