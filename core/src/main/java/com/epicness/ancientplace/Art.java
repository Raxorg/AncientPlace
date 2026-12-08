package com.epicness.ancientplace;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import space.earlygrey.shapedrawer.ShapeDrawer;

class Art implements Disposable {
    static final Color GOLD = Color.valueOf("ffce61"), INK = Color.valueOf("090b10"),
        PAPER = Color.valueOf("fff2cf"), MUTED = Color.valueOf("969ca6");
    private static final Color[] COLORS = {Color.valueOf("41baff"), Color.valueOf("81ee70"),
        Color.valueOf("ff6569"), Color.valueOf("ffdf46")};

    final SpriteBatch batch = new SpriteBatch();
    final ShapeDrawer shapes;
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final Color faded = new Color();
    float opacity = 1;
    private final Texture pixel;
    private final TextureAtlas atlas = loadAtlas();
    final Sprite castle = atlas.createSprite("fortress");
    final Sprite chest = atlas.createSprite("chest");
    final Sprite clock = atlas.createSprite("ancientMachine");
    private final Sprite[] cards = {
        atlas.createSprite("bird"), atlas.createSprite("fish"), atlas.createSprite("frog"),
        atlas.createSprite("house"), atlas.createSprite("tree")
    };

    private TextureAtlas loadAtlas() {
        TextureAtlas.TextureAtlasData data = new TextureAtlas.TextureAtlasData(
            Gdx.files.internal("game.atlas"), Gdx.files.internal(""), false);
        // Keep fine outlines visible at overview scale. WebGL 1 needs power-of-two mipmaps.
        if (Gdx.app.getType() == Application.ApplicationType.Desktop) {
            for (TextureAtlas.TextureAtlasData.Page page : data.getPages()) {
                page.useMipMaps = true;
                page.minFilter = Texture.TextureFilter.MipMapLinearLinear;
                page.magFilter = Texture.TextureFilter.Nearest;
            }
        }
        return new TextureAtlas(data);
    }

    Sprite sprite(Card card) {
        return cards[card.ordinal()];
    }

    Art() {
        Pixmap map = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        map.setColor(Color.WHITE);
        map.fill();
        pixel = new Texture(map);
        map.dispose();
        shapes = new ShapeDrawer(batch, new TextureRegion(pixel));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        font.setUseIntegerPositions(false);
    }

    static Color color(Side side) {
        return COLORS[side.ordinal()];
    }

    Color tint(Color color) {
        return opacity == 1 ? color : faded.set(color.r, color.g, color.b, color.a * opacity);
    }

    void icon(Sprite sprite, float x, float y, float width, Color color) {
        icon(sprite, x, y, width, color, 1);
    }

    void icon(Sprite sprite, float x, float y, float width, Color color, float flip) {
        sprite.setColor(color.r * opacity, color.g * opacity, color.b * opacity, color.a * opacity);
        sprite.setScale(width * flip / sprite.getWidth(), width / sprite.getWidth());
        sprite.setCenter(x, y);
        // The atlas has transparent black around white strokes. Avoid dimming filtered edges twice.
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sprite.draw(batch);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    void label(String text, float x, float y, Color color, float scale) {
        font.getData().setScale(scale);
        font.setColor(tint(color));
        layout.setText(font, text);
        font.draw(batch, layout, x - layout.width / 2, y + layout.height / 2);
    }

    void panel(float x, float y, float w, float h, Color edge) {
        panel(x, y, w, h, edge, 2);
    }

    void panel(float x, float y, float w, float h, Color edge, float stroke) {
        shapes.filledRectangle(x - w / 2, y - h / 2, w, h, tint(INK));
        shapes.rectangle(x - w / 2, y - h / 2, w, h, tint(edge), stroke);
    }

    void gear(float x, float y, float radius, float fraction) {
        Color tint = tint(GOLD);
        shapes.setColor(tint);
        shapes.circle(x, y, radius, radius * .07f);
        for (int i = 0; i < 12; i++) {
            float angle = (i / 12f - fraction) * MathUtils.PI2;
            float dx = radius * MathUtils.cos(angle), dy = radius * MathUtils.sin(angle);
            shapes.line(x + dx, y + dy, x + dx * 1.14f, y + dy * 1.14f, tint, radius * .19f);
        }
    }

    @Override
    public void dispose() {
        atlas.dispose();
        pixel.dispose();
        font.dispose();
        batch.dispose();
    }
}
