package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

import static com.epicness.ancientplace.Art.*;

/** The same controls and audio settings are available in setup and during the match. */
final class Controls {
    enum Action { NONE, CODEX, RESUME }
    private static final Color SHADE = new Color(0, 0, 0, .76f);
    private static final int HELP_X = 1233, HELP_Y = 39, HELP_W = 54, HELP_H = 46;
    private static final int RESUME_Y = 130;
    private static final int CODEX_X = 527, RESUME_X = 753;
    private static final int BAR_X = 646, BAR_W = 274, MUTE_X = 897;
    private final Art art;
    private final GameAudio audio;

    Controls(Art art, GameAudio audio) {
        this.art = art;
        this.audio = audio;
    }

    boolean isButton(float x, float y) {
        return inside(x, y, HELP_X, HELP_Y, HELP_W, HELP_H);
    }

    void drawButton() {
        art.panel(HELP_X, HELP_Y, HELP_W, HELP_H, GOLD);
        art.heading("?", HELP_X, HELP_Y, PAPER, 1.6f);
    }

    Action click(float x, float y) {
        for (GameAudio.Channel channel : GameAudio.Channel.values()) {
            int row = row(channel);
            if (inside(x, y, BAR_X, row, BAR_W, 34)) {
                int percent = MathUtils.round(100 * (x - BAR_X + BAR_W / 2f) / BAR_W);
                audio.changeVolume(channel, percent);
            } else if (inside(x, y, MUTE_X, row, 108, 34)) {
                audio.toggleMute(channel);
            }
        }
        if (inside(x, y, CODEX_X, RESUME_Y, 200, 46)) return Action.CODEX;
        return inside(x, y, RESUME_X, RESUME_Y, 200, 46) ? Action.RESUME : Action.NONE;
    }

    void draw(CodexView codex) {
        art.shapes.filledRectangle(0, 0, 1280, 720, SHADE);
        art.panel(640, 358, 744, 558, GOLD);
        art.heading("CONTROLS", 640, 591, GOLD, 2);
        control("Pan", "WASD / Arrow keys / Right drag", 539);
        control("Zoom", "Q / E / Mouse wheel", 505);
        control("Overview", "Space", 471);
        control("Place cards", "Drag from the hand or purchase slot", 437);
        control("Give orders", "Click a road, or click Hold", 403);
        control("Buy a card", "Click a market offer", 369);
        control("Pause", "? or Esc", 335);
        art.heading("AUDIO", 640, 284, GOLD, 1.25f);
        for (GameAudio.Channel channel : GameAudio.Channel.values()) drawChannel(channel);
        codex.drawButton(CODEX_X, RESUME_Y, 200);
        art.panel(RESUME_X, RESUME_Y, 200, 46, GOLD);
        art.heading("RESUME", RESUME_X, RESUME_Y, PAPER, 1.3f);
    }

    private void control(String action, String input, int y) {
        art.heading(action, 400, y, PAPER, 1.1f);
        art.label(input, 733, y, PAPER, 1.12f);
    }

    private void drawChannel(GameAudio.Channel channel) {
        int y = row(channel);
        int value = audio.volume(channel);
        boolean muted = audio.muted(channel);
        Color color = muted ? MUTED : GOLD;
        art.label(channel.label, 395, y, PAPER, 1.15f);
        art.panel(BAR_X, y, BAR_W, 34, color, 1);
        if (value > 0) {
            art.shapes.filledRectangle(BAR_X - BAR_W / 2f + 2, y - 14, (BAR_W - 4) * value / 100f, 28, color);
        }
        art.panel(BAR_X, y, 62, 24, color, 1);
        art.label(value + "%", BAR_X, y, PAPER, 1);
        art.panel(MUTE_X, y, 108, 34, color, 1);
        art.label(muted ? "Unmute" : "Mute", MUTE_X, y, PAPER, 1);
    }

    private static int row(GameAudio.Channel channel) {
        return 242 - 48 * channel.ordinal();
    }

    private static boolean inside(float x, float y, int centerX, int centerY, int width, int height) {
        return Math.abs(x - centerX) <= width / 2f && Math.abs(y - centerY) <= height / 2f;
    }
}
