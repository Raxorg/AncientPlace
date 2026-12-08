package com.epicness.ancientplace;

import java.util.Random;

import static com.epicness.ancientplace.Rules.*;
import static com.epicness.ancientplace.Side.*;

public class MatchChecks {
    public static void main(String[] args) {
        cycles();
        walls();
        cards();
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

    private static void cards() {
        Match m = new Match(new Random(39));
        Faction f = m.at(SOUTH);
        check(f.bag.size() == 25, "preset size");
        m.redraw();
        m.redraw();
        Card first = f.hand[0];
        m.redraw();
        check(m.redraws == 0 && f.hand[0] == first, "two mulligans");
        m.start();
        check(f.take(0) && f.gold == 4 - first.cost && !f.take(1), "pay once on pickup");
        advance(m, CYCLE);
        check(f.hand[0] != null && f.paid == first, "paid across reset");
        for (int i = 0; i < f.capacity(); i++) f.home.add(new Creature(f, Card.BIRD, 0, 0));
        f.place(999, 999);
        Creature last = f.home.get(f.capacity());
        check(last.x == SOUTH.x + HALF_WIDTH && last.y == SOUTH.y + HALF_HEIGHT, "clamp to wall");
        check(!f.take(0) && f.bag.size() == 25, "overflow blocks future purchases");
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
