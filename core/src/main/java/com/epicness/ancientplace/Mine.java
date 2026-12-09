package com.epicness.ancientplace;

/** The assigned worker reserves this position while walking and while mining. */
final class Mine {
    final float x, y;
    private final float workX, workY;
    Creature worker;
    private boolean working;

    Mine(Side side) {
        x = side.x - side.forwardY * 335 + side.forwardX * 145;
        y = side.y + side.forwardX * 335 + side.forwardY * 145;
        workX = side.x + (x - side.x) * .88f;
        workY = side.y + (y - side.y) * .88f;
    }

    boolean active() {
        return working && worker != null && worker.hp > 0 && worker.owner.alive();
    }

    boolean available() {
        return worker == null || worker.hp <= 0;
    }

    void assign(Creature unit) {
        worker = unit;
        working = false;
    }

    void clear() {
        assign(null);
    }

    void step() {
        if (worker == null) return;
        if (worker.hp <= 0 || !worker.owner.alive()) {
            clear();
            return;
        }
        if (working) return;
        float dx = workX - worker.x, dy = workY - worker.y;
        float distance = (float)Math.sqrt(dx * dx + dy * dy);
        float step = (float)worker.type.speed / Rules.HZ;
        if (distance <= step) {
            worker.x = workX;
            worker.y = workY;
            working = true;
        } else {
            worker.x += dx * step / distance;
            worker.y += dy * step / distance;
        }
        worker.facingLeft = x < worker.x;
    }
}
