package com.epicness.ancientplace;

enum Pairing {
    DRAGON_PICKAXE("dragon-pickaxe", Card.DRAGON, "I was told there would be gold.",
        "The dragon thought it was being offered a hoard. It was being offered a job."),
    GOLEM_PICKAXE("golem-pickaxe", Card.GOLEM, "I’m the rock, not the miner",
        "It spent the whole shift waiting for the pickaxe to introduce itself as a coworker.");

    final String id, title, flavor;
    final Card creature;

    Pairing(String id, Card creature, String title, String flavor) {
        this.id = id;
        this.creature = creature;
        this.title = title;
        this.flavor = flavor;
    }

    String label() {
        return creature.name() + " × PICKAXE";
    }

    static Pairing of(Creature unit) {
        if (unit.equipment != Card.PICKAXE) return null;
        if (unit.type == Card.DRAGON) return DRAGON_PICKAXE;
        return unit.type == Card.GOLEM ? GOLEM_PICKAXE : null;
    }
}
