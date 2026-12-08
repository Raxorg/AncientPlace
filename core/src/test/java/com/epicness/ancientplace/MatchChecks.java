package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

public class MatchChecks {
    public static void main(String[] args) {
        cycles();
        walls();
        System.out.println("Match checks passed");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void advance(Match m, int ticks) {
        for (int i = 0; i < ticks; i++) m.step();
    }

    private static void cycles() {
        Match m = new Match(new Random(39));
        advance(m, CYCLE);
        check(m.ticks == 0, "opening waits");
        m.start();
        advance(m, CYCLE - 1);
        for (Faction f : m.factions) check(f.gold == 4, "opening gold");
        m.step();
        for (Faction f : m.factions) check(f.gold == 8, "shared payday");
        advance(m, LIMIT);
        check(m.finished && m.winner == null && m.ticks == LIMIT, "ten minute tie");
        check(m.at(SOUTH).gold == 100, "no 26th payday");
    }

    private static void walls() {
        for (int count = 3; count <= 4; count++) {
            Match m = new Match(new Random(39));
            m.start();
            for (int i = 0; i < count; i++) m.factions[i].incoming = 111;
            m.step();
            check(m.finished && m.winner == (count == 3 ? m.at(EAST) : null), "simultaneous hits");
        }
    }
}
