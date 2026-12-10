package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.*;

class Hud {
    static final int HAND_Y = 78, CARD_W = 104, CARD_H = 122;
    static final int BUTTON_X = 163, START_Y = 102, HINT_Y = 45;
    static final int PURCHASE_X = 936;
    private final Art art;

    Hud(Art art) {
        this.art = art;
    }

    static int cardX(int index) {
        return 640 + (2 * index - 3) * 59;
    }

    static int handSlot(float x, float y, Card[] hand) {
        if (Math.abs(y - HAND_Y) > CARD_H / 2) return -1;
        for (int i = 0; i < HAND; i++) {
            if (hand[i] != null && Math.abs(x - cardX(i)) <= CARD_W / 2) return i;
        }
        return -1;
    }

    static boolean button(float x, float y, int centerY) {
        return Math.abs(x - BUTTON_X) <= 133 && Math.abs(y - centerY) <= 22;
    }

    static boolean purchaseSlot(float x, float y) {
        return Math.abs(x - PURCHASE_X) <= CARD_W / 2 && Math.abs(y - HAND_Y) <= CARD_H / 2;
    }

    static boolean blocksPlacement(float x, float y) {
        return button(x, y, START_Y) || purchaseSlot(x, y)
            || within(x, y, 936, 156, 116, 24)
            || within(x, y, 640, HAND_Y, 458, CARD_H)
            || within(x, y, 110, 674, 176, 48)
            || within(x, y, 321, 674, 206, 48)
            || within(x, y, 495, 674, 130, 32)
            || within(x, y, 1210, 652, 90, 90);
    }

    static boolean demolishButton(float x, float y) {
        return within(x, y, 1112, 103, 212, 42);
    }

    private static boolean within(float x, float y, int cx, int cy, int w, int h) {
        return Math.abs(x - cx) <= w / 2f && Math.abs(y - cy) <= h / 2f;
    }

    void draw(Match match, float mouseX, float mouseY, Placement placement, boolean fallback,
              Vector2 delivery, Site selected) {
        Faction player = match.player;
        art.panel(110, 674, 176, 48, GOLD);
        float lift = player.alive() ? Math.max(0, 1 - match.sinceRefresh() / .55f) : 0;
        art.price(player.gold, 83, 674 - 7 * lift, lift > 0 ? PAPER : GOLD, 1.4f);
        art.label("+" + (player.alive() ? player.income() : 0), 168, 674, PAPER, 1.2f);
        disc(match.cycleFraction(), match.chestWarning());
        Color factionColor = art.factionColor(player.side);
        art.heading(player.side.name(), 495, 674, factionColor, 1.45f);
        Color housing = player.population() >= player.capacity() ? GOLD : factionColor;
        art.panel(321, 674, 206, 48, housing);
        art.label("POPULATION   " + player.population() + " / " + player.capacity(), 321, 674, housing, 1.1f);
        if (player.alive() && player.waitingRecruits() > 0) {
            art.label("Recruits waiting   " + player.waitingRecruits(), 321, 633, GOLD, 1);
        }
        if (player.alive() && !match.finished) {
            drawPurchase(player, delivery != null);
            for (int i = 0; i < HAND; i++) {
                Card card = player.hand[i];
                if (card != null) card(card, cardX(i), HAND_Y, player.canTake(card) ? factionColor : MUTED, false);
                if (!match.started && match.selected[i]) {
                    art.shapes.rectangle(cardX(i) - CARD_W / 2, HAND_Y - CARD_H / 2, CARD_W, CARD_H, art.tint(GOLD), 4);
                    art.shapes.filledRectangle(cardX(i) - CARD_W / 2, HAND_Y - 13, CARD_W, 26, art.tint(GOLD));
                    art.label("REPLACE", cardX(i), HAND_Y, INK, 1);
                }
            }
        }
        if (match.finished) {
            result(match);
        } else if (!player.alive()) {
            art.label(player.side.name() + " HAS FALLEN  /  Spectating", 640, 80, PAPER, 1.4f);
        } else if (!match.started) {
            button((match.replacements == 0 ? "KEEP" : "REPLACE " + match.replacements) + "  /  Enter", START_Y, GOLD);
            art.label("Select up to two cards, then start", BUTTON_X, HINT_Y, PAPER, 1);
        } else {
            button(player.route == null ? "DIRECT  /  HOLDING" : "HOLD  /  Direct to " + player.route.to,
                START_Y, factionColor);
            art.label("Road orders affect direct cards", BUTTON_X, HINT_Y, PAPER, 1);
            if (placement != null) drawPlacement(player, placement, fallback, mouseX, mouseY);
            else if (selected != null && selected.type != null) {
                art.panel(1112, 103, 212, 42, GOLD);
                art.label("Demolish " + selected.type.title(), 1112, 103, PAPER, 1.12f);
            }
            if (player.purchased != null && delivery != null) {
                card(player.purchased, delivery.x, delivery.y, factionColor, true);
            }
        }
    }

    private void drawPlacement(Faction player, Placement placement, boolean fallback, float mouseX, float mouseY) {
        Site preview = placement.site;
        if (!placement.legal()) {
            Color invalid = color(Side.NORTH);
            card(player.held, MathUtils.clamp(mouseX, 52, 1228), MathUtils.clamp(mouseY, 61, 659), invalid, player.placingPurchase);
            String reason;
            switch (placement.status) {
                case GOLD: reason = "Not enough gold"; break;
                case HOUSING: reason = "Housing is full"; break;
                case SITE: reason = "No free building site"; break;
                case TARGET: reason = "No eligible target in range"; break;
                default: reason = player.held.tool() ? "Aim at a unit on the battlefield" : "Drop inside your base walls"; break;
            }
            art.panel(1096, 185, 314, 38, invalid);
            art.label(reason, 1096, 185, PAPER, 1.1f);
        } else if (preview != null) {
            String info = player.held.producer() ? player.held.title() + "  >  " + player.lanes[preview.sector].to + "  /  Permanent"
                : player.held.title() + "  /  " + player.held.role;
            art.panel(1132, 99, 270, 62, GOLD);
            art.label(info, 1132, fallback ? 111 : 99, GOLD, 1.1f);
            if (fallback) art.label("Sector full  /  Nearest free site", 1132, 86, PAPER, 1);
        } else if (placement.target != null) {
            art.panel(1132, 99, 270, 62, GOLD);
            art.label("RELEASE TO EQUIP", 1132, 99, GOLD, 1);
        }
    }

    private void drawPurchase(Faction player, boolean transferring) {
        art.heading("PURCHASE SLOT", PURCHASE_X, 156, GOLD, 1);
        art.panel(PURCHASE_X, HAND_Y, CARD_W, CARD_H, MUTED);
        if (player.purchased == null || player.placingPurchase || transferring) return;
        Color tint = player.canTakePurchase() ? art.factionColor(player.side) : MUTED;
        card(player.purchased, PURCHASE_X, HAND_Y, tint, true);
    }

    private void result(Match match) {
        art.panel(640, 360, 680, 314, GOLD);
        art.heading(match.winner == null ? "DRAW" : match.winner.side.name() + " WINS",
            640, 476, match.winner == null ? PAPER : art.factionColor(match.winner.side), 2);
        art.label(match.ticks == LIMIT ? "Time limit" : "Wall battle", 640, 444, MUTED, 1);
        art.label("FACTION", 388, 408, PAPER, 1);
        art.label("WALL", 510, 408, PAPER, 1);
        art.label("KILLS", 612, 408, PAPER, 1);
        art.label("CHEST POINTS", 750, 408, PAPER, 1);
        art.label("SCORE", 885, 408, PAPER, 1);
        int y = 378;
        for (Faction f : match.factions) {
            Color tint = art.factionColor(f.side);
            art.label(f.side.name(), 388, y, tint, 1);
            art.label("" + f.hp, 510, y, tint, 1);
            art.label("" + f.kills, 612, y, tint, 1);
            art.label(CHEST_POINTS + " × " + f.chests + " = " + f.chestPoints(), 750, y, tint, 1);
            art.label(f.alive() ? "" + f.score() : "OUT", 885, y, tint, 1);
            y -= 30;
        }
        art.panel(640, 239, 268, 40, GOLD);
        art.label("PLAY AGAIN  /  Enter", 640, 239, PAPER, 1.1f);
    }

    private void button(String text, int y, Color tint) {
        art.panel(BUTTON_X, y, 266, 44, tint);
        art.label(text, BUTTON_X, y, tint, 1.15f);
    }

    private void card(Card card, float x, float y, Color tint, boolean prepaid) {
        art.panel(x, y, CARD_W, CARD_H, tint);
        art.cardIcon(card, x, y + 8, 50, tint);
        art.heading(card.title(), x, y - 30, tint, card == Card.MUSHROOM_HUT ? .81f : 1);
        art.label(card.role, x, y - 46, tint, .72f);
        Color price = tint == MUTED ? MUTED : GOLD;
        if (prepaid) art.label("FREE", x, y + 45, price, 1);
        else art.price(card.cost, x, y + 45, price, 1);
    }

    private void disc(float fraction, boolean warning) {
        float x = 1210, y = 652;
        art.gear(x, y, 39, fraction);
        art.shapes.filledCircle(x, y, 39, art.tint(GOLD));
        art.shapes.filledCircle(x, y, 35, art.tint(INK));
        art.shapes.setColor(art.tint(GOLD));
        if (fraction > 0) {
            float sweep = fraction * MathUtils.PI2;
            art.shapes.sector(x, y, 32, MathUtils.PI / 2 - sweep, sweep);
        }
        art.shapes.filledCircle(x, y, warning ? 19 : 14, art.tint(INK));
        if (warning) art.icon(art.chest, x, y, 27, GOLD);
        else art.shapes.filledCircle(x, y, 11, art.tint(GOLD));
    }
}
