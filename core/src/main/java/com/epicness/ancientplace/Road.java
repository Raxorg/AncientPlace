package com.epicness.ancientplace;

/** Gate-to-gate polyline shared by movement, rendering and road selection. */
class Road {
    final Side from, to;
    final float[] xs, ys, distances;
    final float length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        if (from.destination(1) == to) {
            // Both middle lanes use the same bypass. Opposing traffic follows it in reverse.
            boolean vertical = from.x == 0;
            int direction = vertical ? from.forwardY : from.forwardX;
            float gate = (Rules.BASE_DISTANCE - Rules.BASE_RADIUS) / Rules.MAP_SCALE;
            float[] across = {0, 120, 215, 269, 269, 215, 120, 0};
            float[] along = {-gate, -325, -240, -128, 128, 240, 325, gate};
            for (int i = 0; i < across.length; i++) {
                across[i] *= Rules.MAP_SCALE;
                along[i] *= Rules.MAP_SCALE * direction;
            }
            xs = vertical ? across : along;
            ys = vertical ? along : across;
        } else {
            xs = new float[]{from.gateX(to), to.gateX(from)};
            ys = new float[]{from.gateY(to), to.gateY(from)};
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
