package com.epicness.ancientplace;

/** One direction of a straight road, measured from gate to gate. */
class Road {
    final Side from, to;
    final float dx, dy, startX, startY, length;

    Road(Side from, Side to) {
        this.from = from;
        this.to = to;
        float x = to.x - from.x, y = to.y - from.y;
        float distance = (float)Math.sqrt(x * x + y * y);
        dx = x / distance;
        dy = y / distance;
        float offset = from.gateDistance(to);
        startX = from.x + dx * offset;
        startY = from.y + dy * offset;
        length = distance - offset - to.gateDistance(from);
    }

    float x(float distance) {
        return startX + dx * distance;
    }

    float y(float distance) {
        return startY + dy * distance;
    }

    boolean contains(float x, float y) {
        float along = (x - startX) * dx + (y - startY) * dy;
        float across = (x - startX) * dy - (y - startY) * dx;
        return along >= 0 && along <= length && Math.abs(across) <= 23;
    }
}
