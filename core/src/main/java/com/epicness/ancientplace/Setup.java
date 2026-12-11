package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.epicness.ancientplace.Buttons.Button;

import java.util.List;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.BAG_SIZE;

class Setup {
    private static final Side[] COMPASS = {Side.NORTH, Side.EAST, Side.SOUTH, Side.WEST};
    private static final int FACTION_Y = 510, FIRST_CARD_Y = 337, CARD_ROW_STEP = 152, CARDS_PER_ROW = 8;
    private static final int FACTION_WIDTH = 224, FACTION_HEIGHT = 92;
    private static final int CARD_WIDTH = 136, CARD_HEIGHT = 140, CARD_STEP = 146;
    private static final int COUNT_Y = 54, COUNT_OFFSET = 30, COUNT_WIDTH = 25, COUNT_HEIGHT = 21;
    private static final int ACTION_Y = 56, ACTION_HEIGHT = 46;
    private static final int CLEAR_X = 445, PRESET_X = 640, START_X = 835, ACTION_WIDTH = 180;
    private static final int HUE_X = 1047, HUE_Y = 626, HUE_WIDTH = 222, DEFAULT_X = 1199;
    private static final Button CLEAR = new Button(CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    private static final Button PRESET = new Button(PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    private static final Button START = new Button(START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    private static final Button RESET_HUE = new Button(DEFAULT_X, HUE_Y, 66, 30);
    private static final Button RESET_PROGRESS = new Button(164, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    private static final Button[] FACTIONS = new Button[COMPASS.length];
    private static final Button[] LESS = new Button[2 * CARDS_PER_ROW], MORE = new Button[LESS.length];
    static {
        for (int i = 0; i < FACTIONS.length; i++) {
            FACTIONS[i] = new Button(factionX(i), FACTION_Y, FACTION_WIDTH, FACTION_HEIGHT);
        }
        for (int i = 0; i < LESS.length; i++) {
            LESS[i] = new Button(cardX(i) - COUNT_OFFSET, cardY(i) - COUNT_Y, COUNT_WIDTH, COUNT_HEIGHT);
            MORE[i] = new Button(cardX(i) + COUNT_OFFSET, cardY(i) - COUNT_Y, COUNT_WIDTH, COUNT_HEIGHT);
        }
    }
    private final Art art;
    private final HueProfile profile;
    final HueGesture hue;
    private final Color swatch = new Color();
    private final StartingBag bag = new StartingBag();
    private int openedSlots;

    Setup(Art art, HueProfile profile) {
        this.art = art;
        this.profile = profile;
        hue = new HueGesture(profile);
    }

    Side side() { return bag.side(); }

    List<Card> startingCards() {
        return hue.active() ? null : bag.forMatch(profile.unlocked());
    }

    boolean beginHue(float x, float y) {
        return hit(x, y, HUE_X, HUE_Y, HUE_WIDTH, 30) && hue.begin(hueFraction(x));
    }

    static float hueFraction(float x) {
        return (x - HUE_X + HUE_WIDTH / 2f) / HUE_WIDTH;
    }

    void layoutButtons(Buttons buttons, Runnable start) {
        if (hue.active()) return;
        if (profile.unlocked()) {
            buttons.add(RESET_HUE, () -> profile.select(HueProfile.DEFAULT));
            buttons.add(RESET_PROGRESS, () -> {
                profile.resetProgress();
                openedSlots = bag.removeLockedCards();
            });
        }
        for (int i = 0; i < COMPASS.length; i++) {
            Side faction = COMPASS[i];
            if (side() != faction) buttons.add(FACTIONS[i], () -> {
                openedSlots = bag.choose(faction);
            });
        }
        for (int i = 0; i < bag.choiceCount(); i++) {
            Card card = bag.choice(i);
            if (bag.count(card) > 0) buttons.add(LESS[i], () -> {
                bag.remove(card);
                openedSlots = 0;
            });
            if (!locked(card) && bag.size() < BAG_SIZE) buttons.add(MORE[i], () -> {
                bag.add(card, profile.unlocked());
                openedSlots = 0;
            });
        }
        if (bag.size() > 0) buttons.add(CLEAR, () -> {
            bag.clear();
            openedSlots = 0;
        });
        buttons.add(PRESET, () -> {
            bag.preset(profile.unlocked());
            openedSlots = 0;
        });
        if (bag.valid(profile.unlocked())) buttons.add(START, start);
    }

    void draw(float cursorX, float cursorY, Buttons buttons) {
        Side side = side();
        boolean complete = bag.valid(profile.unlocked());
        art.playerHue(side, hue.hue());
        art.shapes.filledRectangle(0, 0, 1280, 720, INK);
        art.heading(AncientPlaceGame.TITLE, 640, 644, PAPER, 3.7f);
        drawHue(buttons);
        art.heading("CHOOSE YOUR FACTION", 640, 580, GOLD, 1.25f);
        for (int i = 0; i < COMPASS.length; i++) {
            Side faction = COMPASS[i];
            int x = factionX(i);
            Color color = art.factionColor(faction);
            buttons.draw(art, FACTIONS[i], faction == side ? color : MUTED,
                faction == side ? 3 : 1);
            art.icon(art.castle, x - 65, FACTION_Y, 55, color);
            art.heading(faction.name(), x + 30, FACTION_Y + (faction == side ? 9 : 0), color, 1.35f);
            if (faction == side) art.label("YOU", x + 30, FACTION_Y - 16, PAPER, .9f);
        }
        art.heading("STARTING BAG   " + bag.size() + " / " + BAG_SIZE, 640, 433, complete ? PAPER : GOLD, 1.35f);
        Card tooltip = null;
        for (int i = 0; i < bag.choiceCount(); i++) {
            Card card = bag.choice(i);
            int x = cardX(i), y = cardY(i);
            boolean locked = locked(card);
            boolean hovered = CardFrame.contains(cursorX - x, cursorY - y, CARD_WIDTH, CARD_HEIGHT);
            drawCard(card, i, x, y, locked, hovered, buttons);
            if (hovered) tooltip = card;
        }
        if (openedSlots > 0) {
            art.label(openedSlots == 1 ? "1 bag slot opened" : openedSlots + " bag slots opened", 640, 97, GOLD, 1.07f);
        }
        button("CLEAR BAG", CLEAR, bag.size() == 0 ? MUTED : PAPER, buttons);
        button("BALANCED PRESET", PRESET, PAPER, buttons);
        button("START  /  Enter", START, complete ? art.factionColor(side) : MUTED, buttons);
        button("RESET PROGRESS", RESET_PROGRESS, profile.unlocked() ? PAPER : MUTED, buttons);
        if (tooltip != null) {
            float x = MathUtils.clamp(cursorX, 129, 1151);
            art.panel(x, cursorY + 29, 254, 30, GOLD, 1);
            art.label(locked(tooltip) ? "Complete a match to unlock" : tooltip.role, x, cursorY + 29, PAPER, 1);
        }
    }

    private void drawHue(Buttons buttons) {
        if (!profile.unlocked()) {
            art.heading("FACTION HUE", 1085, 657, MUTED, 1);
            art.label("Complete a match to unlock", 1085, 632, PAPER, .97f);
            return;
        }
        Side side = side();
        Color tint = art.factionColor(side);
        art.heading("FACTION HUE", HUE_X, 657, tint, 1);
        float left = HUE_X - HUE_WIDTH / 2f;
        int segments = HUE_WIDTH / 3;
        for (int i = 0; i < segments; i++) {
            art.shapes.filledRectangle(left + 3 * i, HUE_Y - 9, 3, 18, art.hueColor(side, i * 360 / segments, swatch));
        }
        float selected = hue.hue() == HueProfile.DEFAULT ? art.defaultHue(side) : hue.hue();
        float x = left + HUE_WIDTH * selected / 360;
        art.shapes.filledRectangle(x - 2, HUE_Y - 14, 4, 28, PAPER);
        button("Reset", RESET_HUE, tint, buttons);
    }

    private boolean locked(Card card) { return card.requiresCompletion && !profile.unlocked(); }

    private void drawCard(Card card, int index, int x, int y, boolean locked, boolean hovered, Buttons buttons) {
        int count = bag.count(card);
        Color tint = locked ? MUTED : art.factionColor(side());
        Color text = locked ? MUTED : PAPER;
        art.cardFrame(x, y, CARD_WIDTH, CARD_HEIGHT, hovered && !locked ? PAPER : count == 0 ? MUTED : tint, 1.5f);
        art.price(card.cost, x, y + CARD_HEIGHT / 2 - CardFrame.PRICE_INSET, locked ? MUTED : GOLD, 1);
        art.cardIcon(card, x, y + 10, 58, tint);
        art.heading(card.title(), x, y - 31, text, 1);
        if (locked) art.fittedIcon(art.lock, x + 44, y + 54, 17, MUTED);
        art.label("" + count, x, y - COUNT_Y, text, 1.05f);
        button("-", LESS[index], count == 0 ? MUTED : text, buttons);
        button("+", MORE[index], bag.size() == BAG_SIZE || locked ? MUTED : text, buttons);
    }

    private void button(String label, Button button, Color color, Buttons buttons) {
        buttons.draw(art, button, color, 1);
        art.label(label, button.x, button.y, color, 1.1f);
    }

    private static int factionX(int index) {
        return 271 + index * 246;
    }

    private static int cardX(int index) {
        return 640 + (2 * (index % CARDS_PER_ROW) - CARDS_PER_ROW + 1) * CARD_STEP / 2;
    }

    private static int cardY(int index) {
        return FIRST_CARD_Y - index / CARDS_PER_ROW * CARD_ROW_STEP;
    }

    private static boolean hit(float x, float y, int centerX, int centerY, int width, int height) {
        return Math.abs(x - centerX) <= width / 2f && Math.abs(y - centerY) <= height / 2f;
    }
}
