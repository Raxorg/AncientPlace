package com.epicness.ancientplace;

/** The live result of resolving a held card against a release point. */
final class Placement {
    enum Status { VALID, OUTSIDE, GOLD, HOUSING, SITE, TARGET, BLOCKED }

    final Status status;
    final float x, y;
    final Site site;
    final Creature target;

    Placement(Status status, float x, float y, Site site, Creature target) {
        this.status = status;
        this.x = x;
        this.y = y;
        this.site = site;
        this.target = target;
    }

    boolean legal() { return status == Status.VALID; }
}
