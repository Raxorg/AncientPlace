package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import space.earlygrey.shapedrawer.ShapeDrawer;

/** The stall is drawn at world scale around the separate offer row. */
final class MarketStall {
    static final int ROOF_Y = 64;
    static final Color BRASS = Color.valueOf("ffab5b");
    private static final Color COPPER = Color.valueOf("a95734"), LIGHT = Color.valueOf("ffd28a"),
        SHADE = Color.valueOf("20151a"), STRIPE = Color.valueOf("3b241f"), BACK = Color.valueOf("130e13");
    private final Art art;
    private final ShapeDrawer shapes;
    private float x, y;

    MarketStall(Art art) {
        this.art = art;
        this.shapes = art.shapes;
    }

    void draw(MarketLayout layout) {
        x = layout.x;
        y = layout.y;
        block(-294, -188, 588, 205, BACK);
        beam(-307, -201, 614, 15);
        beam(-320, -215, 640, 12);
        line(-274, -194, 274, -194, COPPER, 2);
        for (int side : new int[]{-1, 1}) support(side);
        awning();
        ornament();
    }

    private void support(int side) {
        int post = side * 270;
        beam(post - 13, -187, 26, 216);
        line(post + side * 5, -168, post + side * 5, 11, COPPER, 3);
        beam(post - 23, -185, 46, 12);
        beam(post - 34, -195, 68, 10);
        line(post, 4, side * 244, -34, LIGHT, 4);
        bolt(post, -160); bolt(post, -17); bolt(side * 305, -208);
        gear(side * 280, -116, 14, COPPER);
        line(side * 289, -103, side * 301, -77, BRASS, 3);
    }

    private void awning() {
        for (int i = 0; i < 10; i++) {
            float ridge = -228 + i * 45.6f, edge = -307 + i * 61.4f;
            Color tint = i % 2 == 0 ? SHADE : STRIPE;
            shapes.filledTriangle(x + ridge, y + ROOF_Y, x + edge, y + 22, x + edge + 61.4f, y + 22, tint);
            shapes.filledTriangle(x + ridge, y + ROOF_Y, x + edge + 61.4f, y + 22, x + ridge + 45.6f, y + ROOF_Y, tint);
            line(ridge, ROOF_Y, edge, 22, BRASS, 3);
        }
        line(228, ROOF_Y, 307, 22, BRASS, 4);
        beam(-231, 63, 462, 8);
        beam(-311, 13, 622, 11);
        for (int i = 0; i < 10; i++) {
            float left = -307 + 61.4f * i;
            line(left, 13, left + 10, 4, BRASS, 2.5f);
            line(left + 10, 4, left + 51, 4, BRASS, 2.5f);
            line(left + 51, 4, left + 61.4f, 13, BRASS, 2.5f);
        }
        for (int i = -2; i <= 2; i++) bolt(i * 106, 18);
    }

    private void ornament() {
        beam(-87, 72, 174, 11);
        beam(-59, 83, 118, 10);
        for (int sign : new int[]{-1, 1}) {
            line(sign * 79, 84, sign * 56, 127, COPPER, 6);
            line(sign * 50, 94, sign * 42, 123, LIGHT, 3);
            gear(sign * 72, 116, 16, BRASS);
            gear(sign * 95, 97, 11, COPPER);
        }
        shapes.filledCircle(x, y + 153, 49, SHADE);
        shapes.setColor(BRASS);
        shapes.circle(x, y + 153, 49, 4);
        orbit(0, 153, 23, 47, 0, COPPER);
        orbit(0, 153, 61, 16, .27f, LIGHT);
        orbit(0, 153, 54, 13, -.41f, BRASS);
        line(0, 104, 0, 212, BRASS, 3);
        bolt(0, 153);
        beam(-5, 208, 10, 9);
    }

    private void orbit(float cx, float cy, float rx, float ry, float rotation, Color tint) {
        float cos = MathUtils.cos(rotation), sin = MathUtils.sin(rotation);
        float lastX = cx + rx * cos, lastY = cy + rx * sin;
        for (int i = 1; i <= 40; i++) {
            float a = i * MathUtils.PI2 / 40, u = rx * MathUtils.cos(a), v = ry * MathUtils.sin(a);
            float nextX = cx + u * cos - v * sin, nextY = cy + u * sin + v * cos;
            line(lastX, lastY, nextX, nextY, tint, 2.5f);
            lastX = nextX;
            lastY = nextY;
        }
    }

    private void gear(float cx, float cy, float radius, Color tint) {
        shapes.setColor(tint);
        shapes.circle(x + cx, y + cy, radius, 3);
        for (int i = 0; i < 10; i++) {
            float angle = i * MathUtils.PI2 / 10, dx = MathUtils.cos(angle), dy = MathUtils.sin(angle);
            line(cx + dx * radius, cy + dy * radius, cx + dx * (radius + 4), cy + dy * (radius + 4), tint, 5);
        }
        bolt(cx, cy);
    }

    private void bolt(float cx, float cy) {
        shapes.filledCircle(x + cx, y + cy, 3, LIGHT);
    }

    private void beam(float left, float bottom, float width, float height) {
        block(left, bottom, width, height, SHADE);
        shapes.rectangle(x + left, y + bottom, width, height, BRASS, 2.5f);
    }

    private void block(float left, float bottom, float width, float height, Color tint) {
        shapes.filledRectangle(x + left, y + bottom, width, height, tint);
    }

    private void line(float x1, float y1, float x2, float y2, Color tint, float width) {
        shapes.line(x + x1, y + y1, x + x2, y + y2, tint, width);
    }
}
