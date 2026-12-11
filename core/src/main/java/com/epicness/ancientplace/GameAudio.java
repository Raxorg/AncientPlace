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

    enum Priority { LOCAL, BACKGROUND, DETAIL, FEATURE }

    enum Cue {
        CONFIRM("confirm", .82f, .90f), PLACE("place", .27f, .85f), EQUIP("equip", .70f, .9f),
        ROAD("road", .28f, .77f), HOLD("hold", .31f, .82f), NO_GOLD("gold", .35f, .82f), SLOT_FULL("full", .29f, .82f),
        PURCHASE("purchase", .49f, .94f), SLOT("slot", .43f, .9f), RESET("reset", .64f, .95f),
        WAVE("wave", 1.36f, .95f), CAPTURE("capture", 1.14f, .89f), DISCOVERY("discovery", 1.21f, 1),
        BIRD("bird", .36f, .22f, 93), FROG("frog", .48f, .24f, 57), FISH("fish", .44f, .24f, 66),
        GOLEM("golem", .68f, .28f, 51), CANNON("cannon", 1.20f, .40f, 0),
        IMPACT("impact", .14f, .18f, 1, 0, Priority.DETAIL),
        DEATH("combat-death", .28f, .22f, 1, 0, Priority.DETAIL),
        PICKAXE("pickaxe", 0.41f, 0.78f, 1, 0, Priority.LOCAL),
        MINE("mine", 0.52f, 0.2f, 3, 0, Priority.BACKGROUND),
        BUILD("build", 0.51f, 0.74f, 2, 0, Priority.LOCAL),
        DEMOLISH("demolish", 0.87f, 0.76f, 1, 0, Priority.LOCAL),
        HORSE("horse", 0.48f, 0.23f, 3, 33, Priority.BACKGROUND),
        STAG("stag", 0.41f, 0.19f, 2, 42, Priority.BACKGROUND),
        SPIDER("spider", 0.39f, 0.15f, 3, 60, Priority.BACKGROUND),
        DRAGON_WING("dragon-wing", 0.85f, 0.24f, 2, 72, Priority.BACKGROUND),
        AIRSHIP("airship", 1.04f, 0.19f, 2, 90, Priority.BACKGROUND),
        GRUMBLE("grumble", 0.67f, 0.36f, 1, 0, Priority.FEATURE),
        PROTEST("protest", 0.95f, 0.4f, 1, 0, Priority.FEATURE),
        TANTRUM("tantrum", 1.33f, 0.43f, 1, 0, Priority.FEATURE),
        INCIDENT("incident", 1.16f, 0.51f, 1, 0, Priority.FEATURE),
        MELEE("melee", 0.184f, 0.18f, 3, 0, Priority.DETAIL),
        HEAVY("heavy", 0.324f, 0.25f, 3, 0, Priority.DETAIL),
        VANISH("vanish", 0.426f, 0.235f, 3, 0, Priority.DETAIL),
        TOWER("tower", 0.28f, 0.21f, 2, 0, Priority.BACKGROUND),
        SENTINEL("sentinel", 0.36f, 0.235f, 2, 0, Priority.BACKGROUND),
        VENT("vent", 0.446f, 0.244f, 2, 0, Priority.BACKGROUND),
        PROJECTILE("projectile", 0.245f, 0.19f, 2, 0, Priority.DETAIL),
        WALL("wall", 0.59f, 0.34f, 2, 0, Priority.FEATURE),
        COLLAPSE("collapse", 1.97f, 0.55f, 1, 0, Priority.FEATURE),
        IGNITE("ignite", 0.788f, 0.64f, 1, 0, Priority.LOCAL),
        HEAL("heal", 0.566f, 0.155f, 1, 0, Priority.BACKGROUND),
        EMBERS("embers", 0.725f, 0.24f, 1, 0, Priority.BACKGROUND),
        PICKUP("pickup", 0.14f, 0.48f, 1, 0, Priority.LOCAL),
        RETURN("return", 0.221f, 0.5f, 1, 0, Priority.LOCAL),
        BLOCKED("blocked", 0.222f, 0.63f, 1, 0, Priority.LOCAL),
        SELECT("select", 0.158f, 0.43f, 1, 0, Priority.LOCAL);

        final String file;
        final float seconds, gain;
        final int takes, repeatTicks;
        final Priority priority;

        Cue(String file, float seconds, float gain) {
            this(file, seconds, gain, 1, 0, Priority.LOCAL);
        }

        Cue(String file, float seconds, float gain, int repeatTicks) {
            this(file, seconds, gain, 3, repeatTicks, repeatTicks > 0 ? Priority.BACKGROUND : Priority.FEATURE);
        }

        Cue(String file, float seconds, float gain, int takes, int repeatTicks, Priority priority) {
            this.priority = priority;
            this.file = file;
            this.seconds = seconds;
            this.gain = gain;
            this.takes = takes;
            this.repeatTicks = repeatTicks;
        }

        boolean combatDetail() {
            return priority == Priority.DETAIL;
        }

        boolean background() {
            return priority == Priority.BACKGROUND || combatDetail();
        }
    }

    private static final int FIELD_VOICES = 4;
    private final Preferences preferences = Gdx.app.getPreferences("ancient-war-audio");
    private final boolean browser = Gdx.app.getType() == ApplicationType.WebGL;
    private final Random variations = new Random();
    private final Sound[][] banks = new Sound[Cue.values().length][];
    private final int[] lastTake = new int[Cue.values().length];
    private final List<Voice> voices = new ArrayList<>();
    private final int[] volume = new int[Channel.values().length];
    private final boolean[] mute = new boolean[Channel.values().length];
    final Soundtrack score = new Soundtrack(GameAudio::openMusic, !browser, Gdx.app.getType() == ApplicationType.Desktop);
    private float listenerX, listenerY, hearingRange = 650;
    private boolean unlocked = !browser, paused, interlude;
    private final int[] nextWall = new int[Side.ALL.length];
    private final boolean[] cannonSiege = new boolean[Side.ALL.length];
    private int nextLaunch, nextMine;
    private boolean chestWave;
    private Creature complaint, incident;
    private boolean localComplaint, localIncident;

    private static Music openMusic(Soundtrack.Track track) {
        try {
            return Gdx.audio.newMusic(Gdx.files.internal("audio/music/" + track.file + ".wav"));
        } catch (RuntimeException unavailable) {
            Gdx.app.error("Audio", "Could not load " + track.file, unavailable);
            return null;
        }
    }

    GameAudio() {
        for (Channel channel : Channel.values()) {
            volume[channel.ordinal()] = MathUtils.clamp(preferences.getInteger(channel.key + "-volume", channel.initialVolume), 0, 100);
            mute[channel.ordinal()] = preferences.getBoolean(channel.key + "-mute", false);
        }
        score.volume(gain(Channel.MUSIC));
        for (Cue cue : Cue.values()) {
            Sound[] takes = banks[cue.ordinal()] = new Sound[cue.takes];
            for (int i = 0; i < takes.length; i++) {
                String file = cue.file + (i == 0 ? "" : "-" + (i + 1));
                try {
                    takes[i] = Gdx.audio.newSound(Gdx.files.internal("audio/sfx/" + file + ".wav"));
                } catch (RuntimeException unavailable) {
                    Gdx.app.error("Audio", "Could not load " + file, unavailable);
                }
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
        score.volume(gain(Channel.MUSIC));
        for (Voice voice : voices) voice.sound.setVolume(voice.id, cueGain(voice.cue) * voice.gain);
    }

    boolean needsGesture() {
        return !unlocked;
    }

    // Called in the input callback so browser media playback can use the trusted gesture.
    void gesture() {
        if (!browser || paused) return;
        unlocked = true;
        score.gesture();
    }

    void beginInterlude(boolean browse) {
        interlude = true;
        score.interlude(browse);
        for (int i = voices.size() - 1; i >= 0; i--) stopVoice(i);
    }

    void endInterlude() {
        interlude = false;
        score.endInterlude();
    }

    void update(float delta) {
        if (paused) return;
        for (int i = voices.size() - 1; i >= 0; i--) {
            Voice voice = voices.get(i);
            voice.remaining -= delta;
            if (voice.remaining <= 0) voices.remove(i);
        }
        score.update(delta);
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
        chestWave = newChests;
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
            case HORSE: cue = Cue.HORSE; break;
            case STAG: cue = Cue.STAG; break;
            case SPIDER: cue = Cue.SPIDER; break;
            case DRAGON: cue = Cue.DRAGON_WING; break;
            case AIRSHIP: cue = Cue.AIRSHIP; break;
            default: return;
        }
        if (unit.nextMovementCue == 0) {
            unit.nextMovementCue = tick + 1 + variations.nextInt(Rules.HZ);
            return;
        }
        unit.nextMovementCue = tick + cue.repeatTicks + variations.nextInt(Rules.HZ);
        positional(cue, unit.x, unit.y, cue.gain);
    }

    @Override
    public void cannonShot(Creature unit) {
        positional(Cue.CANNON, unit.x, unit.y, Cue.CANNON.gain);
    }

    @Override
    public void launched(Card source, float x, float y, int tick) {
        if (tick < nextLaunch || proximity(x, y) < .18f) return;
        nextLaunch = tick + 4;
        Cue cue = source == Card.AIRSHIP ? Cue.VENT : source == Card.SENTINEL ? Cue.SENTINEL : Cue.TOWER;
        positional(cue, x, y, cue.gain);
    }

    @Override
    public void siegeCannon(Creature unit) {
        // Wait for simultaneous wall damage to resolve before choosing the sound.
        cannonSiege[unit.road.to.ordinal()] = true;
    }

    @Override
    public void wallDamaged(Faction faction, boolean player, int tick) {
        Side side = faction.side;
        int i = side.ordinal();
        boolean cannon = cannonSiege[i];
        cannonSiege[i] = false;
        if (!faction.alive()) {
            if (player) play(Cue.COLLAPSE);
            else positional(Cue.COLLAPSE, side.x, side.y, Cue.COLLAPSE.gain);
        } else if (tick >= nextWall[i]) {
            nextWall[i] = tick + 10;
            Cue cue = cannon ? Cue.CANNON : Cue.WALL;
            positional(cue, side.x, side.y, cue.gain);
        }
    }

    static Cue damageCue(Match.Hit hit, boolean lethal) {
        if (hit == Match.Hit.UNKNOWN) return lethal ? Cue.DEATH : Cue.IMPACT;
        if (lethal) return Cue.VANISH;
        if (hit == Match.Hit.PROJECTILE) return Cue.PROJECTILE;
        return hit == Match.Hit.HEAVY ? Cue.HEAVY : Cue.MELEE;
    }

    @Override
    public void creatureHit(Creature unit, Match.Hit hit) {
        if (unit.hp <= 0) return;
        Cue cue = damageCue(hit, false);
        positional(cue, unit.x, unit.y, cue.gain);
    }

    @Override
    public void creatureKilled(Creature unit, Match.Hit hit) {
        Cue cue = damageCue(hit, true);
        positional(cue, unit.x, unit.y, cue.gain);
    }

    @Override
    public void campHealed(Campfire fire, int tick) {
        if (tick < fire.nextHealCue) return;
        fire.nextHealCue = tick + 4 * Rules.HZ;
        positional(Cue.HEAL, fire.x, fire.y, Cue.HEAL.gain);
    }

    @Override
    public void campExpired(Campfire fire) {
        positional(Cue.EMBERS, fire.x, fire.y, Cue.EMBERS.gain);
    }

    void newMatch() {
        nextLaunch = nextMine = 0;
        for (int i = 0; i < nextWall.length; i++) {
            nextWall[i] = 0;
            cannonSiege[i] = false;
        }
        complaint = incident = null;
    }

    @Override
    public void frustration(Creature unit, boolean popped, boolean player) {
        if (popped) {
            complaint = null;
            if (prefer(unit, player, incident, localIncident)) {
                incident = unit;
                localIncident = player;
            }
        } else if (unit.type == Card.DRAGON && incident == null && prefer(unit, player, complaint, localComplaint)) {
            complaint = unit;
            localComplaint = player;
        }
    }

    private boolean prefer(Creature candidate, boolean local, Creature previous, boolean previousLocal) {
        float near = proximity(candidate.x, candidate.y);
        if (near < .13f) return false;
        if (previous == null || local != previousLocal) return previous == null || local;
        return near > proximity(previous.x, previous.y);
    }

    // Use simulation ticks so pauses cannot advance a delayed complaint. The entire
    // tick must resolve before we know whether another pairing opened a discovery.
    void afterTick(Match match) {
        if (match.finished || match.discovery() != null) {
            complaint = incident = null;
            return;
        }
        int tick = match.ticks;
        if (incident != null) {
            positional(Cue.INCIDENT, incident.x, incident.y, Cue.INCIDENT.gain);
            incident = null;
        }
        if (complaint != null && (complaint.removed || complaint.hp <= 0 || !complaint.owner.alive())) complaint = null;
        if (complaint != null && tick % Rules.CYCLE >= (chestWave ? 45 : 30)) {
            Creature dragon = complaint;
            complaint = null;
            Cue cue = dragon.frustration == 1 ? Cue.GRUMBLE : dragon.frustration == 2 ? Cue.PROTEST : Cue.TANTRUM;
            if (cue != Cue.TANTRUM || variations.nextBoolean()) positional(cue, dragon.x, dragon.y, cue.gain);
        }
        // Sample a downstroke of the same sine used by Battlefield, away from the deal.
        if (tick < nextMine || tick % Rules.CYCLE < 45 || Math.sin(tick * .23f) > -.99) return;
        Mine nearest = null;
        float best = .16f;
        for (Faction faction : match.factions) {
            Mine mine = faction.mine;
            if (!mine.active()) continue;
            float near = proximity(mine.x, mine.y);
            if (near > best) {
                best = near;
                nearest = mine;
            }
        }
        if (nearest != null) {
            positional(Cue.MINE, nearest.x, nearest.y, Cue.MINE.gain);
            nextMine = tick + 2 * Rules.HZ;
        }
    }

    private float proximity(float x, float y) {
        float dx = x - listenerX, dy = y - listenerY;
        return 1 - (float)Math.sqrt(dx * dx + dy * dy) / hearingRange;
    }

    private void positional(Cue cue, float x, float y, float level) {
        float near = proximity(x, y);
        if (near > 0) play(cue, level * near * near, MathUtils.clamp((x - listenerX) / hearingRange, -.7f, .7f), true);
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
                    if ((cue == Cue.DEATH || cue == Cue.VANISH) && voice.cue != Cue.DEATH && voice.cue != Cue.VANISH) {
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
        int take = chooseTake(variations, takes.length, lastTake[cue.ordinal()] - 1);
        Sound sound = takes[take];
        if (sound == null) return;
        long id = sound.play(mixed, 1, pan);
        if (id >= 0) {
            lastTake[cue.ordinal()] = take + 1;
            voices.add(new Voice(cue, sound, id, level, positional));
        }
    }

    static int chooseTake(Random random, int count, int previous) {
        if (count == 1) return 0;
        if (previous < 0) return random.nextInt(count);
        int next = random.nextInt(count - 1);
        return next >= previous ? next + 1 : next;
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
        score.suspend();
        for (int i = voices.size() - 1; i >= 0; i--) stopVoice(i);
    }

    void resume() {
        paused = false;
        score.resume();
    }

    @Override
    public void dispose() {
        score.dispose();
        for (Sound[] bank : banks) {
            for (Sound sound : bank) if (sound != null) sound.dispose();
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
