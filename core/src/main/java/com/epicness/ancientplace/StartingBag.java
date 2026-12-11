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
        if (side == Side.NORTH) Collections.replaceAll(cards, Card.HOUSE, Card.LODGE);
        else Collections.replaceAll(cards, Card.LODGE, Card.HOUSE);
        if (side == Side.SOUTH) Collections.replaceAll(cards, Card.HORSE, Card.STAG);
        else Collections.replaceAll(cards, Card.STAG, Card.HORSE);
        cards.removeIf(card -> !available(card, side));
        choices.clear();
        for (Card card : Card.values()) if (available(card, side)) choices.add(card);
        return before - cards.size();
    }

    void clear() { cards.clear(); }

    void preset(boolean completed) {
        clear();
        cards.addAll(Faction.preset());
        cards.replaceAll(card -> card.forSide(side));
        if (side == Side.NORTH) {
            cards.removeIf(card -> card == Card.HOUSE);
            Collections.addAll(cards, Card.LODGE, Card.BIRD, Card.FISH, Card.FROG);
        }
        for (Card card : choices) {
            if (card.faction == null || card == Card.LODGE || card == Card.STAG || !eligible(card, side, completed)) continue;
            cards.remove(card.requiresCompletion ? Card.TREE : Card.SWORD);
            cards.add(card);
        }
    }

    int removeLockedCards() {
        int before = size();
        cards.removeIf(card -> card.requiresCompletion);
        return before - size();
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
        return card != null && available(card, side) && (!card.requiresCompletion || completed);
    }

    private static boolean available(Card card, Side side) {
        return card.matches(side) && card.forSide(side) == card && !(side == Side.NORTH && card == Card.HOUSE);
    }
}
