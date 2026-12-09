package com.epicness.ancientplace;

/** Gate-to-gate polyline shared by movement, rendering and road selection. */
class Road {
    private static final float CORNER_APPROACH = 80, BYPASS_OFFSET = 410, BYPASS_HALF = 280;
    final Side from, to;
    final float[] xs, ys, distances;
    final float length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        if (from.destination(1) == to) {
            // Solve sqrt(offset² + run²) - run = extra for each market bend.
            // Extra is the difference between half the perimeter road and the straight middle approach.
            float tangent = Side.SOUTH.gateX(Side.EAST);
            float inset = Side.SOUTH.gateY(Side.EAST) - Side.SOUTH.y;
            float approachLength = (float)Math.sqrt(CORNER_APPROACH * CORNER_APPROACH + inset * inset);
            float extra = Rules.BASE_RADIUS - tangent - CORNER_APPROACH + approachLength;
            float run = (BYPASS_OFFSET * BYPASS_OFFSET - extra * extra) / (2 * extra);
            boolean vertical = from.x == 0;
            int direction = vertical ? from.forwardY : from.forwardX;
            float gate = Rules.BASE_DISTANCE - Rules.BASE_RADIUS;
            float bend = BYPASS_HALF + run;
            float[] across = {0, 0, BYPASS_OFFSET, BYPASS_OFFSET, 0, 0};
            float[] along = {-gate, -bend, -BYPASS_HALF, BYPASS_HALF, bend, gate};
            for (int i = 0; i < along.length; i++) along[i] *= direction;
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
        float nearest = Float.MAX_VALUE;
        for (int i = 1; i < xs.length; i++) {
            float dx = xs[i] - xs[i - 1], dy = ys[i] - ys[i - 1];
            float px = x - xs[i - 1], py = y - ys[i - 1];
            float t = Math.max(0, Math.min(1, (px * dx + py * dy) / (dx * dx + dy * dy)));
            px -= t * dx;
            py -= t * dy;
            nearest = Math.min(nearest, px * px + py * py);
        }
        return nearest;
    }
}
