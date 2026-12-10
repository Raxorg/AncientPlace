package com.epicness.ancientplace;

/** The assigned worker reserves this position while walking and while mining. */
final class Mine {
    final float x, y;
    private final float workX, workY;
    Creature worker;
    private boolean working;

    Mine(Side side) {
        x = side.x - side.forwardY * 255 - side.forwardX * 175;
        y = side.y + side.forwardX * 255 - side.forwardY * 175;
        workX = side.x + (x - side.x) * .84f;
        workY = side.y + (y - side.y) * .84f;
    }

    boolean active() {
        return working && worker != null && worker.hp > 0 && worker.owner.alive();
    }

    boolean available() {
        return worker == null || worker.hp <= 0;
    }

    boolean blocksCampfire(float px, float py) {
        return Campfire.overlaps(px, py, x, y, 36) || Campfire.overlaps(px, py, workX, workY, Rules.FOOTPRINT);
    }

    void assign(Creature unit) {
        worker = unit;
        working = false;
    }

    void clear() {
        assign(null);
    }

    void step(Spacing spacing) {
        if (worker == null) return;
        if (worker.hp <= 0 || !worker.owner.alive()) {
            clear();
            return;
        }
        if (working) return;
        working = worker.walkTo(workX, workY, spacing, null);
        worker.facingLeft = x < worker.x;
    }
}
