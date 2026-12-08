package com.epicness.ancientplace;

import com.badlogic.gdx.math.MathUtils;

import static com.epicness.ancientplace.Art.*;
import static com.epicness.ancientplace.Rules.*;

class Hud {
    private final Art art;

    Hud(Art art) {
        this.art = art;
    }

    void draw(Match match) {
        Faction player = match.at(Side.SOUTH);
        art.panel(110, 674, 176, 48, GOLD);
        art.label(player.gold + " GOLD", 110, 674, GOLD, 1.4f);
        disc(match.ticks % CYCLE / (float)CYCLE);
        art.label("WASD / Drag RMB    Pan       Q E / Wheel    Zoom       Space    Overview",
            640, 22, MUTED, 1);
        if (match.finished) {
            art.panel(640, 360, 380, 132, GOLD);
            art.label(match.winner == null ? "DRAW" : match.winner.side.name() + " WINS",
                640, 382, match.winner == null ? PAPER : color(match.winner.side), 2);
            art.label("Enter to play again", 640, 337, PAPER, 1.2f);
        } else if (!player.alive()) {
            art.label("South has fallen  /  Spectating", 640, 80, PAPER, 1.4f);
        } else if (!match.started) {
            art.label("Press Enter to start", 640, 80, PAPER, 1.5f);
        }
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
