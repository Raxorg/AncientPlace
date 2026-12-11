package com.epicness.ancientplace;

/** A straight gate-to-gate centerline shared by movement, rendering and orders. */
class Road {
    private static final Road[][] ROUTES = routes();
    final Side from, to;
    final float startX, startY, endX, endY, length, forwardX, forwardY;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        startX = from.gateX(to);
        startY = from.gateY(to);
        endX = to.gateX(from);
        endY = to.gateY(from);
        float dx = endX - startX, dy = endY - startY;
        length = (float)Math.sqrt(dx * dx + dy * dy);
        forwardX = dx / length;
        forwardY = dy / length;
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

    float x(float distance) { return distance >= length ? endX : startX + distance * forwardX; }
    float y(float distance) { return distance >= length ? endY : startY + distance * forwardY; }

    float gateX(boolean end, int across) {
        return (end ? endX : startX) + (end ? 1 : -1) * across * forwardY;
    }

    float gateY(boolean end, int across) {
        return (end ? endY : startY) - (end ? 1 : -1) * across * forwardX;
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
        return Math.max(0, Math.min(length, (x - startX) * forwardX + (y - startY) * forwardY));
    }
}
