package com.epicness.ancientplace;

import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Owns both audio channels and mixes simulation events from the camera's position. */
final class GameAudio implements Match.Events, Disposable {
    enum Theme {
        WELCOME("the-ancient-engine"), SETUP("frog-tax"), BATTLE("clockwork-kingdom");

        final String file;

        Theme(String file) {
            this.file = file;
        }
    }

    enum Channel {
        MUSIC("Music", "music", 45), EFFECTS("Effects", "effects", 75);

        final String label, key;
        final int initialVolume;

        Channel(String label, String key, int initialVolume) {
            this.label = label;
            this.key = key;
            this.initialVolume = initialVolume;
        }
    }

    enum Cue {
        CONFIRM("confirm", .82f, .90f), PLACE("place", .27f, .85f), EQUIP("equip", .70f, .9f),
        ROAD("road", .28f, .77f), HOLD("hold", .31f, .82f), NO_GOLD("gold", .35f, .82f), SLOT_FULL("full", .29f, .82f),
        PURCHASE("purchase", .49f, .94f), SLOT("slot", .43f, .9f), RESET("reset", .64f, .95f),
        WAVE("wave", 1.36f, .95f), CAPTURE("capture", 1.14f, .89f), DISCOVERY("discovery", 1.21f, 1),
        BIRD("bird", .36f, .22f, 93), FROG("frog", .48f, .24f, 57), FISH("fish", .44f, .24f, 66),
        GOLEM("golem", .68f, .28f, 51), CANNON("cannon", 1.20f, .40f, 0),
        IMPACT("impact", .14f, .18f), DEATH("combat-death", .28f, .22f);

        final String file;
        final float seconds, gain;
        final int takes, repeatTicks;

        Cue(String file, float seconds, float gain) {
            this(file, seconds, gain, 1, 0);
        }

        Cue(String file, float seconds, float gain, int repeatTicks) {
            this(file, seconds, gain, 3, repeatTicks);
        }

        Cue(String file, float seconds, float gain, int takes, int repeatTicks) {
            this.file = file;
            this.seconds = seconds;
            this.gain = gain;
            this.takes = takes;
            this.repeatTicks = repeatTicks;
        }

        boolean combatDetail() {
            return this == IMPACT || this == DEATH;
        }

        boolean background() {
            return repeatTicks > 0 || combatDetail();
        }
    }

    private static final float FADE_SECONDS = .45f;
    private static final int FIELD_VOICES = 4;
    private final Preferences preferences = Gdx.app.getPreferences("ancient-war-audio");
    private final boolean browser = Gdx.app.getType() == ApplicationType.WebGL;
    private final Random variations = new Random();
    private final Sound[][] banks = new Sound[Cue.values().length][];
    private final List<Voice> voices = new ArrayList<>();
    private final int[] volume = new int[Channel.values().length];
    private final boolean[] mute = new boolean[Channel.values().length];
    private Music music, outgoing, codexMusic;
    private Theme requested, current;
    private float fade, outgoingLevel;
    private float listenerX, listenerY, hearingRange = 650;
    private boolean unlocked = !browser, paused, interlude;

    GameAudio() {
        for (Channel channel : Channel.values()) {
            volume[channel.ordinal()] = MathUtils.clamp(preferences.getInteger(channel.key + "-volume", channel.initialVolume), 0, 100);
            mute[channel.ordinal()] = preferences.getBoolean(channel.key + "-mute", false);
        }
        for (Cue cue : Cue.values()) {
            Sound[] takes = banks[cue.ordinal()] = new Sound[cue.takes];
            for (int i = 0; i < takes.length; i++) {
                String file = cue.file + (i == 0 ? "" : "-" + (i + 1));
                takes[i] = Gdx.audio.newSound(Gdx.files.internal("audio/sfx/" + file + ".wav"));
            }
        }
    }

    int volume(Channel channel) {
        return volume[channel.ordinal()];
    }

    boolean muted(Channel channel) {
        return mute[channel.ordinal()];
    }

    void changeVolume(Channel channel, int percent) {
        volume[channel.ordinal()] = MathUtils.clamp(percent, 0, 100);
        preferences.putInteger(channel.key + "-volume", volume(channel)).flush();
        applyLevels();
    }

    void toggleMute(Channel channel) {
        mute[channel.ordinal()] = !muted(channel);
        preferences.putBoolean(channel.key + "-mute", muted(channel)).flush();
        applyLevels();
    }

    private float gain(Channel channel) {
        return muted(channel) ? 0 : volume(channel) / 100f;
    }

    private void applyLevels() {
        float musicGain = gain(Channel.MUSIC);
        if (music != null) music.setVolume(musicGain * fade);
        if (outgoing != null) outgoing.setVolume(musicGain * outgoingLevel * (1 - fade));
        if (codexMusic != null) codexMusic.setVolume(musicGain);
        for (Voice voice : voices) voice.sound.setVolume(voice.id, cueGain(voice.cue) * voice.gain);
    }

    boolean needsGesture() {
        return !unlocked;
    }

    // Called in the input callback so browser media playback can use the trusted gesture.
    void gesture() {
        if (!browser || paused) return;
        unlocked = true;
        if (interlude) {
            if (codexMusic != null && !codexMusic.isPlaying()) codexMusic.play();
            return;
        }
        if (requested != current) startTrack();
        else if (music != null && !music.isPlaying()) music.play();
    }

    void theme(Theme theme) {
        requested = theme;
        if (unlocked && !paused && !interlude && requested != current) startTrack();
    }

    void beginInterlude() {
        interlude = true;
        if (music != null) music.pause();
        if (outgoing != null) {
            outgoing.dispose();
            outgoing = null;
        }
        for (int i = voices.size() - 1; i >= 0; i--) stopVoice(i);
    }

    void browseCodex() {
        beginInterlude();
        codexMusic = Gdx.audio.newMusic(Gdx.files.internal("audio/music/lanterns-below.wav"));
        codexMusic.setLooping(true);
        codexMusic.setVolume(gain(Channel.MUSIC));
        if (!paused && unlocked) codexMusic.play();
    }

    void endInterlude() {
        if (codexMusic != null) {
            codexMusic.dispose();
            codexMusic = null;
        }
        interlude = false;
        fade = 0;
        applyLevels();
        if (!paused && unlocked && music != null) music.play();
    }

    private void startTrack() {
        if (outgoing != null) outgoing.dispose();
        outgoing = music;
        outgoingLevel = fade;
        current = requested;
        music = Gdx.audio.newMusic(Gdx.files.internal("audio/music/" + current.file + ".wav"));
        music.setLooping(true);
        fade = 0;
        applyLevels();
        music.play();
    }

    void update(float delta) {
        if (paused) return;
        for (int i = voices.size() - 1; i >= 0; i--) {
            Voice voice = voices.get(i);
            voice.remaining -= delta;
            if (voice.remaining <= 0) voices.remove(i);
        }
        if (interlude || music == null || fade == 1) return;
        fade = Math.min(1, fade + delta / FADE_SECONDS);
        applyLevels();
        if (fade == 1 && outgoing != null) {
            outgoing.dispose();
            outgoing = null;
        }
    }

    void listenAt(float x, float y, float zoom) {
        listenerX = x;
        listenerY = y;
        hearingRange = 650 * MathUtils.clamp(zoom / 1.68f, .75f, 1.85f);
    }

    void play(Cue cue) {
        play(cue, cue.gain, 0, false);
    }

    void rivalPurchase(float x, float y) {
        positional(Cue.PURCHASE, x, y, .36f);
    }

    @Override
    public void marketReset(boolean newChests) {
        play(newChests ? Cue.WAVE : Cue.RESET);
    }

    @Override
    public void chestAwarded(Chest chest, boolean player) {
        if (player) play(Cue.CAPTURE);
        else positional(Cue.CAPTURE, chest.x, chest.y, .42f);
    }

    @Override
    public void creatureMoved(Creature unit, int tick) {
        if (tick < unit.nextMovementCue) return;
        Cue cue;
        switch (unit.type) {
            case BIRD: cue = Cue.BIRD; break;
            case FROG: cue = Cue.FROG; break;
            case FISH: cue = Cue.FISH; break;
            case GOLEM: cue = Cue.GOLEM; break;
            default: return;
        }
        unit.nextMovementCue = tick + cue.repeatTicks + variations.nextInt(Rules.HZ);
        positional(cue, unit.x, unit.y, cue.gain);
    }

    @Override
    public void cannonShot(Creature unit) {
        positional(Cue.CANNON, unit.x, unit.y, Cue.CANNON.gain);
    }

    @Override
    public void creatureHit(Creature unit) {
        if (unit.hp > 0) positional(Cue.IMPACT, unit.x, unit.y, Cue.IMPACT.gain);
    }

    @Override
    public void creatureKilled(Creature unit) {
        positional(Cue.DEATH, unit.x, unit.y, Cue.DEATH.gain);
    }

    private void positional(Cue cue, float x, float y, float level) {
        float dx = x - listenerX, dy = y - listenerY;
        float near = 1 - (float)Math.sqrt(dx * dx + dy * dy) / hearingRange;
        if (near > 0) play(cue, level * near * near, MathUtils.clamp(dx / hearingRange, -.7f, .7f), true);
    }

    private void play(Cue cue, float level, float pan, boolean positional) {
        float mixed = cueGain(cue) * level;
        if (paused || !unlocked || mixed < .005f || interlude && cue != Cue.DISCOVERY) return;
        int field = 0, quietest = -1;
        float quietestLevel = Float.MAX_VALUE;
        for (int i = voices.size() - 1; i >= 0; i--) {
            Voice voice = voices.get(i);
            if (voice.positional) {
                if (cue.combatDetail() && voice.cue.combatDetail()) {
                    if (cue == Cue.DEATH && voice.cue == Cue.IMPACT) {
                        stopVoice(i);
                        quietest = -1;
                        quietestLevel = Float.MAX_VALUE;
                        continue;
                    }
                    return;
                }
                field++;
                if (voice.cue.background() && voice.gain < quietestLevel) {
                    quietest = i;
                    quietestLevel = voice.gain;
                }
            }
            // A repeated click or simultaneous local award occupies just one foreground voice.
            else if (!positional && voice.cue == cue) stopVoice(i);
        }
        // Leave one voice available for a shot, purchase, or capture while troops are moving.
        int limit = cue.background() ? FIELD_VOICES - 1 : FIELD_VOICES;
        if (positional && field >= limit) {
            if (cue.background() || quietest < 0) return;
            stopVoice(quietest);
        }
        Sound[] takes = banks[cue.ordinal()];
        Sound sound = takes[takes.length == 1 ? 0 : variations.nextInt(takes.length)];
        long id = sound.play(mixed, 1, pan);
        if (id >= 0) voices.add(new Voice(cue, sound, id, level, positional));
    }

    private float cueGain(Cue cue) {
        return gain(cue == Cue.DISCOVERY ? Channel.MUSIC : Channel.EFFECTS);
    }

    void quietField() {
        for (int i = voices.size() - 1; i >= 0; i--) {
            if (voices.get(i).positional) stopVoice(i);
        }
    }

    private void stopVoice(int index) {
        Voice voice = voices.remove(index);
        voice.sound.stop(voice.id);
    }

    void pause() {
        paused = true;
        if (music != null) music.pause();
        if (outgoing != null) outgoing.pause();
        if (codexMusic != null) codexMusic.pause();
        for (int i = voices.size() - 1; i >= 0; i--) stopVoice(i);
    }

    void resume() {
        paused = false;
        if (!unlocked) return;
        if (interlude) {
            if (codexMusic != null) codexMusic.play();
        } else if (requested != current) startTrack();
        else {
            if (music != null) music.play();
            if (outgoing != null) outgoing.play();
        }
    }

    @Override
    public void dispose() {
        if (music != null) music.dispose();
        if (outgoing != null) outgoing.dispose();
        if (codexMusic != null) codexMusic.dispose();
        for (Sound[] bank : banks) {
            for (Sound sound : bank) sound.dispose();
        }
        voices.clear();
    }

    private static final class Voice {
        final Cue cue;
        final Sound sound;
        final long id;
        final float gain;
        final boolean positional;
        float remaining;

        Voice(Cue cue, Sound sound, long id, float gain, boolean positional) {
            this.cue = cue;
            this.sound = sound;
            this.id = id;
            this.gain = gain;
            this.positional = positional;
            remaining = cue.seconds;
        }
    }
}
