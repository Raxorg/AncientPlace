package com.epicness.ancientplace;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class AncientPlaceGame extends Game {
    public static final String TITLE = "Ancient War";
    private GameAudio audio;

    @Override
    public void create() {
        audio = new GameAudio();
        audio.score.welcome();
        Preferences colors = Gdx.app.getPreferences("ancient-war-profile");
        HueProfile profile = new HueProfile(new HueProfile.Storage() {
            @Override
            public boolean unlocked() { return colors.getBoolean("hue-unlocked", false); }

            @Override
            public int hue() { return colors.getInteger("hue", HueProfile.DEFAULT); }

            @Override
            public void saveUnlock() { colors.putBoolean("hue-unlocked", true).flush(); }

            @Override
            public void saveHue(int hue) { colors.putInteger("hue", hue).flush(); }

            @Override
            public void clearProgress() {
                colors.remove("hue-unlocked");
                colors.remove("hue");
                colors.flush();
            }
        });
        setScreen(new BattleScreen(audio, profile));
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
        if (!((BattleScreen)screen).closed()) audio.resume();
        super.resume();
    }

    @Override
    public void dispose() {
        screen.dispose();
        audio.dispose();
    }
}
