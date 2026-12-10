package com.epicness.ancientplace;

final class CardFixture {
    static boolean lift(Faction faction, Card card) {
        faction.hand[0] = card;
        return faction.take(0);
    }

    private CardFixture() {}
}
