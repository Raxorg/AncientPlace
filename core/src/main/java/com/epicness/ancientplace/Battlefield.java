package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import space.earlygrey.shapedrawer.ShapeDrawer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.BASE_RADIUS;
import static com.epicness.ancientplace.Rules.MAP_SCALE;

class Battlefield {
    private static final float AI_DELIVERY = .9f;
    private static final Color TONGUE = Color.valueOf("ff9b9f");
    private static final Color MUSHROOM = Color.valueOf("d798ff");
    private static final Color DEPLOY_GROUND = Color.valueOf("373220"), DEPLOY_YARD = Color.valueOf("423a25");
    private float scale;

    private static final Color PATH = Color.valueOf("191b22"), BORDER = Color.valueOf("30313a"),
        GRASS = Color.valueOf("547f43"), STONE = Color.valueOf("45424a"), SELECTED = Color.valueOf("463619"),
        MIDDLE_EDGE = Color.valueOf("202229"), MIDDLE_SHOULDER = Color.valueOf("1c1e25"), YARD = Color.valueOf("171a1d");
    private final Art art;
    private final ShapeDrawer shapes;
    private final MarketStall stall;
    private final BattleEffectView effectView;
    private final Color transparent = new Color();
    private final Random terrain = new Random();
    private final List<PurchaseFlight> flights = new ArrayList<>();
    private final Road[] roads = {Road.between(Side.SOUTH, Side.NORTH), Road.between(Side.SOUTH, Side.WEST),
        Road.between(Side.SOUTH, Side.EAST), Road.between(Side.NORTH, Side.WEST),
        Road.between(Side.NORTH, Side.EAST), Road.between(Side.WEST, Side.EAST)};

    Battlefield(Art art) {
        this.art = art;
        shapes = art.shapes;
        stall = new MarketStall(art);
        effectView = new BattleEffectView(art);
    }

    Road pick(Faction player, float x, float y) {
        for (Road road : player.lanes) {
            if (road.contains(x, y)) return road;
        }
        return null;
    }

    void clearDeliveries() {
        flights.clear();
    }

    void animatePurchase(Shop.Purchase purchase, Side buyer, float x, float y) {
        flights.add(new PurchaseFlight(purchase, buyer, x, y));
    }

    void advanceDeliveries(float delta) {
        for (int i = flights.size() - 1; i >= 0; i--) {
            PurchaseFlight flight = flights.get(i);
            flight.age += delta;
            if (flight.purchase.discarded || flight.age >= AI_DELIVERY) flights.remove(i);
        }
    }

    private void drawDeliveries() {
        for (PurchaseFlight flight : flights) {
            if (flight.purchase.discarded) continue;
            float progress = flight.age / AI_DELIVERY;
            float move = Interpolation.smooth.apply(progress);
            float x = MathUtils.lerp(flight.x, flight.buyer.x, move);
            float y = MathUtils.lerp(flight.y, flight.buyer.y, move);
            Color tint = art.factionColor(flight.buyer);
            art.opacity = 1 - progress;
            art.cardFrame(x, y, MarketLayout.OFFER_WIDTH, MarketLayout.OFFER_HEIGHT, tint, 1.6f * scale);
            art.cardIcon(flight.purchase.card, x, y + 7, 48, tint);
            art.heading(flight.purchase.card.title(), x, y - 28, tint, 1);
        }
        art.opacity = 1;
    }

    private static class PurchaseFlight {
        final Shop.Purchase purchase;
        final Side buyer;
        final float x, y;
        float age;

        PurchaseFlight(Shop.Purchase purchase, Side buyer, float x, float y) {
            this.purchase = purchase;
            this.buyer = buyer;
            this.x = x;
            this.y = y;
        }
    }

    void draw(Match match, Road hovered, float zoom, Site preview, boolean placementArea, float uiOpacity, float visualTick) {
        scale = Math.max(1, zoom);
        terrain.setSeed(39);
        for (int i = 0; i < 670; i++) {
            float x = (terrain.nextInt(2100) - 1050) * MAP_SCALE;
            float y = (terrain.nextInt(2100) - 1050) * MAP_SCALE;
            if (i % 4 == 0) {
                shapes.line(x, y, x - 6, y + 10, GRASS, 3);
                shapes.line(x + 4, y, x + 8, y + 14, GRASS, 3);
            } else {
                shapes.filledRectangle(x, y, 8, 4, STONE);
                shapes.filledRectangle(x - 9, y + 6, 4, 4, BORDER);
            }
        }
        for (Road road : roads) {
            boolean middle = road.from.destination(1) == road.to;
            road(road, middle ? MIDDLE_EDGE : BORDER, Rules.ROAD_HALF);
            if (middle) road(road, MIDDLE_SHOULDER, Rules.ROAD_HALF - 5);
        }
        for (Road road : roads) road(road, PATH, Rules.ROAD_HALF - (road.from.destination(1) == road.to ? 10 : 3));
        Faction player = match.player;
        Road active = player.route;
        if (hovered != null) arrows(hovered, PAPER);
        if (preview != null && player.held.producer()) {
            Road lane = player.lanes[preview.sector];
            road(lane, SELECTED, Rules.ROAD_HALF - 3);
            arrows(lane, GOLD);
        } else if (active != null && !active.equals(hovered)) arrows(active, art.factionColor(player.side));
        for (Chest chest : match.chests) drawChest(chest);
        drawShop(match, uiOpacity);
        for (Faction faction : match.factions) {
            base(faction, faction == player ? preview : null, placementArea && faction == player, match.ticks);
        }
        for (Wheat wheat : match.combat.wheat) {
            art.cardIcon(Card.WHEAT, wheat.x, wheat.y, Wheat.SIZE, art.factionColor(wheat.owner.side));
        }
        for (Campfire campfire : match.combat.campfires) {
            drawCampfire(campfire.x, campfire.y, art.factionColor(campfire.owner.side), false);
        }
        for (Faction faction : match.factions) drawUnits(faction.home, match.ticks);
        drawUnits(match.combat.marching, match.ticks);
        if (!match.finished) {
            for (Projectile shot : match.combat.projectiles) {
                shapes.filledCircle(shot.x, shot.y, 3.5f * scale, art.factionColor(shot.owner.side));
            }
        }
        effectView.embers(match.combat.campfires, match.finished ? match.ticks : visualTick, scale);
        effectView.draw(match.combat.effects.active, visualTick, scale);
        drawDeaths(match, visualTick);
        if (preview != null) {
            shapes.filledCircle(preview.x, preview.y, 31, INK);
            shapes.setColor(GOLD);
            shapes.circle(preview.x, preview.y, 31, 2 * scale);
            art.cardIcon(player.held, preview.x, preview.y, 46 * MAP_SCALE, GOLD);
        }
        for (Chest chest : match.chests) drawProgress(chest);
        if (uiOpacity > 0) {
            art.opacity = uiOpacity;
            for (Faction faction : match.factions) drawBaseFeedback(faction, match.cycleFraction());
            art.opacity = 1;
            drawDeliveries();
        }
    }

    private void drawDeaths(Match match, float visualTick) {
        for (DeathEffect death : match.combat.deaths) {
            float age = (visualTick - death.tick) / Rules.SKULL_TICKS;
            if (age >= 1) continue;
            art.opacity = 1 - Interpolation.smooth.apply(Math.max(0, (age - .5f) * 2));
            float sway = 9 * MathUtils.sin(MathUtils.PI2 * age);
            art.fittedIcon(art.skull, death.x + sway, death.y + 48 * age, 22, art.factionColor(death.side));
        }
        art.opacity = 1;
    }

    void drawCampfire(float x, float y, Color tint, boolean preview) {
        shapes.setColor(transparent.set(tint.r, tint.g, tint.b, .5f));
        shapes.circle(x, y, Rules.CAMP_HEAL, (preview ? 1.8f : 1.1f) * scale);
        art.cardIcon(Card.CAMP, x, y, 25, tint);
    }

    void drawEquipTargets(Match match, Creature selected) {
        Faction player = match.player;
        drawEquipTargets(player, player.home, selected);
        drawEquipTargets(player, match.combat.marching, selected);
        if (selected != null) drawUnit(selected, match.ticks, true);
    }

    void drawCreaturePreview(Faction player, Placement placement) {
        shapes.setColor(GOLD);
        shapes.circle(placement.x, placement.y, Rules.FOOTPRINT + 3, 2 * scale);
        drawBody(player.held, placement.x, placement.y, 0, player.held.battlefieldSize(), false,
            player.side.forwardX < 0 ? -1 : 1, PAPER, null);
    }

    void drawSelectedBuilding(Site site) {
        shapes.setColor(GOLD);
        shapes.circle(site.x, site.y, 45, 2 * scale);
    }

    private void drawEquipTargets(Faction player, List<Creature> units, Creature selected) {
        for (Creature unit : units) {
            if (!player.canEquip(player.held, unit)) continue;
            boolean target = unit == selected;
            shapes.setColor(target ? GOLD : PAPER);
            shapes.circle(unit.x, unit.y, (target ? 25 : 21) * scale, (target ? 3 : 1) * scale);
        }
    }

    private void drawUnits(List<Creature> units, int ticks) {
        for (Creature unit : units) if (unit.hp > 0) drawUnit(unit, ticks, false);
    }

    private void drawChest(Chest chest) {
        for (int i = 0; i < 18; i++) {
            float angle = i * MathUtils.PI2 / 18;
            shapes.filledCircle(chest.x + Rules.RADIUS * MathUtils.cos(angle),
                chest.y + Rules.RADIUS * MathUtils.sin(angle), 1.3f * scale, chest.contested ? PAPER : GOLD);
        }
        art.icon(art.chest, chest.x, chest.y, Math.max(31, 20 * scale), GOLD);
    }

    private void drawProgress(Chest chest) {
        Color tint = chest.claimant == null ? GOLD : art.factionColor(chest.claimant.side);
        float y = chest.y + Rules.RADIUS + 9 * scale;
        art.panel(chest.x, y, 46 * scale, 7 * scale, tint, scale);
        shapes.filledRectangle(chest.x - 22 * scale, y - 2.5f * scale,
            44 * scale * chest.progress / Rules.CAPTURE, 5 * scale, tint);
        if (chest.contested) art.label("CONTESTED", chest.x, y + 13 * scale, PAPER, .8f * scale);
    }

    private void drawShop(Match match, float uiOpacity) {
        MarketLayout market = match.shop.layout;
        stall.draw(market);
        if (uiOpacity <= 0) return;
        art.opacity = uiOpacity;
        float flip = Math.abs(MathUtils.cos(MathUtils.PI * Math.min(1, match.sinceRefresh() / .32f)));
        Faction player = match.player;
        for (int i = 0; i < Rules.OFFERS; i++) {
            int x = market.offerX(i);
            int y = market.offerY(i);
            Faction buyer = match.shop.buyers[i];
            Card card = match.shop.offer(buyer == null ? player : buyer, i);
            Color tint = buyer != null ? art.factionColor(buyer.side)
                : match.started && !match.finished && match.shop.state(player, i) == Shop.OfferState.AVAILABLE ? MarketStall.BRASS : MUTED;
            art.cardFrame(x, y, Math.max(5, MarketLayout.OFFER_WIDTH * flip), MarketLayout.OFFER_HEIGHT, tint, 1.6f * scale);
            art.cardIcon(card, x, y + 8, 48, tint, flip);
            if (flip > .75f) {
                if (buyer != null) art.label("SOLD", x, y + 40, tint, 1.12f);
                else art.price(card.cost, x, y + 40, tint, 1.12f);
                art.heading(card.title(), x, y - 25, tint, .95f);
            }
        }
        art.opacity = 1;
    }

    private void arrows(Road road, Color tint) {
        Color arrow = transparent.set(tint.r, tint.g, tint.b, tint.a * .5f);
        for (float d = 45; d < road.length; d += 110) {
            float x = road.x(d - 16), y = road.y(d - 16);
            float dx = road.x(d) - x, dy = road.y(d) - y;
            shapes.line(x + dy, y - dx, road.x(d), road.y(d), arrow, 6);
            shapes.line(x - dy, y + dx, road.x(d), road.y(d), arrow, 6);
        }
    }

    private void drawUnit(Creature unit, int ticks, boolean highlighted) {
        float bounce = unit.lift(ticks);
        Color tint = art.factionColor(unit.owner.side);
        float x = unit.drawX(), groundY = unit.drawY();
        float size = unit.battlefieldSize();
        Color body = highlighted ? Color.WHITE : unit.recoiling() ? PAPER : tint;
        float facing = unit.facingLeft ? -1 : 1;
        float y = drawBody(unit.type, x, groundY, bounce, size, unit.goofy, facing, body, unit);
        float tongue = unit.tongueProgress();
        if (tongue > 0) {
            float mouthY = y - 2 * size / Rules.CREATURE_SIZE;
            float mouthX = x + Math.signum(unit.tongueX - x) * 3 * size / Rules.CREATURE_SIZE;
            shapes.line(mouthX, mouthY, MathUtils.lerp(mouthX, unit.tongueX, tongue),
                MathUtils.lerp(mouthY, unit.tongueY, tongue), TONGUE, 1.6f);
        }
        if (unit.equipment == Card.SWORD) art.equippedSword(x, y, size, facing, tint);
        float barY = y + size * art.cardAspect(unit.type) / 2 + 6;
        if (unit.mushroom) {
            shapes.setColor(MUSHROOM);
            shapes.circle(unit.x, unit.y, Rules.FOOTPRINT + 4, 1.7f * scale);
            art.cardIcon(Card.MUSHROOM, x, barY + 12, Math.max(13, 10 * scale), MUSHROOM);
        }
        if (unit.hp < unit.type.health) {
            float height = Math.min(3, scale);
            float barWidth = Math.min(64, size);
            shapes.filledRectangle(x - barWidth / 2, barY, barWidth, height, INK);
            shapes.filledRectangle(x - barWidth / 2, barY, barWidth * unit.hp / unit.type.health, height, tint);
        }
    }

    private float drawBody(Card card, float x, float groundY, float bounce, float size, boolean goofy, float facing, Color color,
                           Creature unit) {
        if (card == Card.DRAGON) return art.dragon(x, groundY, bounce, size, goofy, facing, color);
        float y = groundY + bounce;
        if (card != Card.AIRSHIP) {
            float oldSize = Rules.CREATURE_SIZE * (card == Card.GOLEM ? Rules.LARGE_CREATURE_SCALE : 1);
            y += (size - oldSize) * art.cardAspect(card) / 2;
        }
        if (card == Card.FISH && unit != null) art.fish(x, y, size, color, facing, unit.travel, unit.fishMotion);
        else art.cardIcon(card, x, y, size, color, spriteFacing(card, facing < 0));
        return y;
    }

    static float spriteFacing(Card type, boolean left) {
        float facing = left ? -1 : 1;
        switch (type) {
            case AIRSHIP: return -facing;
            case BIRD: case CANNON: case HORSE: case STAG: case FISH: case DRAGON: return facing;
            default: return 1; // Frontal sprites use the same pose in either direction.
        }
    }

    private void road(Road road, Color tint, float radius) {
        shapes.filledCircle(road.startX, road.startY, radius, tint);
        shapes.line(road.startX, road.startY, road.cornerX, road.cornerY, tint, radius * 2);
        if (road.perimeter()) {
            shapes.filledCircle(road.cornerX, road.cornerY, radius, tint);
            shapes.line(road.cornerX, road.cornerY, road.endX, road.endY, tint, radius * 2);
        }
        shapes.filledCircle(road.endX, road.endY, radius, tint);
        if (tint == PATH) {
            for (float d = 0; d < road.length; d += 12) {
                shapes.filledRectangle(road.x(d) + terrain.nextInt(35) - 18,
                    road.y(d) + terrain.nextInt(35) - 18, 9, 5, BORDER);
            }
        }
    }

    private void base(Faction faction, Site preview, boolean placementArea, int ticks) {
        Side side = faction.side;
        Color tint = faction.alive() ? art.factionColor(side) : STONE;
        float start = (float)side.angle(-.5f), span = MathUtils.PI / 3;
        float stroke = 1.55f * scale;
        float dx = BASE_RADIUS * side.forwardY, dy = -BASE_RADIUS * side.forwardX;
        float backX = side.x - side.forwardX * BASE_RADIUS, backY = side.y - side.forwardY * BASE_RADIUS;
        shapes.filledRectangle(Math.min(side.x, backX) - Math.abs(dx), Math.min(side.y, backY) - Math.abs(dy),
            Math.abs(side.x - backX) + 2 * Math.abs(dx), Math.abs(side.y - backY) + 2 * Math.abs(dy),
            placementArea ? DEPLOY_YARD : YARD);
        shapes.line(side.x - dx, side.y - dy, backX - dx, backY - dy, BORDER, stroke);
        shapes.line(backX - dx, backY - dy, backX + dx, backY + dy, BORDER, stroke);
        shapes.line(backX + dx, backY + dy, side.x + dx, side.y + dy, BORDER, stroke);
        shapes.line(side.x - dx, side.y - dy, side.x + dx, side.y + dy, BORDER, stroke);
        for (int i = 0; i < 3; i++) {
            float angle = start + i * span;
            boolean highlight = preview != null && preview.sector == i;
            shapes.setColor(placementArea ? DEPLOY_GROUND : highlight ? SELECTED : i == 1 ? PATH : INK);
            shapes.sector(side.x, side.y, BASE_RADIUS, angle, span);
            if (i > 0) {
                shapes.line(side.x, side.y, side.x + BASE_RADIUS * MathUtils.cos(angle),
                    side.y + BASE_RADIUS * MathUtils.sin(angle), tint, scale);
            }
            shapes.setColor(highlight ? GOLD : tint);
            float gate = (float)side.angle(1) + (i - 1) * MathUtils.PI / 2;
            float gap = MathUtils.asin(Rules.ROAD_HALF / (float)BASE_RADIUS);
            if (gate - gap > angle) shapes.arc(side.x, side.y, BASE_RADIUS, angle, gate - gap - angle, stroke);
            if (angle + span > gate + gap) shapes.arc(side.x, side.y, BASE_RADIUS, gate + gap, angle + span - gate - gap, stroke);
            for (int sign = -1; sign <= 1; sign += 2) {
                float post = gate + gap * sign;
                shapes.filledRectangle(side.x + BASE_RADIUS * MathUtils.cos(post) - 7,
                    side.y + BASE_RADIUS * MathUtils.sin(post) - 7, 14, 14, highlight ? GOLD : tint);
            }
        }
        shapes.filledCircle(side.x, side.y, 55 * MAP_SCALE, INK);
        art.icon(art.castle, side.x, side.y, 102 * MAP_SCALE, tint);
        for (Site site : faction.sites) {
            if (site.type != null) {
                art.cardIcon(site.type, site.x, site.y, 52 * MAP_SCALE * site.pulse(ticks), tint);
            }
            else if (faction.alive()) {
                shapes.setColor(preview == null ? BORDER : tint);
                shapes.circle(site.x, site.y, preview == null ? 9 : 22, 1.2f * scale);
            }
        }
    }

    private void drawBaseFeedback(Faction faction, float cycleProgress) {
        Side side = faction.side;
        Color tint = faction.alive() ? art.factionColor(side) : STONE;
        if (faction.alive()) {
            productionBar(side.x, side.y + 62 * MAP_SCALE, 66 * MAP_SCALE, cycleProgress, tint);
            for (Site site : faction.sites) {
                if (site.produces()) productionBar(site.x, site.y + 36 * MAP_SCALE, 42 * MAP_SCALE, site.productionProgress(), tint);
            }
        }
        float y = side.y + (side == Side.SOUTH ? -1 : 1) * (side.y == 0 ? BASE_RADIUS + 14 * scale : 70 * MAP_SCALE + 12 * scale);
        art.label(side.name(), side.x, y, tint, scale);
    }

    private void productionBar(float x, float y, float width, float fraction, Color tint) {
        float height = 6 * Math.min(scale, 1.4f);
        art.panel(x, y, width, height, tint, 1);
        if (fraction > 0) {
            shapes.filledRectangle(x - width / 2 + 1, y - height / 2 + 1,
                (width - 2) * fraction, height - 2, art.tint(tint));
        }
    }
}
