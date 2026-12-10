package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;

import java.util.LinkedHashMap;
import java.util.Map;

/** Shared pointer capture and visual states for buttons on the active screen. */
final class Buttons {
    static final class Button {
        final int x, y, width, height;

        Button(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        boolean contains(float px, float py) {
            return Math.abs(px - x) <= width / 2f && Math.abs(py - y) <= height / 2f;
        }
    }

    private final Map<Button, Runnable> active = new LinkedHashMap<>();
    private final Color color = new Color();
    private Button captured, hovered;

    void clearLayout() { active.clear(); }
    void add(Button button, Runnable action) { active.put(button, action); }

    void move(float x, float y) {
        hovered = null;
        for (Button button : active.keySet()) {
            if (button.contains(x, y)) hovered = button;
        }
    }

    boolean press(float x, float y) {
        move(x, y);
        captured = hovered;
        return captured != null;
    }

    boolean release(float x, float y) {
        move(x, y);
        Button pressed = captured;
        captured = null;
        if (pressed == null) return false;
        if (pressed == hovered) active.get(pressed).run();
        return true;
    }

    void cancel() { captured = null; hovered = null; }

    float highlight(Button button) {
        if (button != hovered) return 0;
        return captured == null ? .12f : captured == button ? .27f : 0;
    }

    void draw(Art art, Button button, Color edge, float stroke) {
        float highlight = highlight(button);
        if (highlight == 0) {
            art.panel(button.x, button.y, button.width, button.height, edge, stroke);
            return;
        }
        float x = button.x - button.width / 2f, y = button.y - button.height / 2f;
        color.set(Art.INK).lerp(Art.PAPER, highlight);
        art.shapes.filledRectangle(x, y, button.width, button.height, art.tint(color));
        color.set(edge).lerp(Color.WHITE, highlight * 2);
        art.shapes.rectangle(x, y, button.width, button.height, art.tint(color), stroke);
    }
}
