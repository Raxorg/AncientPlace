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
        audio.theme(GameAudio.Theme.WELCOME);
        Preferences discoveries = Gdx.app.getPreferences("ancient-war-codex");
        Codex codex = new Codex(new Codex.Storage() {
            @Override
            public boolean contains(String id) {
                return discoveries.getBoolean(id, false);
            }

            @Override
            public void save(String id) {
                discoveries.putBoolean(id, true).flush();
            }
        });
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
        });
        setScreen(new BattleScreen(audio, codex, profile));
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
