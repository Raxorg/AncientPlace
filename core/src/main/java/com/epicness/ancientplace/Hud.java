package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.*;

class Hud {
    static final int HAND_Y = 78, CARD_W = 104, CARD_H = 122;
    static final int BUTTON_X = 163, START_Y = 102, REDRAW_Y = 45;
    private final Art art;

    Hud(Art art) {
        this.art = art;
    }

    static int cardX(int index) {
        return 640 + (2 * index - 3) * 59;
    }

    static boolean button(float x, float y, int centerY) {
        return Math.abs(x - BUTTON_X) <= 133 && Math.abs(y - centerY) <= 22;
    }

    void draw(Match match, float mouseX, float mouseY) {
        Faction player = match.at(Side.SOUTH);
        art.panel(110, 674, 176, 48, GOLD);
        art.label(player.gold + " GOLD", 110, 674, GOLD, 1.4f);
        disc(match.ticks % CYCLE / (float)CYCLE);
        Color blue = color(Side.SOUTH);
        art.panel(306, 674, 176, 48, blue);
        art.label("HOME   " + player.home.size() + " / " + player.capacity(), 306, 674, blue, 1.2f);
        art.label("WASD / Right drag    Pan", 1100, 103, MUTED, 1);
        art.label("Q E / Wheel    Zoom", 1100, 75, MUTED, 1);
        art.label("Space    Overview", 1100, 47, MUTED, 1);
        if (player.alive() && !match.finished) {
            for (int i = 0; i < HAND; i++) {
                Card card = player.hand[i];
                if (card != null) card(card, cardX(i), HAND_Y, player.canBuy(card) ? blue : MUTED);
            }
            if (player.paid != null) card(player.paid, mouseX, mouseY, blue);
        }
        if (match.finished) {
            result(match);
        } else if (!player.alive()) {
            art.label("South has fallen  /  Spectating", 640, 80, PAPER, 1.4f);
        } else if (!match.started) {
            button("KEEP  /  Enter", START_Y, GOLD);
            button("REDRAW  /  " + match.redraws + " left", REDRAW_Y, match.redraws > 0 ? blue : MUTED);
        } else {
            button(player.route == null ? "HOLDING AT HOME" : "HOLD  /  Sending " + player.route.to,
                START_Y, blue);
            art.label("Click a road to send troops", BUTTON_X, REDRAW_Y, PAPER, 1);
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

    private void disc(float fraction) {
        float x = 1210, y = 652;
        for (int i = 0; i < 12; i++) {
            float a = i * MathUtils.PI / 6;
            float dx = MathUtils.cos(a), dy = MathUtils.sin(a);
            art.shapes.line(x + dx * 37, y + dy * 37, x + dx * 44, y + dy * 44, GOLD, 8);
        }
        art.shapes.filledCircle(x, y, 39, GOLD);
        art.shapes.filledCircle(x, y, 35, INK);
        art.shapes.setColor(GOLD);
        if (fraction > 0) {
            float sweep = fraction * MathUtils.PI2;
            art.shapes.sector(x, y, 32, MathUtils.PI / 2 - sweep, sweep);
        }
        art.shapes.filledCircle(x, y, 14, INK);
        art.shapes.filledCircle(x, y, 11, GOLD);
    }
}
