package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.BAG_SIZE;

/** The initial bag stays here so match purchases and shuffling never affect Play Again. */
class Setup {
    private static final Side[] COMPASS = {Side.NORTH, Side.EAST, Side.SOUTH, Side.WEST};
    private static final Card[] CARDS = Card.values();
    private static final int FACTION_Y = 510, FIRST_CARD_Y = 337, CARD_ROW_STEP = 152, CARDS_PER_ROW = 7;
    private static final int FACTION_WIDTH = 224, FACTION_HEIGHT = 92;
    private static final int CARD_WIDTH = 152, CARD_HEIGHT = 140, CARD_STEP = 164;
    private static final int COUNT_Y = 45, COUNT_OFFSET = 44, COUNT_BUTTON = 34;
    private static final int ACTION_Y = 56, ACTION_HEIGHT = 46;
    private static final int CLEAR_X = 445, PRESET_X = 640, START_X = 835, ACTION_WIDTH = 180;
    private static final int HUE_X = 1047, HUE_Y = 626, HUE_WIDTH = 222, DEFAULT_X = 1199;
    private final Art art;
    private final HueProfile profile;
    private final Color swatch = new Color();
    final List<Card> bag = new ArrayList<>(BAG_SIZE);
    Side side = Side.SOUTH;

    Setup(Art art, HueProfile profile) {
        this.art = art;
        this.profile = profile;
    }

    boolean complete() {
        return bag.size() == BAG_SIZE;
    }

    boolean click(float x, float y) {
        if (profile.unlocked()) {
            if (hit(x, y, HUE_X, HUE_Y, HUE_WIDTH, 30)) {
                int hue = Math.min(359, (int)((x - HUE_X + HUE_WIDTH / 2f) * 360 / HUE_WIDTH));
                profile.select(hue);
                return false;
            }
            if (hit(x, y, DEFAULT_X, HUE_Y, 66, 30)) {
                profile.select(HueProfile.DEFAULT);
                return false;
            }
        }
        for (int i = 0; i < COMPASS.length; i++) {
            if (hit(x, y, factionX(i), FACTION_Y, FACTION_WIDTH, FACTION_HEIGHT)) side = COMPASS[i];
        }
        for (int i = 0; i < CARDS.length; i++) {
            int center = cardX(i);
            int countY = cardY(i) - COUNT_Y;
            if (hit(x, y, center - COUNT_OFFSET, countY, COUNT_BUTTON, COUNT_BUTTON)) bag.remove(CARDS[i]);
            if (!complete() && hit(x, y, center + COUNT_OFFSET, countY, COUNT_BUTTON, COUNT_BUTTON)) bag.add(CARDS[i]);
        }
        if (hit(x, y, CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT)) bag.clear();
        if (hit(x, y, PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT)) {
            bag.clear();
            bag.addAll(Faction.preset());
        }
        return complete() && hit(x, y, START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    }

    void draw() {
        art.playerHue(side, profile.hue());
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
        art.heading("STARTING BAG   " + bag.size() + " / " + BAG_SIZE, 640, 433, complete() ? PAPER : GOLD, 1.35f);
        for (int i = 0; i < CARDS.length; i++) drawCard(CARDS[i], cardX(i), cardY(i));
        button("CLEAR BAG", CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, bag.isEmpty() ? MUTED : PAPER);
        button("BALANCED PRESET", PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, PAPER);
        button("START  /  Enter", START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, complete() ? art.factionColor(side) : MUTED);
    }

    private void drawHue() {
        if (!profile.unlocked()) {
            art.heading("FACTION HUE", 1085, 657, MUTED, 1);
            art.label("Complete a match to unlock", 1085, 632, PAPER, .97f);
            return;
        }
        Color tint = art.factionColor(side);
        art.heading("FACTION HUE", HUE_X, 657, tint, 1);
        float left = HUE_X - HUE_WIDTH / 2f;
        int segments = HUE_WIDTH / 3;
        for (int i = 0; i < segments; i++) {
            art.shapes.filledRectangle(left + 3 * i, HUE_Y - 9, 3, 18, art.hueColor(side, i * 360 / segments, swatch));
        }
        float selected = profile.hue() == HueProfile.DEFAULT ? art.defaultHue(side) : profile.hue();
        float x = left + HUE_WIDTH * selected / 360;
        art.shapes.filledRectangle(x - 2, HUE_Y - 14, 4, 28, PAPER);
        button("DEFAULT", DEFAULT_X, HUE_Y, 66, 30, tint);
    }

    private void drawCard(Card card, int x, int y) {
        int count = Collections.frequency(bag, card);
        Color tint = art.factionColor(side);
        art.panel(x, y, CARD_WIDTH, CARD_HEIGHT, count == 0 ? MUTED : tint, 1);
        art.heading(card.name(), x - 17, y + 51, PAPER, 1);
        art.label(card.cost + " G", x + 51, y + 51, GOLD, .9f);
        art.cardIcon(card, x, y + 15, 49, tint);
        art.label(card.role, x, y - 18, PAPER, .9f);
        art.label("" + count, x, y - COUNT_Y, PAPER, 1.4f);
        button("-", x - COUNT_OFFSET, y - COUNT_Y, COUNT_BUTTON, COUNT_BUTTON, count == 0 ? MUTED : PAPER);
        button("+", x + COUNT_OFFSET, y - COUNT_Y, COUNT_BUTTON, COUNT_BUTTON, complete() ? MUTED : PAPER);
    }

    private void button(String label, int x, int y, int width, int height, Color color) {
        art.panel(x, y, width, height, color, 1);
        art.label(label, x, y, color, 1.1f);
    }

    private static int factionX(int index) {
        return 271 + index * 246;
    }

    private static int cardX(int index) {
        int rowLength = Math.min(CARDS_PER_ROW, CARDS.length - index / CARDS_PER_ROW * CARDS_PER_ROW);
        return 640 + (2 * (index % CARDS_PER_ROW) - rowLength + 1) * CARD_STEP / 2;
    }

    private static int cardY(int index) {
        return FIRST_CARD_Y - index / CARDS_PER_ROW * CARD_ROW_STEP;
    }

    private static boolean hit(float x, float y, int centerX, int centerY, int width, int height) {
        return Math.abs(x - centerX) <= width / 2f && Math.abs(y - centerY) <= height / 2f;
    }
}
