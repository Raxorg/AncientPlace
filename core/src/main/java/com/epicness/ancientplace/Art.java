package com.epicness.ancientplace;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.GL30;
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
import com.badlogic.gdx.utils.Align;
import space.earlygrey.shapedrawer.ShapeDrawer;

class Art implements Disposable {
    static final Color GOLD = Color.valueOf("ffce61"), INK = Color.valueOf("090b10"),
        PAPER = Color.valueOf("fff2cf"), MUTED = Color.valueOf("969ca6");
    private static final Color[] COLORS = {Color.valueOf("41baff"), Color.valueOf("81ee70"),
        Color.valueOf("ff6569"), Color.valueOf("ffdf46")};
    static final int ATLAS_MAX_MIP = 7;
    static final int CURSOR_HOTSPOT_X = 3, CURSOR_HOTSPOT_Y = 2;

    final SpriteBatch batch = new SpriteBatch();
    final ShapeDrawer shapes;
    private final BitmapFont regular = font("Barlow-Regular");
    private final BitmapFont bold = font("Barlow-Bold");
    private final GlyphLayout layout = new GlyphLayout();
    private final Color faded = new Color();
    private final Color playerTint = new Color();
    private final float[] hsv = new float[3];
    private Side customSide;
    private final float[] fishQuads = new float[40];
    float opacity = 1;
    private final Texture pixel;
    private final Texture title = openingTexture("ancient-war-title.png");
    private final Texture studio = openingTexture("neon-rabbit-studios.png");
    private final TextureAtlas atlas = loadAtlas();
    private final Cursor cursor = loadCursor();
    final Sprite castle = sprite(atlas, "fortress", -1);
    final Sprite chest = sprite(atlas, "chest", -1);
    final Sprite lock = sprite(atlas, "padlock", -1);
    final Sprite skull = sprite(atlas, "skull", -1);
    final Sprite settingsGear = sprite(atlas, "settingsGear", -1);
    private final Sprite dragonSitting = sprite(atlas, "goofyDragonSitting", -1);
    private final Sprite dragonJumping = sprite(atlas, "goofyDragonJumping", -1);
    private final Sprite coin = sprite(atlas, "goldCoin", -1);
    private final Sprite[] cards = new Sprite[Card.values().length];

    private TextureAtlas loadAtlas() {
        TextureAtlas.TextureAtlasData data = new TextureAtlas.TextureAtlasData(
            Gdx.files.internal("game.atlas"), Gdx.files.internal(""), false);
        // Keep desktop trilinear minification within the mip levels guarded by the dragon padding.
        boolean desktop = Gdx.app.getType() == Application.ApplicationType.Desktop;
        if (desktop) {
            for (TextureAtlas.TextureAtlasData.Page page : data.getPages()) {
                page.useMipMaps = true;
                page.minFilter = Texture.TextureFilter.MipMapLinearLinear;
                page.magFilter = Texture.TextureFilter.Nearest;
            }
        }
        TextureAtlas loaded = new TextureAtlas(data);
        if (desktop) {
            for (Texture texture : loaded.getTextures()) {
                texture.bind();
                Gdx.gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL30.GL_TEXTURE_MAX_LEVEL, ATLAS_MAX_MIP);
            }
        }
        return loaded;
    }

    private Cursor loadCursor() {
        Application.ApplicationType platform = Gdx.app.getType();
        if (platform != Application.ApplicationType.Desktop && platform != Application.ApplicationType.WebGL) return null;

        TextureAtlas.AtlasRegion region = atlas.findRegion("outline-cursor");
        Pixmap outline = new Pixmap(region.getRegionWidth(), region.getRegionHeight(), Pixmap.Format.RGBA8888);
        try {
            Pixmap page = new Pixmap(Gdx.files.internal("game.png"));
            try {
                outline.drawPixmap(page, 0, 0, region.getRegionX(), region.getRegionY(), outline.getWidth(), outline.getHeight());
            } finally {
                page.dispose();
            }
            Cursor pointer = Gdx.graphics.newCursor(outline, CURSOR_HOTSPOT_X, CURSOR_HOTSPOT_Y);
            Gdx.graphics.setCursor(pointer);
            return pointer;
        } finally {
            outline.dispose();
        }
    }

    static Sprite sprite(TextureAtlas atlas, String name, int index) {
        // TextureAtlas decodes packed rotation into the UVs and restores the logical bounds.
        Sprite sprite = atlas.createSprite(name, index);
        if (sprite == null) throw new IllegalArgumentException("Missing atlas region " + name + " [" + index + "]");
        sprite.setOriginCenter();
        return sprite;
    }

    void cardIcon(Card card, float x, float y, float size, Color color) {
        cardIcon(card, x, y, size, color, 1);
    }

    void cardIcon(Card card, float x, float y, float size, Color color, float flip) {
        fittedIcon(cards[card.ordinal()], x, y, size, color, flip, 0);
    }

    void fittedIcon(Sprite sprite, float x, float y, float size, Color color) {
        fittedIcon(sprite, x, y, size, color, 1, 0);
    }

    private void fittedIcon(Sprite sprite, float x, float y, float size, Color color, float flip, float rotation) {
        float width = size * Math.min(1, sprite.getWidth() / sprite.getHeight());
        icon(sprite, x, y, width, color, flip, rotation);
    }

    float dragon(float x, float feetY, float lift, float size, boolean goofy, float facing, Color color) {
        boolean airborne = lift > 0;
        Sprite sprite = goofy ? (airborne ? dragonJumping : dragonSitting) : cards[Card.DRAGON.ordinal()];
        float height = size * .95f;
        float width = height * sprite.getWidth() / sprite.getHeight();
        float anchorX = goofy ? (airborne ? .50f : .61f) : .70f;
        float anchorY = goofy ? .01f : .09f;
        float centerY = feetY + lift + (.5f - anchorY) * height;
        icon(sprite, x + facing * (.5f - anchorX) * width, centerY, width, color, facing);
        return centerY;
    }

    float cardAspect(Card card) {
        Sprite sprite = cards[card.ordinal()];
        return sprite.getHeight() / sprite.getWidth();
    }

    void equippedSword(float x, float y, float size, float facing, Color color) {
        fittedIcon(cards[Card.SWORD.ordinal()], x + facing * size * .36f, y, size * .56f, color, facing, 0);
    }

    Art() {
        Pixmap map = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        map.setColor(Color.WHITE);
        map.fill();
        pixel = new Texture(map);
        map.dispose();
        shapes = new ShapeDrawer(batch, new TextureRegion(pixel));
        regular.getData().setGlyph('’', regular.getData().getGlyph('\''));
        for (Card card : Card.values()) cards[card.ordinal()] = sprite(atlas, card.region, card.regionIndex);
    }

    private static Texture openingTexture(String filename) {
        Texture texture = new Texture(Gdx.files.internal(filename));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    void title(float y, float width) {
        float height = width * title.getHeight() / title.getWidth();
        batch.setColor(Color.WHITE);
        batch.draw(title, 640 - width / 2, y - height / 2, width, height);
    }

    void splash() {
        float height = 1280f * studio.getHeight() / studio.getWidth();
        batch.setColor(Color.WHITE);
        batch.draw(studio, 0, (720 - height) / 2, 1280, height);
    }

    float paragraph(String text, float x, float y, float width, Color color, float scale) {
        regular.getData().setScale(scale * .54f);
        regular.setColor(color);
        layout.setText(regular, text, color, width, Align.left, true);
        regular.draw(batch, layout, x, y);
        return y - layout.height;
    }

    private static BitmapFont font(String name) {
        BitmapFont font = new BitmapFont(Gdx.files.internal("fonts/" + name + ".fnt"));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        font.setUseIntegerPositions(false);
        return font;
    }

    static Color color(Side side) {
        return COLORS[side.ordinal()];
    }

    void playerHue(Side side, int hue) {
        customSide = hue == HueProfile.DEFAULT ? null : side;
        if (customSide != null) hueColor(side, hue, playerTint);
    }

    Color factionColor(Side side) {
        return side == customSide ? playerTint : color(side);
    }

    Color hueColor(Side side, int hue, Color out) {
        color(side).toHsv(hsv);
        out.a = 1;
        return out.fromHsv(hue, hsv[1], hsv[2]);
    }

    float defaultHue(Side side) {
        return color(side).toHsv(hsv)[0];
    }

    Color tint(Color color) {
        return opacity == 1 ? color : faded.set(color.r, color.g, color.b, color.a * opacity);
    }

    void icon(Sprite sprite, float x, float y, float width, Color color) {
        icon(sprite, x, y, width, color, 1);
    }

    void icon(Sprite sprite, float x, float y, float width, Color color, float flip) {
        icon(sprite, x, y, width, color, flip, 0);
    }

    private void icon(Sprite sprite, float x, float y, float width, Color color, float flip, float rotation) {
        pose(sprite, x, y, width, color, flip, rotation);
        // The atlas has transparent black around white strokes. Avoid dimming filtered edges twice.
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sprite.draw(batch);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void pose(Sprite sprite, float x, float y, float width, Color color, float flip, float rotation) {
        sprite.setColor(color.r * opacity, color.g * opacity, color.b * opacity, color.a * opacity);
        transform(sprite, x, y, width, flip, rotation);
    }

    static void transform(Sprite sprite, float x, float y, float width, float flip, float rotation) {
        sprite.setScale(width * flip / sprite.getWidth(), width / sprite.getWidth());
        sprite.setCenter(x, y);
        sprite.setRotation(rotation);
    }

    void fish(float x, float y, float size, Color color, float flip, float travel, float motion) {
        Sprite sprite = cards[Card.FISH.ordinal()];
        float roll = MathUtils.sin(travel * .16f) * 24 * motion * flip;
        pose(sprite, x, y, size, color, flip, roll);
        if (motion < .01f) {
            icon(sprite, x, y, size, color, flip);
            return;
        }
        // Split the original fish quad at the tail root. Only the outside tail edge flicks.
        // Interpolation preserves the UV orientation of the rotated atlas region.
        float flick = MathUtils.sin(travel * .33f) * 3 * motion;
        fishTail(sprite.getVertices(), fishQuads, roll, flick);
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.draw(sprite.getTexture(), fishQuads, 0, fishQuads.length);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    static void fishTail(float[] vertices, float[] quads, float roll, float flick) {
        System.arraycopy(vertices, 0, quads, 0, 20);
        System.arraycopy(vertices, 0, quads, 20, 20);
        splitFish(vertices, quads, 0, 15, 15, 20);
        splitFish(vertices, quads, 5, 10, 10, 25);
        quads[0] -= MathUtils.sinDeg(roll) * flick;
        quads[1] += MathUtils.cosDeg(roll) * flick;
        quads[5] -= MathUtils.sinDeg(roll) * flick;
        quads[6] += MathUtils.cosDeg(roll) * flick;
    }

    private static void splitFish(float[] vertices, float[] quads, int tail, int nose, int tailQuad, int bodyQuad) {
        for (int component = 0; component < 5; component++) {
            float value = component == 2 ? vertices[tail + component]
                : MathUtils.lerp(vertices[tail + component], vertices[nose + component], .29f);
            quads[tailQuad + component] = quads[bodyQuad + component] = value;
        }
    }

    void price(int amount, float x, float y, Color color, float scale) {
        String number = Integer.toString(amount);
        regular.getData().setScale(scale * .54f);
        layout.setText(regular, number);
        float textWidth = layout.width;
        float iconSize = 15 * scale, gap = 4 * scale;
        fittedIcon(coin, x - (textWidth + gap) / 2, y, iconSize, color);
        label(number, x + (iconSize + gap) / 2, y, color, scale);
    }

    void label(String text, float x, float y, Color color, float scale) {
        text(regular, text, x, y, color, scale * .54f);
    }

    void heading(String text, float x, float y, Color color, float scale) {
        text(bold, text, x, y, color, scale * .31f);
    }

    private void text(BitmapFont font, String text, float x, float y, Color color, float scale) {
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

    void cardFrame(float x, float y, float width, float height, Color edge, float stroke) {
        float left = x - width / 2, right = x + width / 2, bottom = y - height / 2, top = y + height / 2;
        float step = CardFrame.step(width, height);
        Color fill = tint(INK);
        shapes.filledRectangle(left, bottom + 2 * step, width, height - 4 * step, fill);
        shapes.filledRectangle(left + step, bottom + step, width - 2 * step, step, fill);
        shapes.filledRectangle(left + step, top - 2 * step, width - 2 * step, step, fill);
        shapes.filledRectangle(left + 2 * step, bottom, width - 4 * step, step, fill);
        shapes.filledRectangle(left + 2 * step, top - step, width - 4 * step, step, fill);
        Color border = tint(edge);
        float line = Math.min(stroke, step);
        shapes.line(left + 2 * step, bottom, right - 2 * step, bottom, border, line);
        shapes.line(left + 2 * step, top, right - 2 * step, top, border, line);
        shapes.line(left, bottom + 2 * step, left, top - 2 * step, border, line);
        shapes.line(right, bottom + 2 * step, right, top - 2 * step, border, line);
        cardCorner(left, bottom, step, step, border, line);
        cardCorner(right, bottom, -step, step, border, line);
        cardCorner(left, top, step, -step, border, line);
        cardCorner(right, top, -step, -step, border, line);
    }

    private void cardCorner(float x, float y, float dx, float dy, Color color, float stroke) {
        shapes.line(x, y + 2 * dy, x + dx, y + 2 * dy, color, stroke);
        shapes.line(x + dx, y + 2 * dy, x + dx, y + dy, color, stroke);
        shapes.line(x + dx, y + dy, x + 2 * dx, y + dy, color, stroke);
        shapes.line(x + 2 * dx, y + dy, x + 2 * dx, y, color, stroke);
    }

    void gear(float x, float y, float radius, float fraction, Color color) {
        Color tint = tint(color);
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
        title.dispose();
        studio.dispose();
        if (cursor != null) cursor.dispose();
        atlas.dispose();
        pixel.dispose();
        regular.dispose();
        bold.dispose();
        batch.dispose();
    }
}
