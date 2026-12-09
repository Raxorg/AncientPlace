package com.epicness.ancientplace;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class AncientPlaceGame extends Game {
    public static final String TITLE = "Ancient War";
    private GameAudio audio;

    @Override
    public void create() {
        audio = new GameAudio();
        audio.theme(GameAudio.Theme.WELCOME);
        setScreen(new BattleScreen(audio));
    }

    @Override
    public void render() {
        audio.update(Gdx.graphics.getDeltaTime());
        super.render();
    }

    @Override
    public void pause() {
        audio.pause();
        super.pause();
    }

    @Override
    public void resume() {
        audio.resume();
        super.resume();
    }

    @Override
    public void dispose() {
        screen.dispose();
        audio.dispose();
    }
}
