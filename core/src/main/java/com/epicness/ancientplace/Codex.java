package com.epicness.ancientplace;

import java.util.EnumSet;

final class Codex {
    interface Storage {
        boolean contains(String id);
        void save(String id);
    }

    private final EnumSet<Pairing> found = EnumSet.noneOf(Pairing.class);
    private final Storage storage;

    Codex(Storage storage) {
        this.storage = storage;
        if (storage == null) return;
        for (Pairing pairing : Pairing.values()) {
            if (storage.contains(pairing.id)) found.add(pairing);
        }
    }

    boolean unlock(Pairing pairing) {
        if (!found.add(pairing)) return false;
        if (storage != null) storage.save(pairing.id);
        return true;
    }

    boolean discovered(Pairing pairing) {
        return found.contains(pairing);
    }

    int hidden() {
        return Pairing.values().length - found.size();
    }
}
