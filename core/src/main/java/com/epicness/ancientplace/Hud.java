package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

import com.epicness.ancientplace.Buttons.Button;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.*;

class Hud {
    static final int HAND_Y = HandLayout.BASE_Y, CARD_W = HandLayout.WIDTH, CARD_H = HandLayout.HEIGHT;
    static final int BUTTON_X = 163, START_Y = 102, HINT_Y = 45;
    static final int PURCHASE_X = 936, PURCHASE_Y = 78;
    private static final int TIMER_X = 1210, TIMER_Y = 652;
    private static final int WALL_BAR_LEFT = 591, WALL_BAR_WIDTH = 125, WALL_BAR_STEP = 140, WALL_BAR_Y = 674;
    private static final Color MATCH_TRACK = Color.valueOf("39244e"), MATCH_RING = Color.valueOf("ae6cee"),
        FINAL_MARKER = Color.valueOf("f5deff"), GLOW_OUTER = Color.valueOf("bf6bff3c"), GLOW_INNER = Color.valueOf("cb8eff7a");
    static final Button KEEP = new Button(BUTTON_X, START_Y, 266, 44);
    static final Button HOLD = new Button(BUTTON_X, START_Y, 266, 44);
    static final Button DEMOLISH = new Button(1112, 103, 212, 42);
    static final Button PLAY_AGAIN = new Button(640, 239, 268, 40);
    static final Button EARLY_PLAY_AGAIN = new Button(518, 94, 212, 46);
    static final Button KEEP_SPECTATING = new Button(762, 94, 224, 46);
    final HandLayout hand = new HandLayout();
    private final Matrix4 cardTransform = new Matrix4();
    private final Matrix4 unrotated = new Matrix4();
    private static final Color FINAL_CYCLE_RED = Color.valueOf("ff4b52");
    private final Color cycleTint = new Color();
    private final Art art;
    private final Buttons buttons;

    Hud(Art art, Buttons buttons) {
        this.art = art;
        this.buttons = buttons;
    }

    static int cardX(int index) {
        return HandLayout.centerX(index);
    }

    static int handSlot(float x, float y, Card[] hand) {
        return HandLayout.baseSlot(x, y, hand);
    }

    static boolean purchaseSlot(float x, float y) {
        return CardFrame.contains(x - PURCHASE_X, y - PURCHASE_Y, CARD_W, CARD_H);
    }

    boolean blocksPlacement(float x, float y) {
        return HOLD.contains(x, y) || purchaseSlot(x, y)
            || within(x, y, 936, 156, 116, 24)
            || hand.blocks(x, y)
            || within(x, y, 110, 674, 176, 48)
            || within(x, y, 321, 674, 206, 48)
            || within(x, y, 495, 674, 130, 32)
            || within(x, y, 863, WALL_BAR_Y, 544, 28)
            || within(x, y, TIMER_X, TIMER_Y, 112, 112);
    }

    private static boolean within(float x, float y, int cx, int cy, int w, int h) {
        return Math.abs(x - cx) <= w / 2f && Math.abs(y - cy) <= h / 2f;
    }

    void draw(Match match, float mouseX, float mouseY, Placement placement, boolean fallback,
              Vector2 delivery, Site selected, boolean results) {
        Faction player = match.player;
        art.panel(110, 674, 176, 48, GOLD);
        float lift = player.alive() ? Math.max(0, 1 - match.sinceRefresh() / .55f) : 0;
        art.price(player.gold, 83, 674 - 7 * lift, lift > 0 ? PAPER : GOLD, 1.4f);
        art.label("+" + (player.alive() ? player.income() : 0), 168, 674, PAPER, 1.2f);
        disc(match);
        Color factionColor = art.factionColor(player.side);
        art.heading(player.side.name(), 495, 674, factionColor, 1.45f);
        drawWalls(match);
        Color housing = player.population() >= player.capacity() ? GOLD : factionColor;
        art.panel(321, 674, 206, 48, housing);
        art.cardIcon(Card.HOUSE, 291, 674, 26, housing);
        art.label(player.population() + " / " + player.capacity(), 335, 674, housing, 1.1f);
        if (player.alive() && player.waitingRecruits() > 0) {
            art.label("Recruits waiting   " + player.waitingRecruits(), 321, 633, GOLD, 1);
        }
        if (player.alive() && !match.finished) {
            drawPurchase(player, delivery != null);
            unrotated.set(art.batch.getTransformMatrix());
            for (int i = 0; i < HAND; i++) {
                int slot = HandLayout.drawSlot(i);
                if (slot != hand.hovered()) drawHandCard(match, slot, factionColor);
            }
            if (hand.hovered() >= 0) drawHandCard(match, hand.hovered(), factionColor);
        }
        if (match.finished) {
            if (results) result(match);
        } else if (!player.alive()) {
            if (match.defeatChoice()) {
                art.panel(640, 127, 504, 130, GOLD);
                art.heading(player.side.name() + " HAS FALLEN", 640, 160, PAPER, 1.4f);
                button("PLAY AGAIN  /  Enter", EARLY_PLAY_AGAIN, GOLD);
                button("KEEP SPECTATING", KEEP_SPECTATING, PAPER);
            } else art.label(player.side.name() + " HAS FALLEN  /  Spectating", 640, 80, PAPER, 1.4f);
        } else if (!match.started) {
            button((match.replacements == 0 ? "KEEP" : "REPLACE " + match.replacements) + "  /  Enter", KEEP, GOLD);
            art.label("Select up to two cards, then start", BUTTON_X, HINT_Y, PAPER, 1);
        } else {
            button(player.route == null ? "DIRECT  /  HOLDING" : "HOLD  /  Direct to " + player.route.to,
                HOLD, player.route == null ? MUTED : factionColor);
            art.label("Road orders affect direct cards", BUTTON_X, HINT_Y, PAPER, 1);
            if (placement != null) drawPlacement(player, placement, fallback, mouseX, mouseY);
            else if (selected != null && selected.type != null) {
                buttons.draw(art, DEMOLISH, GOLD, 2);
                art.label("Demolish " + selected.type.title(), 1112, 103, PAPER, 1.12f);
            }
            if (player.purchased() != null && delivery != null) {
                card(player.purchased(), delivery.x, delivery.y, factionColor, true);
            }
        }
    }

    private void drawHandCard(Match match, int slot, Color factionColor) {
        Card card = match.player.hand[slot];
        if (card == null) return;
        int x = cardX(slot), y = hand.drawY(slot);
        cardTransform.set(unrotated).translate(x, y, 0).rotate(Vector3.Z, HandLayout.angle(slot)).translate(-x, -y, 0);
        art.batch.setTransformMatrix(cardTransform);
        Color tint = match.player.canTake(card) ? factionColor : MUTED;
        Color edge = !match.started && match.selected[slot] ? GOLD : hand.hovered() == slot && tint != MUTED ? PAPER : tint;
        card(card, x, y, tint, edge, false);
        if (!match.started && match.selected[slot]) {
            art.shapes.filledRectangle(x - CARD_W / 2 + 2, y - 13, CARD_W - 4, 26, art.tint(GOLD));
            art.label("REPLACE", x, y, INK, 1);
        }
        art.batch.setTransformMatrix(unrotated);
    }

    private void drawWalls(Match match) {
        for (Faction faction : match.factions) {
            float x = WALL_BAR_LEFT + WALL_BAR_STEP * faction.side.ordinal();
            capsule(x, WALL_BAR_Y, WALL_BAR_WIDTH, 10, Art.MUTED);
            capsule(x + 2, WALL_BAR_Y, WALL_BAR_WIDTH - 4, 8, Art.INK);
            float filled = (WALL_BAR_WIDTH - 4) * MathUtils.clamp(faction.hp / (float)WALL, 0, 1);
            if (filled > 0) capsule(x + 2, WALL_BAR_Y, filled, Math.min(8, filled / 2), art.factionColor(faction.side));
        }
    }

    private void capsule(float x, float y, float width, float radius, Color color) {
        Color tint = art.tint(color);
        art.shapes.filledCircle(x + radius, y, radius, tint);
        art.shapes.filledRectangle(x + radius, y - radius, width - 2 * radius, 2 * radius, tint);
        art.shapes.filledCircle(x + width - radius, y, radius, tint);
    }

    private void drawPlacement(Faction player, Placement placement, boolean fallback, float mouseX, float mouseY) {
        Site preview = placement.site;
        if (!placement.legal()) {
            Color invalid = color(Side.NORTH);
            card(player.held, MathUtils.clamp(mouseX, 52, 1228), MathUtils.clamp(mouseY, 61, 659), invalid, player.placingPurchase());
            if (placement.status == Placement.Status.AREA && player.held.creature()) return;
            String reason;
            switch (placement.status) {
                case GOLD: reason = "Not enough gold"; break;
                case HOUSING: reason = "Housing is full"; break;
                case SITE: reason = "No free building site"; break;
                case TARGET: reason = "No eligible target in range"; break;
                case AREA:
                    reason = player.held.building() ? "Drop inside your front walls" : "Aim at the battlefield";
                    break;
                default:
                    reason = "Aim at the battlefield";
                    break;
            }
            art.panel(1096, 185, 314, 38, invalid);
            art.label(reason, 1096, 185, PAPER, 1.1f);
        } else if (preview != null) {
            String info = player.held.producer() ? player.held.title() + "  >  " + player.lanes[preview.sector].to + "  /  Permanent"
                : player.held.title();
            art.panel(1132, 99, 270, 62, GOLD);
            art.label(info, 1132, fallback ? 111 : 99, GOLD, 1.1f);
            if (fallback) art.label("Sector full  /  Nearest free site", 1132, 86, PAPER, 1);
        } else if (placement.target != null) {
            art.panel(1132, 99, 270, 62, GOLD);
            art.label(player.held == Card.MUSHROOM ? "RELEASE TO APPLY" : "RELEASE TO EQUIP", 1132, 99, GOLD, 1);
        }
    }

    private void drawPurchase(Faction player, boolean transferring) {
        art.heading("PURCHASE SLOT", PURCHASE_X, 156, GOLD, 1);
        art.cardFrame(PURCHASE_X, PURCHASE_Y, CARD_W, CARD_H, MUTED, 2);
        if (player.purchased() == null || player.placingPurchase() || transferring) return;
        Color tint = player.canTakePurchase() ? art.factionColor(player.side) : MUTED;
        card(player.purchased(), PURCHASE_X, PURCHASE_Y, tint, true);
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
        buttons.draw(art, PLAY_AGAIN, GOLD, 2);
        art.label("PLAY AGAIN  /  Enter", 640, 239, PAPER, 1.1f);
    }

    private void button(String text, Button button, Color tint) {
        buttons.draw(art, button, tint, 2);
        art.label(text, button.x, button.y, tint, 1.15f);
    }

    private void card(Card card, float x, float y, Color tint, boolean prepaid) {
        card(card, x, y, tint, tint, prepaid);
    }

    private void card(Card card, float x, float y, Color tint, Color edge, boolean prepaid) {
        art.cardFrame(x, y, CARD_W, CARD_H, edge, 2);
        art.cardIcon(card, x, y + 3, 50, tint);
        art.heading(card.title(), x, y - 30, tint, 1);
        Color price = tint == MUTED ? MUTED : GOLD;
        float priceY = y + CARD_H / 2 - CardFrame.PRICE_INSET;
        if (prepaid) art.label("FREE", x, priceY, price, 1);
        else art.price(card.cost, x, priceY, price, 1);
    }

    private void disc(Match match) {
        float x = TIMER_X, y = TIMER_Y, fraction = match.cycleFraction();
        boolean warning = match.chestWarning();
        cycleTint.set(GOLD).lerp(FINAL_CYCLE_RED, match.finalCyclePulse());
        art.gear(x, y, 39, fraction, cycleTint);
        art.shapes.filledCircle(x, y, 39, art.tint(cycleTint));
        art.shapes.filledCircle(x, y, 35, art.tint(INK));
        art.shapes.setColor(art.tint(cycleTint));
        if (fraction > 0) {
            float sweep = fraction * MathUtils.PI2;
            art.shapes.sector(x, y, 32, MathUtils.PI / 2 - sweep, sweep);
        }
        art.shapes.filledCircle(x, y, warning ? 19 : 14, art.tint(INK));
        if (warning) art.icon(art.chest, x, y, 27, GOLD);
        else art.shapes.filledCircle(x, y, 11, art.tint(cycleTint));

        float ringRadius = 49, matchFraction = match.matchFraction();
        art.shapes.setColor(art.tint(MATCH_TRACK));
        art.shapes.circle(x, y, ringRadius, 3);
        art.shapes.setColor(art.tint(MATCH_RING));
        if (matchFraction >= 1) art.shapes.circle(x, y, ringRadius, 4);
        else if (matchFraction > 0) {
            float sweep = MathUtils.PI2 * matchFraction;
            art.shapes.arc(x, y, ringRadius, MathUtils.PI / 2 - sweep, sweep, 4);
        }
        if (match.finalMinute()) {
            art.shapes.filledCircle(x, y + ringRadius, 11, art.tint(GLOW_OUTER));
            art.shapes.filledCircle(x, y + ringRadius, 7, art.tint(GLOW_INNER));
            art.shapes.filledCircle(x, y + ringRadius, 3.8f, art.tint(FINAL_MARKER));
        } else art.shapes.filledCircle(x, y + ringRadius, 3, art.tint(MATCH_RING));
    }
}
