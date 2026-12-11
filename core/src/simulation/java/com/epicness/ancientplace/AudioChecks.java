package com.epicness.ancientplace;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Soundtrack.Track.*;

/** Audio contracts without a screen, a mixer device or elapsed wall time. */
final class AudioChecks {
    private static void check(boolean value, String rule) {
        if (!value) throw new AssertionError(rule);
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static final class Stream {
        final Soundtrack.Track track;
        boolean playing, loop, disposed;
        int starts, seeks;
        float volume, position;
        Music.OnCompletionListener listener;

        final Music music = stub(Music.class, (proxy, method, args) -> {
            check(!disposed, "access after dispose");
            switch (method.getName()) {
                case "play": playing = true; starts++; break;
                case "pause": playing = false; break;
                case "isPlaying": return playing;
                case "setLooping": loop = (boolean)args[0]; break;
                case "setVolume": volume = (float)args[0]; break;
                case "setPosition": position = (float)args[0]; seeks++; break;
                case "getPosition": return position;
                case "setOnCompletionListener": listener = (Music.OnCompletionListener)args[0]; break;
                case "dispose": disposed = true; playing = false; break;
                default: throw new AssertionError(method);
            }
            return null;
        });

        Stream(Soundtrack.Track track) { this.track = track; }
    }

    private static final class Player implements Soundtrack.Loader {
        Stream current;
        int loads;

        public Music open(Soundtrack.Track track) {
            check(new File("assets/audio/music/" + track.file + ".wav").isFile(), track.file);
            current = new Stream(track);
            loads++;
            return current.music;
        }
    }

    private static void music() {
        Player player = new Player();
        Soundtrack score = new Soundtrack(player, false, true);
        score.volume(.45f);
        score.welcome();
        check(player.loads == 0, "browser awaits gesture");
        score.gesture();
        check(player.current.track == WELCOME && player.current.loop, "welcome");
        score.setup();
        score.update(.5f);
        score.opening();
        score.update(.5f);
        check(player.current.track == SETUP && player.current.volume == .225f, "quiet opening hand");
        score.battle(0);
        Stream battle = player.current;
        score.pauseMenu(true);
        score.interlude(true);
        check(!battle.playing && player.current.track == CODEX && player.current.playing, "Codex over pause");
        score.endInterlude();
        score.gesture();
        check(!battle.playing && player.current.disposed, "menu still blocks resume");
        score.pauseMenu(false);
        check(battle.playing, "resume battle");
        score.interlude(false);
        score.suspend();
        score.resume();
        check(!battle.playing, "discovery stays quiet");
        score.endInterlude();
        check(battle.playing, "resume after last discovery");
        battle.position = 4;
        score.battle(6 * HZ);
        score.battle(6 * HZ + 1);
        check(battle.seeks == 1 && battle.position == 6, "bounded drift correction");
        int before = player.loads;
        for (int i = 0; i < 25; i++) {
            score.battle(i * CYCLE + CYCLE - 1);
            Soundtrack.Track expected = i < 2 ? KINGDOM : i < 5 ? BRASS : i < 9 ? SIEGE :
                i < 12 ? BRASS : i < 14 ? KINGDOM : i < 18 ? SIEGE : i < 21 ? BRASS : SIEGE;
            check((i < 2 ? battle : player.current).track == expected, "cycle " + i);
            score.update(.5f);
        }
        check(player.loads == before + 7, "eight movements");
        Match m = new Match(new Random(44), false);
        for (Soundtrack.Track result : new Soundtrack.Track[]{VICTORY, DEFEAT, DRAW}) {
            Faction winner = result == DRAW ? null : result == VICTORY ? m.player : m.at(Side.WEST);
            score.finish();
            score.update(.6f);
            check(player.current.volume == 0, "fade before results");
            score.results(winner, m.player);
            Stream ending = player.current;
            check(ending.track == result && !ending.loop, "outcome " + result);
            ending.playing = false;
            ending.listener.onCompletion(ending.music);
            score.results(winner, m.player);
            score.pauseMenu(true);
            score.suspend();
            score.resume();
            score.pauseMenu(false);
            score.gesture();
            check(player.current == ending && ending.starts == 1, "ending stays silent");
            score.setup();
            score.battle(0);
            score.update(.5f);
        }
        score.dispose();
    }

    private static final List<String> played = new ArrayList<>();

    private static GameAudio mixer() {
        Preferences preferences = stub(Preferences.class, (p, method, a) -> a[1]);
        Gdx.app = stub(Application.class, (p, method, a) -> {
            if (method.getName().equals("getType")) return Application.ApplicationType.Desktop;
            if (method.getName().equals("getPreferences")) return preferences;
            throw new AssertionError(method);
        });
        Gdx.files = stub(Files.class, (p, method, a) -> new FileHandle("assets/" + a[0]));
        Gdx.audio = stub(Audio.class, (p, method, a) -> {
            FileHandle file = (FileHandle)a[0];
            check(file.exists(), file.path());
            return stub(Sound.class, (sound, call, args) -> {
                if (call.getName().equals("play")) {
                    played.add(file.nameWithoutExtension());
                    return (long)played.size();
                }
                return null;
            });
        });
        return new GameAudio();
    }

    private static void expect(String name) {
        check(played.size() == 1 && played.get(0).startsWith(name), name + " vs " + played);
        played.clear();
    }

    private static void wallEffects(GameAudio audio) {
        played.clear();
        audio.newMatch();
        Match match = new Match(new Random(91), false);
        match.events = audio;
        match.started = true;
        Faction enemy = match.at(Side.NORTH);
        Road road = match.player.lanes[1];
        float along = road.length - 70;
        Creature cannon = new Creature(match.player, Card.CANNON, road.x(along), road.y(along));
        cannon.enter(road);
        cannon.distance = along;
        match.combat.marching.add(cannon);
        audio.listenAt(0, enemy.side.y - 210, 1);
        match.step();
        expect("cannon");
        check(enemy.hp == WALL, "firing a ranged siege cue does not hit the wall");
        while (enemy.hp == WALL) {
            check(match.ticks < 12, "wall shot arrives");
            match.step();
            if (enemy.hp == WALL) check(played.isEmpty(), "no wall cue during flight");
        }
        expect("wall");
        enemy.incoming = 1;
        match.step();
        check(played.isEmpty(), "nearby impacts coalesce on the same wall");
        enemy.incoming = WALL;
        match.step();
        expect("collapse");
    }

    private static void effects(GameAudio audio) {
        Match m = new Match(new Random(91), false);
        m.events = audio;
        m.started = true;
        Creature unit = new Creature(m.player, Card.GOLEM, 0, 0);
        Creature target = new Creature(m.at(Side.NORTH), Card.DRAGON, 0, 0);
        unit.setSpawn(0, 0);
        target.setSpawn(0, 0);
        unit.windup(target, null, target.x, target.y);
        check(played.isEmpty(), "no sound at melee windup");
        for (int i = 0; i < LUNGE_WINDUP; i++) unit.beginTick();
        unit.resolveStrike(audio);
        expect("heavy");
        audio.update(1);
        new Projectile(m.player, target, 1, 300, 0, 0).advance(audio);
        expect("projectile");
        new Projectile(m.player, target, 100, 300, 0, 0).advance(audio);
        expect("vanish");
        new Projectile(m.player, target, 1, 300, 0, 0).advance(audio);
        check(played.isEmpty(), "no hit after death");
        audio.update(2);
        for (int i = 0; i < 4; i++) audio.launched(Card.TOWER, 0, 0, 10 * i);
        check(played.size() == 3, "reserve fourth positional voice");
        audio.cannonShot(unit);
        check(played.size() == 4, "reserved shot");
        audio.play(GameAudio.Cue.ROAD);
        check(played.size() == 5, "local order outside positional budget");
        played.clear();
        audio.update(2);
        Creature dragon = new Creature(m.player, Card.DRAGON, 0, 0);
        dragon.setSpawn(0, 0);
        dragon.frustration = 1;
        audio.frustration(dragon, false, true);
        audio.marketReset(true);
        expect("wave");
        m.ticks = CYCLE + 30;
        audio.afterTick(m);
        check(played.isEmpty(), "leave space for chest wave");
        m.ticks += 15;
        audio.afterTick(m);
        expect("grumble");
        audio.frustration(dragon, false, true);
        dragon.removed = true;
        audio.afterTick(m);
        check(played.isEmpty(), "removed dragon stays silent");
        audio.listenAt(m.player.side.x, m.player.side.y, 1);
        m.player.incoming = WALL;
        m.step();
        expect("collapse");
        m.step();
        check(played.isEmpty(), "one collapse per fallen castle");
        check(BattleScreen.releaseCue(Card.CAMP, Placement.Status.VALID, true) == GameAudio.Cue.IGNITE, "camp cue");
        check(BattleScreen.releaseCue(Card.FROG, Placement.Status.OUTSIDE, false) == null, "discarded hand");
        check(BattleScreen.releaseCue(Card.HOUSE, Placement.Status.SITE, true) == GameAudio.Cue.BLOCKED, "invalid site");
        Random rng = new Random(5);
        int last = -1;
        for (int i = 0; i < 100; i++) {
            int next = GameAudio.chooseTake(rng, 3, last);
            check(next >= 0 && next < 3 && next != last, "no repeated take");
            last = next;
        }
        Match a = new Match(new Random(77)), b = new Match(new Random(77));
        a.events = audio;
        audio.newMatch();
        a.start();
        b.start();
        for (int i = 0; i < CYCLE * 3; i++) {
            a.step();
            audio.afterTick(a);
            audio.update(1f / HZ);
            b.step();
        }
        check(a.random.nextLong() == b.random.nextLong(), "audio never consumes match randomness");
    }

    public static void main(String[] args) {
        music();
        GameAudio audio = mixer();
        try {
            effects(audio);
            wallEffects(audio);
        } finally {
            audio.dispose();
            Gdx.app = null;
            Gdx.audio = null;
            Gdx.files = null;
        }
        System.out.println("Audio checks passed: sequence, interruptions, results, cue selection, assets and voice limits");
    }
}
