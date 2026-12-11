package com.epicness.ancientplace;

/** A gate-to-gate centerline shared by movement, rendering and orders. */
class Road {
    private static final Road[][] ROUTES = routes();
    final Side from, to;
    final float startX, startY, cornerX, cornerY, endX, endY, firstLength, length;
    private final float firstX, firstY, lastX, lastY;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        startX = from.gateX(to);
        startY = from.gateY(to);
        endX = to.gateX(from);
        endY = to.gateY(from);
        boolean perimeter = from.destination(1) != to;
        cornerX = perimeter ? from.x + to.x : endX;
        cornerY = perimeter ? from.y + to.y : endY;
        float dx = cornerX - startX, dy = cornerY - startY;
        firstLength = Math.abs(dx) + Math.abs(dy);
        firstX = dx / firstLength;
        firstY = dy / firstLength;
        float lastLength = Math.abs(endX - cornerX) + Math.abs(endY - cornerY);
        length = firstLength + lastLength;
        lastX = perimeter ? (endX - cornerX) / lastLength : firstX;
        lastY = perimeter ? (endY - cornerY) / lastLength : firstY;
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

    boolean perimeter() { return firstLength < length; }

    float x(float distance) {
        return distance < firstLength ? startX + distance * firstX : cornerX + (Math.min(distance, length) - firstLength) * lastX;
    }

    float y(float distance) {
        return distance < firstLength ? startY + distance * firstY : cornerY + (Math.min(distance, length) - firstLength) * lastY;
    }

    float forwardX(float distance) { return distance < firstLength ? firstX : lastX; }
    float forwardY(float distance) { return distance < firstLength ? firstY : lastY; }

    float gateX(boolean end, int across) {
        return end ? endX + across * lastY : startX - across * firstY;
    }

    float gateY(boolean end, int across) {
        return end ? endY - across * lastX : startY + across * firstX;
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
        float first = Math.max(0, Math.min(firstLength, (x - startX) * firstX + (y - startY) * firstY));
        if (!perimeter()) return first;
        float second = Math.max(firstLength, Math.min(length, firstLength + (x - cornerX) * lastX + (y - cornerY) * lastY));
        return deviation(x, y, first) <= deviation(x, y, second) ? first : second;
    }

    private float deviation(float x, float y, float along) {
        float dx = x - x(along), dy = y - y(along);
        return dx * dx + dy * dy;
    }
}
