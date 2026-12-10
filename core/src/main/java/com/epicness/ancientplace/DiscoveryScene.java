package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;

import static com.epicness.ancientplace.Art.*;

/** Presentation clock for one incident. Match ticks are stopped for its entire lifetime. */
final class DiscoveryScene {
    private static final float PAN = .58f, ANIMATION = .78f, REVEAL = 1.96f, ZOOM = .68f;
    private final Discovery incident;
    private final float startX, startY, startZoom;
    private final Color shade = new Color(0, 0, 0, 0);
    private float elapsed;

    DiscoveryScene(Discovery incident, OrthographicCamera camera) {
        this.incident = incident;
        startX = camera.position.x;
        startY = camera.position.y;
        startZoom = camera.zoom;
    }

    void advance(float delta, OrthographicCamera camera, GameAudio audio) {
        float previous = elapsed;
        elapsed = Math.min(REVEAL, elapsed + Math.min(delta, .1f));
        if (previous < PAN && elapsed >= PAN) audio.play(GameAudio.Cue.DISCOVERY);
        float move = Interpolation.smooth.apply(Math.min(1, elapsed / PAN));
        camera.position.set(MathUtils.lerp(startX, incident.x, move), MathUtils.lerp(startY, incident.y, move), 0);
        camera.zoom = MathUtils.lerp(startZoom, ZOOM, move);
    }

    boolean ready() {
        return elapsed >= REVEAL;
    }

    void drawWorld(Art art, OrthographicCamera camera) {
        float animation = MathUtils.clamp((elapsed - PAN) / ANIMATION, 0, 1);
        shade.a = .76f * Math.min(1, elapsed / PAN);
        float halfWidth = camera.viewportWidth * camera.zoom / 2;
        float halfHeight = camera.viewportHeight * camera.zoom / 2;
        art.shapes.filledRectangle(camera.position.x - halfWidth, camera.position.y - halfHeight,
            2 * halfWidth, 2 * halfHeight, shade);

        float facing = incident.facingLeft ? -1 : 1;
        float size = 42 + 42 * Math.min(1, elapsed / PAN);
        float lift = incident.lift + 19 * MathUtils.sin(animation * MathUtils.PI);
        Color tint = art.factionColor(incident.side);
        art.opacity = 1 - .38f * animation;
        float centerY = incident.y + lift;
        if (incident.pairing.creature == Card.DRAGON) {
            centerY = art.dragon(incident.x, incident.y - size * .4f, lift, size, incident.goofy, facing, tint);
        } else art.cardIcon(incident.pairing.creature, incident.x, centerY, size, tint);
        art.equippedTool(Card.PICKAXE, incident.x, centerY, size, facing, -facing * animation * 85, tint);
        if (animation > 0 && animation < 1) {
            art.opacity = MathUtils.sin(animation * MathUtils.PI);
            art.fittedIcon(art.sparkle, incident.x, incident.y + 16, 53 + 110 * animation, GOLD);
        }
        art.opacity = 1;
    }

    void drawEntry(Art art, float highlight) {
        if (!ready()) return;
        Pairing pairing = incident.pairing;
        art.panel(640, 142, 770, 182, GOLD);
        art.fittedIcon(art.book, 337, 189, 39, GOLD);
        art.heading(pairing.label(), 640, 203, GOLD, 1.05f);
        art.heading(CodexView.title(pairing), 640, 164, PAPER, 1.95f);
        art.paragraph(pairing.flavor, 640, 118, 665, PAPER, 1.14f);
        Color hint = highlight == 0 ? GOLD : highlight < .2f ? PAPER : Color.WHITE;
        art.label("Click or press Enter to continue", 640, 81, hint, 1.02f);
    }
}
