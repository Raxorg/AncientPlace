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
    private static final int FACTION_Y = 479, CARD_Y = 275;
    private static final int FACTION_WIDTH = 224, FACTION_HEIGHT = 92;
    private static final int CARD_WIDTH = 174, CARD_HEIGHT = 170;
    private static final int COUNT_Y = 220, COUNT_OFFSET = 50, COUNT_BUTTON = 34;
    private static final int ACTION_Y = 110, ACTION_HEIGHT = 46;
    private static final int CLEAR_X = 445, PRESET_X = 640, START_X = 835, ACTION_WIDTH = 180;
    private final Art art;
    final List<Card> bag = new ArrayList<>(BAG_SIZE);
    Side side = Side.SOUTH;

    Setup(Art art) {
        this.art = art;
    }

    boolean complete() {
        return bag.size() == BAG_SIZE;
    }

    boolean click(float x, float y) {
        for (int i = 0; i < COMPASS.length; i++) {
            if (hit(x, y, factionX(i), FACTION_Y, FACTION_WIDTH, FACTION_HEIGHT)) side = COMPASS[i];
        }
        for (int i = 0; i < CARDS.length; i++) {
            int center = cardX(i);
            if (hit(x, y, center - COUNT_OFFSET, COUNT_Y, COUNT_BUTTON, COUNT_BUTTON)) bag.remove(CARDS[i]);
            if (!complete() && hit(x, y, center + COUNT_OFFSET, COUNT_Y, COUNT_BUTTON, COUNT_BUTTON)) bag.add(CARDS[i]);
        }
        if (hit(x, y, CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT)) bag.clear();
        if (hit(x, y, PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT)) {
            bag.clear();
            bag.addAll(Faction.preset());
        }
        return complete() && hit(x, y, START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT);
    }

    void draw() {
        art.shapes.filledRectangle(0, 0, 1280, 720, INK);
        art.label("AncientPlace", 640, 635, PAPER, 3.7f);
        art.label("CHOOSE YOUR FACTION", 640, 551, GOLD, 1.25f);
        for (int i = 0; i < COMPASS.length; i++) {
            Side faction = COMPASS[i];
            int x = factionX(i);
            Color color = color(faction);
            art.panel(x, FACTION_Y, FACTION_WIDTH, FACTION_HEIGHT, faction == side ? color : MUTED,
                faction == side ? 3 : 1);
            art.icon(art.castle, x - 65, FACTION_Y, 55, color);
            art.label(faction.name(), x + 30, FACTION_Y + (faction == side ? 9 : 0), color, 1.35f);
            if (faction == side) art.label("YOU", x + 30, FACTION_Y - 16, PAPER, .9f);
        }
        art.label("STARTING BAG   " + bag.size() + " / " + BAG_SIZE, 640, 393, complete() ? PAPER : GOLD, 1.35f);
        for (int i = 0; i < CARDS.length; i++) drawCard(CARDS[i], cardX(i));
        button("CLEAR BAG", CLEAR_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, bag.isEmpty() ? MUTED : PAPER);
        button("BALANCED PRESET", PRESET_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, PAPER);
        button("START  /  Enter", START_X, ACTION_Y, ACTION_WIDTH, ACTION_HEIGHT, complete() ? color(side) : MUTED);
    }

    private void drawCard(Card card, int x) {
        int count = Collections.frequency(bag, card);
        Color tint = color(side);
        art.panel(x, CARD_Y, CARD_WIDTH, CARD_HEIGHT, count == 0 ? MUTED : tint, 1);
        art.label(card.name() + "   " + card.cost + " G", x, 335, PAPER, 1);
        art.icon(art.sprite(card), x, 279, 66, tint);
        art.label("" + count, x, COUNT_Y, PAPER, 1.4f);
        button("-", x - COUNT_OFFSET, COUNT_Y, COUNT_BUTTON, COUNT_BUTTON, count == 0 ? MUTED : PAPER);
        button("+", x + COUNT_OFFSET, COUNT_Y, COUNT_BUTTON, COUNT_BUTTON, complete() ? MUTED : PAPER);
    }

    private void button(String label, int x, int y, int width, int height, Color color) {
        art.panel(x, y, width, height, color, 1);
        art.label(label, x, y, color, 1.1f);
    }

    private static int factionX(int index) {
        return 271 + index * 246;
    }

    private static int cardX(int index) {
        return 264 + index * 188;
    }

    private static boolean hit(float x, float y, int centerX, int centerY, int width, int height) {
        return Math.abs(x - centerX) <= width / 2f && Math.abs(y - centerY) <= height / 2f;
    }
}
