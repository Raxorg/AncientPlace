package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;

import java.util.List;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.BAG_SIZE;

class Setup {
    private static final Side[] COMPASS = {Side.NORTH, Side.EAST, Side.SOUTH, Side.WEST};
    private static final int FACTION_Y = 510, FIRST_CARD_Y = 337, CARD_ROW_STEP = 152, CARDS_PER_ROW = 8;
    private static final int FACTION_WIDTH = 224, FACTION_HEIGHT = 92;
    private static final int CARD_WIDTH = 136, CARD_HEIGHT = 140, CARD_STEP = 146;
    private static final int COUNT_Y = 45, COUNT_OFFSET = 44, COUNT_BUTTON = 34;
    private static final int ACTION_Y = 56, ACTION_HEIGHT = 46;
    private static final int CLEAR_X = 445, PRESET_X = 640, START_X = 835, ACTION_WIDTH = 180;
    private static final int HUE_X = 1047, HUE_Y = 626, HUE_WIDTH = 222, DEFAULT_X = 1199;
    private final Art art;
    private final HueProfile profile;
    final HueGesture hue;
    private final Color swatch = new Color();
    private final StartingBag bag = new StartingBag();
    private int openedSlots;
    private boolean tappedLock;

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

    boolean click(float x, float y) {
        if (hue.active()) return false;
        tappedLock = false;
        if (profile.unlocked() && hit(x, y, DEFAULT_X, HUE_Y, 66, 30)) {
            profile.select(HueProfile.DEFAULT);
            return false;
        }
        for (int i = 0; i < COMPASS.length; i++) {
            if (hit(x, y, factionX(i), FACTION_Y, FACTION_WIDTH, FACTION_HEIGHT) && side() != COMPASS[i]) {
                openedSlots = bag.choose(COMPASS[i]);
                return false;
            }
        }
        for (int i = 0; i < bag.choiceCount(); i++) {
            Card card = bag.choice(i);
            int center = cardX(i);
            int countY = cardY(i) - COUNT_Y;
            if (locked(card) && hit(x, y, center, cardY(i), CARD_WIDTH, CARD_HEIGHT)) {
                tappedLock = true;
                return false;
            }
            if (hit(x, y, center - COUNT_OFFSET, countY, COUNT_BUTTON, COUNT_BUTTON)) {
                bag.remove(card);
                openedSlots = 0;
                return false;
            }
            if (hit(x, y, center + COUNT_OFFSET, countY, COUNT_BUTTON, COUNT_BUTTON)) {
                bag.add(card, profile.unlocked());
                openedSlots = 0;
                return false;
            }
        }
        if (hit(x, y, CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT)) {
            bag.clear();
            openedSlots = 0;
        }
        if (hit(x, y, PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT)) {
            bag.preset();
            openedSlots = 0;
        }
        return hit(x, y, START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    }

    void draw(float cursorX, float cursorY) {
        Side side = side();
        boolean complete = bag.valid(profile.unlocked());
        art.playerHue(side, hue.hue());
        art.shapes.filledRectangle(0, 0, 1280, 720, INK);
        art.heading(AncientPlaceGame.TITLE, 640, 644, PAPER, 3.7f);
        drawHue();
        art.heading("CHOOSE YOUR FACTION", 640, 580, GOLD, 1.25f);
        for (int i = 0; i < COMPASS.length; i++) {
            Side faction = COMPASS[i];
            int x = factionX(i);
            Color color = art.factionColor(faction);
            art.panel(x, FACTION_Y, FACTION_WIDTH, FACTION_HEIGHT, faction == side ? color : MUTED,
                faction == side ? 3 : 1);
            art.icon(art.castle, x - 65, FACTION_Y, 55, color);
            art.heading(faction.name(), x + 30, FACTION_Y + (faction == side ? 9 : 0), color, 1.35f);
            if (faction == side) art.label("YOU", x + 30, FACTION_Y - 16, PAPER, .9f);
        }
        art.heading("STARTING BAG   " + bag.size() + " / " + BAG_SIZE, 640, 433, complete ? PAPER : GOLD, 1.35f);
        boolean showLockHint = tappedLock && !profile.unlocked();
        for (int i = 0; i < bag.choiceCount(); i++) {
            Card card = bag.choice(i);
            int x = cardX(i), y = cardY(i);
            boolean locked = locked(card);
            drawCard(card, x, y, locked);
            showLockHint |= locked && hit(cursorX, cursorY, x, y, CARD_WIDTH, CARD_HEIGHT);
        }
        if (showLockHint) art.label("Complete a match to unlock", 1087, 97, PAPER, 1);
        if (openedSlots > 0) {
            art.label(openedSlots == 1 ? "1 bag slot opened" : openedSlots + " bag slots opened", 640, 97, GOLD, 1.07f);
        }
        button("CLEAR BAG", CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, bag.size() == 0 ? MUTED : PAPER);
        button("BALANCED PRESET", PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, PAPER);
        button("START  /  Enter", START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, complete ? art.factionColor(side) : MUTED);
    }

    private void drawHue() {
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
        button("Reset", DEFAULT_X, HUE_Y, 66, 30, tint);
    }

    private boolean locked(Card card) { return card.requiresCompletion && !profile.unlocked(); }

    private void drawCard(Card card, int x, int y, boolean locked) {
        int count = bag.count(card);
        Color tint = locked ? MUTED : art.factionColor(side());
        Color text = locked ? MUTED : PAPER;
        art.panel(x, y, CARD_WIDTH, CARD_HEIGHT, count == 0 ? MUTED : tint, 1);
        art.heading(card.title(), x, y + 51, text, 1);
        art.price(card.cost, x + 44, y + 22, locked ? MUTED : GOLD, .9f);
        art.cardIcon(card, x - 11, y + 16, 49, tint);
        if (locked) art.fittedIcon(art.lock, x + 44, y, 17, MUTED);
        art.label(card.role, x, y - 18, text, .9f);
        art.label("" + count, x, y - COUNT_Y, text, 1.4f);
        button("-", x - COUNT_OFFSET, y - COUNT_Y, COUNT_BUTTON, COUNT_BUTTON, count == 0 ? MUTED : text);
        button("+", x + COUNT_OFFSET, y - COUNT_Y, COUNT_BUTTON, COUNT_BUTTON, bag.size() == BAG_SIZE ? MUTED : text);
    }

    private void button(String label, int x, int y, int width, int height, Color color) {
        art.panel(x, y, width, height, color, 1);
        art.label(label, x, y, color, 1.1f);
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
