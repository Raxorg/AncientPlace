package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.epicness.ancientplace.Buttons.Button;

import static com.epicness.ancientplace.Art.*;

final class CodexView {
    private static final Color SHADE = new Color(0, 0, 0, .83f);
    static final Button SETUP = new Button(150, 56, 156, 46);
    static final Button BACK = new Button(640, 143, 200, 44);
    private final Art art;

    CodexView(Art art) {
        this.art = art;
    }

    void drawButton(Button button, Buttons buttons) {
        buttons.draw(art, button, GOLD, 2);
        art.fittedIcon(art.book, button.x - 43, button.y, 30, GOLD);
        art.heading("CODEX", button.x + 17, button.y, PAPER, 1.2f);
    }

    void draw(Codex codex, Buttons buttons) {
        art.shapes.filledRectangle(0, 0, 1280, 720, SHADE);
        art.panel(640, 360, 818, 536, GOLD);
        art.fittedIcon(art.book, 640, 568, 52, GOLD);
        art.heading("CODEX", 640, 507, GOLD, 2.15f);
        art.label(codex.hidden() + " hidden / " + Pairing.values().length + " entries", 640, 472, PAPER, 1.12f);
        int x = 448;
        for (Pairing pairing : Pairing.values()) {
            boolean revealed = codex.discovered(pairing);
            art.panel(x, 326, 350, 234, revealed ? GOLD : MUTED);
            if (revealed) {
                art.cardIcon(pairing.creature, x, 391, 55, GOLD);
                art.heading(pairing.label(), x, 341, GOLD, 1.04f);
                art.heading(title(pairing), x, 303, PAPER, 1.19f);
                art.paragraph(pairing.flavor, x, 257, 306, PAPER, 1.04f);
            } else {
                art.fittedIcon(art.lock, x, 348, 55, MUTED);
                art.label("Undiscovered", x, 278, MUTED, 1.15f);
            }
            x += 384;
        }
        buttons.draw(art, BACK, GOLD, 2);
        art.heading("BACK  /  Esc", 640, 143, PAPER, 1.15f);
    }

    static String title(Pairing pairing) {
        return pairing.title.replace('’', '\'');
    }
}
