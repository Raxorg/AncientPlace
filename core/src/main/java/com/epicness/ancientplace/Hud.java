package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.*;

class Hud {
    static final int HAND_Y = 78, CARD_W = 104, CARD_H = 122;
    static final int BUTTON_X = 163, START_Y = 102, HINT_Y = 45;
    private final Art art;

    Hud(Art art) {
        this.art = art;
    }

    static int cardX(int index) {
        return 640 + (2 * index - 3) * 59;
    }

    static int handSlot(float x, float y) {
        if (Math.abs(y - HAND_Y) > CARD_H / 2) return -1;
        for (int i = 0; i < HAND; i++) {
            if (Math.abs(x - cardX(i)) <= CARD_W / 2) return i;
        }
        return -1;
    }

    static boolean button(float x, float y, int centerY) {
        return Math.abs(x - BUTTON_X) <= 133 && Math.abs(y - centerY) <= 22;
    }

    void draw(Match match, float mouseX, float mouseY, Site preview, boolean fallback) {
        Faction player = match.at(Side.SOUTH);
        art.panel(110, 674, 176, 48, GOLD);
        float lift = player.alive() ? Math.max(0, 1 - match.sinceRefresh() / .55f) : 0;
        art.label(player.gold + " GOLD", 110, 674 - 7 * lift, lift > 0 ? PAPER : GOLD, 1.4f);
        if (lift > 0) art.label("+" + INCOME, 110, 644 - 18 * lift, GOLD, 1.1f);
        disc(match.cycleFraction(), match.chestWarning());
        Color blue = color(Side.SOUTH);
        Color housing = player.population() >= player.capacity() ? GOLD : blue;
        art.panel(321, 674, 206, 48, housing);
        art.label("POPULATION   " + player.population() + " / " + player.capacity(), 321, 674, housing, 1.1f);
        if (player.alive() && player.waitingBirds() > 0) {
            art.label("Birds waiting   " + player.waitingBirds(), 321, 633, GOLD, 1);
        }
        if (preview == null) {
            art.label("WASD / Right drag    Pan", 1100, 103, MUTED, 1);
            art.label("Q E / Wheel    Zoom", 1100, 75, MUTED, 1);
            art.label("Space    Overview", 1100, 47, MUTED, 1);
        }
        if (player.alive() && !match.finished) {
            for (int i = 0; i < HAND; i++) {
                Card card = player.hand[i];
                if (card != null) card(card, cardX(i), HAND_Y, player.canBuy(card) ? blue : MUTED);
                if (!match.started && match.selected[i]) {
                    art.shapes.rectangle(cardX(i) - CARD_W / 2, HAND_Y - CARD_H / 2, CARD_W, CARD_H, GOLD, 4);
                    art.shapes.filledRectangle(cardX(i) - CARD_W / 2, HAND_Y - 13, CARD_W, 26, GOLD);
                    art.label("REPLACE", cardX(i), HAND_Y, INK, 1);
                }
            }
            if (player.paid != null && preview == null) card(player.paid, mouseX, mouseY, blue);
        }
        if (match.finished) {
            result(match);
        } else if (!player.alive()) {
            art.label("South has fallen  /  Spectating", 640, 80, PAPER, 1.4f);
        } else if (!match.started) {
            button((match.replacements == 0 ? "KEEP" : "REPLACE " + match.replacements) + "  /  Enter", START_Y, GOLD);
            art.label("Select up to two cards, then start", BUTTON_X, HINT_Y, PAPER, 1);
        } else {
            button(player.route == null ? "DIRECT  /  HOLDING" : "HOLD  /  Direct to " + player.route.to,
                START_Y, blue);
            art.label("Road orders affect direct cards", BUTTON_X, HINT_Y, PAPER, 1);
            if (preview != null) {
                String info = player.paid == Card.TREE ? "TREE  >  " + player.lanes[preview.sector].to + "  /  Permanent"
                    : "HOUSE  /  +" + HOUSE_CAP + " housing";
                art.panel(1080, 82, 310, 62, GOLD);
                art.label(info, 1080, fallback ? 94 : 82, GOLD, 1.1f);
                if (fallback) art.label("Sector full  /  Nearest free site", 1080, 69, PAPER, 1);
            }
        }
    }

    private void result(Match match) {
        art.panel(640, 360, 580, 314, GOLD);
        art.label(match.winner == null ? "DRAW" : match.winner.side.name() + " WINS",
            640, 476, match.winner == null ? PAPER : color(match.winner.side), 2);
        art.label(match.ticks == LIMIT ? "Time limit" : "Wall battle", 640, 444, MUTED, 1);
        String[] headers = {"FACTION", "WALL", "KILLS", "CHESTS", "SCORE"};
        for (int i = 0; i < headers.length; i++) art.label(headers[i], 430 + 105 * i, 408, PAPER, 1);
        int y = 378;
        for (Faction f : match.factions) {
            Color tint = color(f.side);
            art.label(f.side.name(), 430, y, tint, 1);
            art.label("" + f.hp, 535, y, tint, 1);
            art.label("" + f.kills, 640, y, tint, 1);
            art.label("" + f.chests, 745, y, tint, 1);
            art.label(f.alive() ? "" + f.score() : "OUT", 850, y, tint, 1);
            y -= 30;
        }
        art.panel(640, 239, 268, 40, GOLD);
        art.label("PLAY AGAIN  /  Enter", 640, 239, PAPER, 1.1f);
    }

    private void button(String text, int y, Color tint) {
        art.panel(BUTTON_X, y, 266, 44, tint);
        art.label(text, BUTTON_X, y, tint, 1.15f);
    }

    private void card(Card card, float x, float y, Color tint) {
        art.panel(x, y, CARD_W, CARD_H, tint);
        art.icon(art.sprite(card), x, y + 1, 65, tint);
        art.label(card.name(), x, y - 41, tint, 1.08f);
        art.label(card.cost + " G", x, y + 42, tint == MUTED ? MUTED : GOLD, 1);
    }

    private void disc(float fraction, boolean warning) {
        float x = 1210, y = 652;
        art.gear(x, y, 39, fraction);
        art.shapes.filledCircle(x, y, 39, GOLD);
        art.shapes.filledCircle(x, y, 35, INK);
        art.shapes.setColor(GOLD);
        if (fraction > 0) {
            float sweep = fraction * MathUtils.PI2;
            art.shapes.sector(x, y, 32, MathUtils.PI / 2 - sweep, sweep);
        }
        art.shapes.filledCircle(x, y, warning ? 19 : 14, INK);
        if (warning) art.icon(art.chest, x, y, 27, GOLD);
        else art.shapes.filledCircle(x, y, 11, GOLD);
    }
}
