package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import space.earlygrey.shapedrawer.ShapeDrawer;

import java.util.Random;

import static com.epicness.ancientplace.Art.*;

class Battlefield {
    private static final Color PATH = Color.valueOf("191b22"), BORDER = Color.valueOf("30313a"),
        GRASS = Color.valueOf("547f43"), STONE = Color.valueOf("45424a");
    private final Art art;
    private final ShapeDrawer shapes;
    private final Random terrain = new Random();
    private final Road[] exits = {new Road(Side.SOUTH, Side.NORTH), new Road(Side.SOUTH, Side.WEST),
        new Road(Side.SOUTH, Side.EAST)};

    Battlefield(Art art) {
        this.art = art;
        shapes = art.shapes;
    }

    Road pick(Match match, float x, float y) {
        for (Road road : exits) {
            if (match.at(road.to).alive() && road.contains(x, y)) return road;
        }
        return null;
    }

    void draw(Match match, Road hovered) {
        terrain.setSeed(39);
        for (int i = 0; i < 430; i++) {
            float x = terrain.nextInt(1700) - 850, y = terrain.nextInt(1000) - 500;
            if (i % 4 == 0) {
                shapes.line(x, y, x - 3, y + 5, GRASS, 1.5f);
                shapes.line(x + 2, y, x + 4, y + 7, GRASS, 1.5f);
            } else {
                shapes.filledRectangle(x, y, 4, 2, STONE);
                shapes.filledRectangle(x - 5, y + 3, 2, 2, BORDER);
            }
        }
        for (Side a : Side.ALL) {
            for (Side b : Side.ALL) {
                if (a.ordinal() < b.ordinal()) road(a, b);
            }
        }
        Road active = match.at(Side.SOUTH).route;
        if (hovered != null) arrows(hovered, PAPER);
        if (active != null) arrows(active, color(Side.SOUTH));
        art.icon(art.clock, 100, 108, 56, GOLD);
        for (Faction faction : match.factions) base(faction);
        for (Creature unit : match.combat.marching) drawUnit(unit, match.ticks);
    }

    private void arrows(Road road, Color tint) {
        for (float d = 27; d < road.length; d += 59) {
            float x = road.x(d - 9), y = road.y(d - 9);
            shapes.line(x + 8 * road.dy, y - 8 * road.dx, road.x(d), road.y(d), tint, 3);
            shapes.line(x - 8 * road.dy, y + 8 * road.dx, road.x(d), road.y(d), tint, 3);
        }
    }

    private void drawUnit(Creature unit, int ticks) {
        float bounce = unit.target == null && unit.road != null && unit.distance < unit.road.length
            ? (float)Math.abs(Math.sin(ticks * .2f)) * (unit.type == Card.FROG ? 6 : 3) : 0;
        Color tint = color(unit.owner.side);
        float y = unit.y + bounce;
        art.icon(art.sprite(unit.type), unit.x, y, 32, unit.cooldown > unit.type.interval - 4 ? PAPER : tint);
        if (unit.hp < Rules.HEALTH) {
            shapes.filledRectangle(unit.x - 13, y + 13, 26, 3, INK);
            shapes.filledRectangle(unit.x - 13, y + 13, 26f * unit.hp / Rules.HEALTH, 3, tint);
        }
    }

    private void road(Side a, Side b) {
        shapes.line(a.x, a.y, b.x, b.y, BORDER, 44);
        shapes.line(a.x, a.y, b.x, b.y, PATH, 40);
        for (int i = 0; i < 105; i++) {
            float t = terrain.nextFloat();
            float x = a.x + (b.x - a.x) * t + terrain.nextInt(29) - 14;
            float y = a.y + (b.y - a.y) * t + terrain.nextInt(29) - 14;
            shapes.filledRectangle(x, y, 5, 3, BORDER);
        }
    }

    private void base(Faction faction) {
        Side side = faction.side;
        Color tint = faction.alive() ? color(side) : STONE;
        art.panel(side.x, side.y, Side.HALF_WIDTH * 2, Side.HALF_HEIGHT * 2, tint);
        for (int dx : new int[]{-1, 1}) {
            for (int dy : new int[]{-1, 1}) {
                shapes.filledRectangle(side.x + dx * Side.HALF_WIDTH - 4,
                    side.y + dy * Side.HALF_HEIGHT - 4, 8, 8, tint);
            }
        }
        art.icon(art.castle, side.x, side.y, 72, tint);
        for (Creature creature : faction.home) {
            drawUnit(creature, 0);
        }
        float y = side.y + (side == Side.SOUTH ? -62 : 62);
        art.label(side.name() + "   " + faction.hp + " HP", side.x, y, tint, 1);
    }
}
