package com.epicness.ancientplace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.epicness.ancientplace.Rules.BAG_SIZE;

/** Keeps setup selections separate from the shuffled match bag. */
final class StartingBag {
    private final List<Card> cards = new ArrayList<>(BAG_SIZE);
    private final List<Card> choices = new ArrayList<>();
    private Side side;

    StartingBag() {
        choose(Side.SOUTH);
    }

    Side side() { return side; }
    int size() { return cards.size(); }
    int count(Card card) { return Collections.frequency(cards, card); }
    int choiceCount() { return choices.size(); }
    Card choice(int index) { return choices.get(index); }

    int choose(Side side) {
        if (this.side == side) return 0;
        this.side = side;
        int before = cards.size();
        cards.removeIf(card -> !card.matches(side));
        choices.clear();
        for (Card card : Card.values()) if (card.matches(side)) choices.add(card);
        return before - cards.size();
    }

    void clear() { cards.clear(); }

    void preset() {
        clear();
        cards.addAll(Faction.preset());
    }

    void add(Card card, boolean completed) {
        if (size() < BAG_SIZE && eligible(card, side, completed)) cards.add(card);
    }

    void remove(Card card) { cards.remove(card); }

    boolean valid(boolean completed) {
        return valid(cards, side, completed);
    }

    List<Card> forMatch(boolean completed) {
        return valid(completed) ? new ArrayList<>(cards) : null;
    }

    static boolean valid(List<Card> cards, Side side, boolean completed) {
        if (cards.size() != BAG_SIZE) return false;
        for (Card card : cards) if (!eligible(card, side, completed)) return false;
        return true;
    }

    private static boolean eligible(Card card, Side side, boolean completed) {
        return card != null && card.matches(side) && (!card.requiresCompletion || completed);
    }
}
