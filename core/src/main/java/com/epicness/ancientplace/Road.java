package com.epicness.ancientplace;

/** Gate-to-gate polyline shared by movement, rendering and road selection. */
class Road {
    final Side from, to;
    final float[] xs, ys, distances;
    final float length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        // Mirror only the direction of travel. Rivals must meet on the same path.
        if (from.x == to.x) {
            int s = from.y > 0 ? 1 : -1;
            int gate = from.y - s * Side.HALF_HEIGHT;
            xs = new float[]{0, 0, 202, 269, 269, 202, 0, 0};
            ys = new float[]{gate, s*440, s*242, s*128, -s*128, -s*242, -s*440, -gate};
        } else if (from.y == to.y) {
            int s = from.x > 0 ? 1 : -1;
            int gate = from.x - s * Side.HALF_WIDTH;
            xs = new float[]{gate, s*640, s*398, s*286, -s*286, -s*398, -s*640, -gate};
            ys = new float[]{0, 0, 258, 310, 310, 258, 0, 0};
        } else {
            float dx = to.x - from.x, dy = to.y - from.y;
            float scale = 1 / Math.max(Math.abs(dx) / Side.HALF_WIDTH, Math.abs(dy) / Side.HALF_HEIGHT);
            xs = new float[]{from.x + dx * scale, to.x - dx * scale};
            ys = new float[]{from.y + dy * scale, to.y - dy * scale};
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
        for (int i = 1; i < xs.length; i++) {
            float dx = xs[i] - xs[i - 1], dy = ys[i] - ys[i - 1];
            float px = x - xs[i - 1], py = y - ys[i - 1];
            float t = Math.max(0, Math.min(1, (px * dx + py * dy) / (dx * dx + dy * dy)));
            px -= t * dx;
            py -= t * dy;
            if (px * px + py * py <= Rules.ROAD_HALF * Rules.ROAD_HALF) return true;
        }
        return false;
    }
}
