package com.epicness.ancientplace;

import com.badlogic.gdx.Game;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class AncientPlaceGame extends Game {
    public static final String TITLE = "Ancient War";

    @Override
    public void create() {
        setScreen(new BattleScreen());
    }

    @Override
    public void dispose() {
        screen.dispose();
    }
}
