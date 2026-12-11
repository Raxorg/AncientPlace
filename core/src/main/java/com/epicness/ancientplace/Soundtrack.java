package com.epicness.ancientplace;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Disposable;

import static com.epicness.ancientplace.Rules.CYCLE;
import static com.epicness.ancientplace.Rules.HZ;

/** The simulation owns the battle timeline. Playback callbacks never advance it. */
final class Soundtrack implements Disposable {
    enum Track {
        WELCOME("the-ancient-engine"), SETUP("frog-tax"), CODEX("lanterns-below"),
        KINGDOM("clockwork-kingdom"), BRASS("the-brass-battalion"), SIEGE("siege-of-the-clocktower"),
        VICTORY("victory"), DEFEAT("defeat"), DRAW("draw");

        final String file;

        Track(String file) { this.file = file; }

        boolean loops() { return this == WELCOME || this == SETUP || this == CODEX; }
    }

    interface Loader { Music open(Track track); }

    private static final int[] STARTS = {0, 2, 5, 9, 12, 14, 18, 21};
    private static final Track[] SCORE = {
        Track.KINGDOM, Track.BRASS, Track.SIEGE, Track.BRASS,
        Track.KINGDOM, Track.SIEGE, Track.BRASS, Track.SIEGE
    };

    private final Loader loader;
    private final boolean seekable;
    private Music main, outgoing, codex;
    private Track requested, current;
    private boolean unlocked, suspended, menu, interlude, browsing, completed, finishing, resultShown;
    private int segment = -1, nextCheck;
    private float volume, fade, fadeTime, outgoingGain, level = 1, target = 1, offset;

    Soundtrack(Loader loader, boolean unlocked, boolean seekable) {
        this.loader = loader;
        this.unlocked = unlocked;
        this.seekable = seekable;
    }

    void welcome() { request(Track.WELCOME, .45f); }

    void setup() {
        segment = -1;
        finishing = resultShown = false;
        offset = 0;
        target = 1;
        request(Track.SETUP, .45f);
    }

    void opening() { target = .5f; }

    void battle(int ticks) {
        if (finishing) return;
        int index = 0;
        while (index + 1 < STARTS.length && ticks >= STARTS[index + 1] * CYCLE) index++;
        offset = (ticks - STARTS[index] * CYCLE) / (float)HZ;
        if (index != segment) {
            segment = index;
            nextCheck = ticks + 6 * HZ;
            target = 1;
            request(SCORE[index], index == 0 ? .25f : .04f);
        } else if (seekable && main != null && ticks >= nextCheck && !blocked()) {
            nextCheck = ticks + 6 * HZ;
            // Some backends report zero or approximate positions. Never seek per frame.
            float position = main.getPosition();
            if (position > 0 && Math.abs(position - offset) > .35f) main.setPosition(offset);
        }
    }

    void finish() {
        if (finishing) return;
        finishing = true;
        target = 0;
        offset = 0;
    }

    void results(Faction winner, Faction player) {
        if (resultShown) return;
        resultShown = true;
        target = 1;
        request(winner == null ? Track.DRAW : winner == player ? Track.VICTORY : Track.DEFEAT, .45f);
    }

    private boolean blocked() { return !unlocked || suspended || menu || interlude; }

    private void request(Track track, float seconds) {
        requested = track;
        fadeTime = seconds;
        if (!blocked() && requested != current) switchTrack();
    }

    private void switchTrack() {
        if (outgoing != null) outgoing.dispose();
        outgoing = main;
        outgoingGain = fade * level;
        current = requested;
        completed = false;
        main = loader.open(current);
        level = target;
        fade = 0;
        if (main == null) {
            if (outgoing != null) outgoing.dispose();
            outgoing = null;
            return;
        }
        main.setLooping(current.loops());
        main.setOnCompletionListener(stream -> {
            if (stream == main && !current.loops()) completed = true;
        });
        levels();
        main.play();
        if (seekable && offset > .1f) main.setPosition(offset);
    }

    void volume(float gain) {
        volume = gain;
        levels();
    }

    private void levels() {
        if (main != null) main.setVolume(volume * level * fade);
        if (outgoing != null) outgoing.setVolume(volume * outgoingGain * (1 - fade));
        if (codex != null) codex.setVolume(volume);
    }

    void update(float delta) {
        if (blocked() || main == null || fade == 1 && level == target) return;
        fade = Math.min(1, fade + delta / fadeTime);
        float step = delta / .5f;
        level += Math.max(-step, Math.min(step, target - level));
        levels();
        if (fade == 1 && outgoing != null) {
            outgoing.dispose();
            outgoing = null;
        }
    }

    void gesture() {
        unlocked = true;
        resumeActive();
    }

    void pauseMenu(boolean open) {
        menu = open;
        if (open) pauseMain();
        else resumeActive();
    }

    void interlude(boolean browse) {
        interlude = true;
        browsing = browse;
        pauseMain();
        if (browse) resumeActive();
    }

    void endInterlude() {
        if (codex != null) codex.dispose();
        codex = null;
        interlude = browsing = false;
        fade = 0;
        fadeTime = .25f;
        levels();
        resumeActive();
    }

    private void pauseMain() {
        if (main != null && !completed) main.pause();
        if (outgoing != null) {
            outgoing.dispose();
            outgoing = null;
        }
    }

    void suspend() {
        suspended = true;
        pauseMain();
        if (codex != null) codex.pause();
    }

    void resume() {
        suspended = false;
        resumeActive();
    }

    private void resumeActive() {
        if (!unlocked || suspended) return;
        if (browsing) {
            if (codex == null) {
                codex = loader.open(Track.CODEX);
                if (codex == null) return;
                codex.setLooping(true);
                codex.setVolume(volume);
            }
            if (!codex.isPlaying()) codex.play();
        } else if (!blocked()) {
            if (requested != current) switchTrack();
            else if (main != null && !completed && !main.isPlaying()) main.play();
        }
    }

    @Override public void dispose() {
        if (main != null) main.dispose();
        if (outgoing != null) outgoing.dispose();
        if (codex != null) codex.dispose();
    }
}
