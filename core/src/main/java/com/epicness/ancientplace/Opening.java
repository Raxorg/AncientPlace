package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.epicness.ancientplace.Buttons.Button;

import static com.epicness.ancientplace.Art.*;

final class Opening {
    enum Page { SPLASH, NOTE, WELCOME, CLOSED, DONE }

    static final Button SUPPORT = new Button(530, 133, 470, 58);
    static final Button EXIT = new Button(850, 133, 144, 58);
    private static final String NOTE = "This game was made with generative AI (almost everywhere) as part of an experiment. "
        + "I wanted to experience other aspects of gamedev by stepping out of my comfort zone (programming) and taking on more "
        + "of the game director role: setting the creative direction, roasting the AI for bad code, making calls about what fits, "
        + "and wasting tokens and trolling myself at the same time by being unclear about my requests xddd.";
    private static final String INVITATION = "If you’re comfortable with how this game was made and want to support the experiment, I’d love for you to play.";
    private static final Color PANEL = Color.valueOf("161920");
    Page page = Page.SPLASH;
    Button noteFocus;
    private float splashTime;

    void advanceSplash(float delta) {
        splashTime += delta;
        if (splashTime >= 2.2f) page = Page.NOTE;
    }

    void draw(Art art, Buttons buttons) {
        if (page == Page.SPLASH) {
            art.splash();
        } else if (page == Page.NOTE) {
            art.shapes.filledRectangle(0, 0, 1280, 720, INK);
            art.shapes.filledRectangle(212, 74, 856, 572, PANEL);
            art.shapes.filledRectangle(212, 643, 856, 3, GOLD);
            art.heading("A note from the director", 640, 563, PAPER, 2.75f);
            float bottom = art.paragraph(NOTE, 284, 488, 712, PAPER, 1.18f);
            art.paragraph(INVITATION, 284, bottom - 25, 712, PAPER, 1.18f);
            buttons.draw(art, SUPPORT, noteFocus == SUPPORT ? PAPER : GOLD, 2);
            art.label("I support this experiment and want to play", SUPPORT.x, SUPPORT.y, PAPER, 1.18f);
            buttons.draw(art, EXIT, noteFocus == EXIT ? PAPER : MUTED, noteFocus == EXIT ? 2 : 1);
            art.label("Exit game", EXIT.x, EXIT.y, PAPER, 1.18f);
        } else if (page == Page.CLOSED) {
            art.label("Game closed", 640, 360, PAPER, 1.6f);
        }
    }
}
