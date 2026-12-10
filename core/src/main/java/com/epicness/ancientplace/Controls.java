package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.epicness.ancientplace.Buttons.Button;

import static com.epicness.ancientplace.Art.*;

/** The same controls and audio settings are available in setup and during the match. */
final class Controls {
    enum Panel { SETTINGS, CONTROLS }
    private static final Color SHADE = new Color(0, 0, 0, .76f);
    private static final int RESUME_Y = 130;
    private static final int CODEX_X = 527, RESUME_X = 753;
    private static final int BAR_X = 646, BAR_W = 274, MUTE_X = 897;
    static final Button GEAR = new Button(1169, 39, 54, 46);
    static final Button HELP = new Button(1233, 39, 54, 46);
    private static final Button SETTINGS_TAB = new Button(523, 551, 200, 42);
    private static final Button CONTROLS_TAB = new Button(757, 551, 200, 42);
    private static final Button CODEX = new Button(CODEX_X, RESUME_Y, 200, 46);
    private static final Button RESUME = new Button(RESUME_X, RESUME_Y, 200, 46);
    private static final GameAudio.Channel[] CHANNELS = GameAudio.Channel.values();
    private static final Button[] MUTE = new Button[CHANNELS.length];
    static {
        for (GameAudio.Channel channel : CHANNELS) MUTE[channel.ordinal()] = new Button(MUTE_X, row(channel), 108, 34);
    }
    private final Art art;
    private final GameAudio audio;
    private Panel panel = Panel.SETTINGS;
    private GameAudio.Channel sliding;

    Controls(Art art, GameAudio audio) {
        this.art = art;
        this.audio = audio;
    }

    static boolean isButton(float x, float y) {
        return GEAR.contains(x, y) || HELP.contains(x, y);
    }

    void drawButtons(Buttons buttons) {
        buttons.draw(art, GEAR, GOLD, 2);
        art.fittedIcon(art.settingsGear, GEAR.x, GEAR.y, 25, PAPER);
        buttons.draw(art, HELP, GOLD, 2);
        art.heading("?", HELP.x, HELP.y, PAPER, 1.6f);
    }

    void layoutButtons(Buttons buttons, Runnable codex, Runnable resume) {
        buttons.add(SETTINGS_TAB, () -> open(Panel.SETTINGS));
        buttons.add(CONTROLS_TAB, () -> open(Panel.CONTROLS));
        if (panel == Panel.SETTINGS) {
            for (GameAudio.Channel channel : CHANNELS) buttons.add(MUTE[channel.ordinal()], () -> audio.toggleMute(channel));
        }
        buttons.add(CODEX, codex);
        buttons.add(RESUME, resume);
    }

    void beginSlider(float x, float y) {
        if (panel != Panel.SETTINGS) return;
        for (GameAudio.Channel channel : CHANNELS) {
            if (!inside(x, y, BAR_X, row(channel), BAR_W, 34)) continue;
            sliding = channel;
            dragSlider(x);
            return;
        }
    }

    void dragSlider(float x) {
        if (sliding == null) return;
        int percent = MathUtils.clamp(MathUtils.round(100 * (x - BAR_X + BAR_W / 2f) / BAR_W), 0, 100);
        audio.changeVolume(sliding, percent);
    }

    void endSlider() { sliding = null; }

    void open(Panel panel) {
        this.panel = panel;
        endSlider();
    }

    void draw(CodexView codex, Buttons buttons) {
        art.shapes.filledRectangle(0, 0, 1280, 720, SHADE);
        art.panel(640, 358, 744, 558, GOLD);
        art.heading("PAUSED", 640, 604, GOLD, 1.8f);
        tab("Settings", SETTINGS_TAB, Panel.SETTINGS, buttons);
        tab("Controls", CONTROLS_TAB, Panel.CONTROLS, buttons);
        if (panel == Panel.SETTINGS) {
            art.heading("AUDIO", 640, 454, GOLD, 1.3f);
            for (GameAudio.Channel channel : CHANNELS) drawChannel(channel, buttons);
        } else {
            control("Pan", "WASD / Arrow keys / Right drag", 489);
            control("Zoom", "Q / E / Mouse wheel", 453);
            control("Overview", "Space", 417);
            control("Place cards", "Drag and release on a valid target", 381);
            control("Give orders", "Click a road or Hold", 345);
            control("Buy a card", "Click a market offer", 309);
            control("Demolish", "Select your building, then click Demolish", 273);
            control("Pause", "Cog for Settings / ? for Controls / Esc", 237);
        }
        codex.drawButton(CODEX, buttons);
        buttons.draw(art, RESUME, GOLD, 2);
        art.heading("RESUME", RESUME_X, RESUME_Y, PAPER, 1.3f);
    }

    private void tab(String name, Button button, Panel tab, Buttons buttons) {
        Color edge = tab == panel ? GOLD : MUTED;
        buttons.draw(art, button, edge, 2);
        art.heading(name, button.x, button.y, tab == panel ? PAPER : MUTED, 1.25f);
    }

    private void control(String action, String input, int y) {
        art.heading(action, 400, y, PAPER, 1.1f);
        art.label(input, 733, y, PAPER, 1.12f);
    }

    private void drawChannel(GameAudio.Channel channel, Buttons buttons) {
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
        buttons.draw(art, MUTE[channel.ordinal()], color, 1);
        art.label(muted ? "Unmute" : "Mute", MUTE_X, y, PAPER, 1);
    }

    private static int row(GameAudio.Channel channel) {
        return 393 - 58 * channel.ordinal();
    }

    private static boolean inside(float x, float y, int centerX, int centerY, int width, int height) {
        return Math.abs(x - centerX) <= width / 2f && Math.abs(y - centerY) <= height / 2f;
    }
}
