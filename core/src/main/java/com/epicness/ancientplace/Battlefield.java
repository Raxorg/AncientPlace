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

    Battlefield(Art art) {
        this.art = art;
        shapes = art.shapes;
    }

    void draw(Match match) {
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
        art.icon(art.clock, 100, 108, 56, GOLD);
        for (Faction faction : match.factions) base(faction);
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
            art.icon(art.sprite(creature.type), creature.x, creature.y, 30, tint);
        }
        float y = side.y + (side == Side.SOUTH ? -62 : 62);
        art.label(side.name() + "   " + faction.hp + " HP", side.x, y, tint, 1);
    }
}
