package com.epicness.ancientplace;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import space.earlygrey.shapedrawer.ShapeDrawer;

import java.util.List;

import static com.epicness.ancientplace.Art.GOLD;
import static com.epicness.ancientplace.Art.PAPER;

/** Short world-space accents with deterministic variation independent of match rolls. */
final class BattleEffectView {
    private static final int EMBER_FIRES = 8;
    private static final Color STONE = Color.valueOf("b7aab0"), DUST = Color.valueOf("aa9286"),
        HEAL = Color.valueOf("bcf3aa"), EMBER = Color.valueOf("ffab62");
    private final Art art;
    private final ShapeDrawer shapes;
    private final Color tint = new Color();
    private float stroke;

    BattleEffectView(Art art) {
        this.art = art;
        shapes = art.shapes;
    }

    void draw(List<BattleEffects.Effect> effects, float tick, float scale) {
        stroke = Math.min(2.8f, scale);
        for (BattleEffects.Effect effect : effects) {
            float p = effect.progress(tick);
            if (p < 0 || p >= 1) continue;
            float fade = (1 - p) * (1 - .35f * p);
            float x = effect.x, y = effect.y;
            Color faction = effect.side == null ? GOLD : art.factionColor(effect.side);
            switch (effect.kind) {
                case IMPACT: case RANGED_IMPACT:
                    boolean wide = effect.kind == BattleEffects.Kind.RANGED_IMPACT;
                    rays(effect, p, fade, wide);
                    if (wide) ring(x, y, 8 + 23 * p, faction, fade * .85f, 1);
                    break;
                case WALL_HIT: case COLLAPSE:
                    boolean collapse = effect.kind == BattleEffects.Kind.COLLAPSE;
                    chips(effect, p, fade, collapse);
                    if (collapse) {
                        for (int i = 0; i < 3; i++) {
                            ring(x + (i - 1) * 18 * p, y - 6 + i * 4, 8 + (28 + 8 * i) * p,
                                DUST, fade * .75f, 1.35f);
                        }
                    } else if (effect.ranged) ring(x, y, 6 + 24 * p, STONE, fade * .7f, 1);
                    break;
                case PLACE:
                    ring(x, y, 4 + 24 * (1 - p) * (1 - p), faction, fade, 1.4f);
                    break;
                case EQUIP:
                    arc(x, y + 3 * p, 15 + 9 * p, .1f + p, 1.25f, PAPER, fade);
                    arc(x, y + 3 * p, 15 + 9 * p, MathUtils.PI + .1f + p, 1.25f, faction, fade);
                    break;
                case HEAL:
                    arc(x, y - 9 + 21 * p, 9 + 5 * p, .28f, 2.58f, HEAL, fade);
                    break;
                case CHEST:
                    ring(x, y, 16 + 53 * p, faction, fade, 2.3f);
                    for (int i = 0; i < 3; i++) {
                        float angle = i * MathUtils.PI2 / 3 + variation(effect.seed, 7);
                        ray(x, y, angle, 5 + 51 * (1 - p), 12 + 5 * (1 - p), GOLD, fade, 2);
                    }
                    break;
                case RESTOCK:
                    glints(effect, p, fade);
                    break;
                case DEATH_DOTS:
                    for (int i = 0, count = 2 + (effect.seed & 1); i < count; i++) {
                        float dx = (variation(effect.seed, i) - .5f) * 30;
                        shapes.filledCircle(x + dx * p, y + (8 + i * 4) * p, stroke * 1.45f, alpha(faction, fade));
                    }
                    break;
            }
        }
    }

    void embers(List<Campfire> fires, float tick, float scale) {
        for (int i = 0; i < Math.min(EMBER_FIRES, fires.size()); i++) {
            Campfire fire = fires.get(i);
            int seed = Float.floatToIntBits(fire.x) ^ Float.floatToIntBits(fire.y);
            for (int dot = 0; dot < 3; dot++) {
                float p = (tick / 25 + dot / 3f + variation(seed, 0)) % 1;
                float dx = (variation(seed, dot + 1) - .5f) * (9 + 12 * p);
                shapes.filledCircle(fire.x + dx, fire.y + 6 + 27 * p, Math.min(3, scale) * (1.5f - .8f * p),
                    alpha(EMBER, MathUtils.sin(MathUtils.PI * p) * .9f));
            }
        }
    }

    private void rays(BattleEffects.Effect effect, float p, float fade, boolean wide) {
        int count = 3 + (effect.seed % 3 + 3) % 3;
        for (int i = 0; i < count; i++) {
            float angle = angle(effect.seed, i, count);
            float radius = (wide ? 25 : 17) * p * (.65f + variation(effect.seed, i + 11) * .55f);
            ray(effect.x, effect.y, angle, 2 + radius, (wide ? 9 : 6) * (1 - .6f * p), PAPER, fade, 1.2f);
        }
    }

    private void chips(BattleEffects.Effect effect, float p, float fade, boolean collapse) {
        int count = collapse ? 10 : 5;
        for (int i = 0; i < count; i++) {
            float angle = angle(effect.seed, i, count);
            float spread = collapse ? 65 : 29;
            float x = effect.x + MathUtils.cos(angle) * spread * p;
            float y = effect.y + (8 + MathUtils.sin(angle) * .5f * spread) * p - (collapse ? 28 : 17) * p * p;
            ray(x, y, angle + 3 * p, 0, 4 + variation(effect.seed, i + 13) * 5, STONE, fade, collapse ? 2.3f : 1.7f);
        }
    }

    private void glints(BattleEffects.Effect effect, float p, float fade) {
        int count = 2 + (effect.seed & 1);
        for (int i = 0; i < count; i++) {
            float x = effect.x - 143 + (286f / (count - 1)) * i + 37 * p;
            float y = effect.y + MarketStall.ROOF_Y + 4;
            ray(x, y, 0, 0, 13 + 24 * p, GOLD, fade, 2.5f);
        }
    }

    private void ray(float x, float y, float angle, float start, float length, Color color, float fade, float width) {
        float dx = MathUtils.cos(angle), dy = MathUtils.sin(angle);
        shapes.line(x + dx * start, y + dy * start, x + dx * (start + length), y + dy * (start + length),
            alpha(color, fade), width * stroke);
    }

    private void ring(float x, float y, float radius, Color color, float fade, float width) {
        shapes.setColor(alpha(color, fade));
        shapes.circle(x, y, radius, width * stroke);
    }

    private void arc(float x, float y, float radius, float start, float span, Color color, float fade) {
        shapes.setColor(alpha(color, fade));
        shapes.arc(x, y, radius, start, span, 1.55f * stroke);
    }

    private Color alpha(Color color, float opacity) {
        return tint.set(color.r, color.g, color.b, opacity);
    }

    private static float angle(int seed, int slot, int count) {
        return (slot + .6f * variation(seed, slot) + variation(seed, count)) * MathUtils.PI2 / count;
    }

    private static float variation(int seed, int slot) {
        int hash = (seed ^ (slot * 0x9e3779b9)) * 0x7feb352d;
        return ((hash ^ hash >>> 15) & 1023) / 1024f;
    }
}
