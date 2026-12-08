package com.epicness.ancientplace;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
    private final Texture pixel;
    // WebGL 1 cannot mipmap the non-power-of-two reference sheet.
    private final boolean mipmaps = Gdx.app.getType() == Application.ApplicationType.Desktop;
    private final Texture sheet = new Texture(Gdx.files.internal("outline.png"), mipmaps);
    final TextureRegion castle = new TextureRegion(sheet, 497, 969, 249, 237);
    final TextureRegion chest = new TextureRegion(sheet, 544, 531, 166, 124);
    final TextureRegion clock = new TextureRegion(sheet, 18, 965, 213, 242);
    private final TextureRegion[] cards = {
        new TextureRegion(sheet, 573, 315, 105, 82),
        new TextureRegion(sheet, 815, 323, 114, 70),
        new TextureRegion(sheet, 1054, 102, 114, 81),
        new TextureRegion(sheet, 530, 716, 185, 181),
        new TextureRegion(sheet, 295, 489, 177, 166)
    };

    TextureRegion sprite(Card card) {
        return cards[card.ordinal()];
    }

    Art() {
        sheet.setFilter(mipmaps ? Texture.TextureFilter.MipMapLinearLinear : Texture.TextureFilter.Linear,
            Texture.TextureFilter.Linear);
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

    void icon(TextureRegion region, float x, float y, float width, Color color) {
        float height = width * region.getRegionHeight() / region.getRegionWidth();
        batch.setColor(color);
        batch.draw(region, x - width / 2, y - height / 2, width, height);
        batch.setColor(Color.WHITE);
    }

    void label(String text, float x, float y, Color color, float scale) {
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, layout, x - layout.width / 2, y + layout.height / 2);
    }

    void panel(float x, float y, float w, float h, Color edge) {
        shapes.filledRectangle(x - w / 2, y - h / 2, w, h, INK);
        shapes.rectangle(x - w / 2, y - h / 2, w, h, edge, 2);
    }

    @Override
    public void dispose() {
        sheet.dispose();
        pixel.dispose();
        font.dispose();
        batch.dispose();
    }
}
