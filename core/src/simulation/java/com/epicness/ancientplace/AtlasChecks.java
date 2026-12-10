package com.epicness.ancientplace;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData.Region;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;

/** Uses real atlas loading and sprite transforms. No window, game loop or texture upload. */
final class AtlasChecks {
    public static void main(String[] args) throws IOException {
        TextureAtlasData data = new TextureAtlasData(new FileHandle("assets/game.atlas"), new FileHandle("assets"), false);
        BufferedImage image = ImageIO.read(new File("assets/game.png"));
        check(data.getPages().size == 1 && data.getRegions().size == 48, "all 48 cuts on the matched page");
        TextureAtlasData.Page page = data.getPages().first();
        check(page.width == image.getWidth() && page.height == image.getHeight() && page.width == 2048 && page.height == 2048,
            "matching power-of-two page");
        Gdx.gl = (GL20)Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[]{GL20.class},
            (proxy, method, arguments) -> method.getReturnType() == int.class ? 1 : null);
        Gdx.graphics = (Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, arguments) -> method.getReturnType() == boolean.class ? false : null);
        page.texture = emptyTexture(image.getWidth(), image.getHeight());
        TextureAtlas atlas = new TextureAtlas(data);
        try {
            for (Region region : data.getRegions()) {
                Sprite sprite = Art.sprite(atlas, region.name, region.index);
                check(sprite.getWidth() == region.originalWidth && sprite.getHeight() == region.originalHeight,
                    region.name + " logical size");
                check(close(sprite.getOriginX(), sprite.getWidth() / 2) && close(sprite.getOriginY(), sprite.getHeight() / 2),
                    region.name + " centered origin");
                checkUv(sprite, region, image.getWidth(), image.getHeight());
                if (region.name.equals("dragon") || region.name.startsWith("goofyDragon")) checkMipGuard(region, image);
                if (region.name.equals("outline-cursor")) checkCursor(region, image);
            }
            for (Card card : Card.values()) Art.sprite(atlas, card.region, card.regionIndex);
            check(atlas.findRegion("sprite", 24) != null, "Sentinel resolves the indexed cut");
            check(atlas.findRegion("outline-cursor") != null, "outline cursor resolves from the atlas");
            Art.sprite(atlas, "skull", -1);
            Art.sprite(atlas, "settingsGear", -1);
            fishAndPickaxe(atlas);
        } finally {
            atlas.dispose();
            Gdx.gl = null;
            Gdx.graphics = null;
        }
        System.out.println("Atlas checks passed: 48 logical bounds and UVs, cursor hotspot, dragon mip guards, fish tail and pickaxe");
    }

    private static Texture emptyTexture(int width, int height) {
        return new Texture(new TextureData() {
            @Override public TextureDataType getType() { return TextureDataType.Custom; }
            @Override public boolean isPrepared() { return true; }
            @Override public void prepare() {}
            @Override public Pixmap consumePixmap() { return null; }
            @Override public boolean disposePixmap() { return false; }
            @Override public void consumeCustomData(int target) {}
            @Override public int getWidth() { return width; }
            @Override public int getHeight() { return height; }
            @Override public Pixmap.Format getFormat() { return Pixmap.Format.RGBA8888; }
            @Override public boolean useMipMaps() { return false; }
            @Override public boolean isManaged() { return false; }
        });
    }

    private static void checkUv(Sprite sprite, Region region, int pageWidth, int pageHeight) {
        float[] vertices = sprite.getVertices();
        int left = region.left, top = region.top;
        int right = left + (region.rotate ? region.height : region.width);
        int bottom = top + (region.rotate ? region.width : region.height);
        int[] x = region.rotate ? new int[]{right, left, left, right} : new int[]{left, left, right, right};
        int[] y = region.rotate ? new int[]{bottom, bottom, top, top} : new int[]{bottom, top, top, bottom};
        for (int i = 0; i < 4; i++) {
            check(close(vertices[i * 5 + 3] * pageWidth, x[i]) && close(vertices[i * 5 + 4] * pageHeight, y[i]),
                region.name + " upright UV corner " + i);
        }
    }

    private static void checkCursor(Region region, BufferedImage image) {
        check(!region.rotate && region.width == 32 && region.height == 32, "cursor is an upright 32x32 cut");
        check((image.getRGB(region.left + Art.CURSOR_HOTSPOT_X, region.top + Art.CURSOR_HOTSPOT_Y) >>> 24) != 0,
            "cursor hotspot hits the arrow tip");
        check((image.getRGB(region.left + 10, region.top + 13) >>> 24) == 0, "cursor interior is transparent");
    }

    private static void checkMipGuard(Region region, BufferedImage image) {
        int stride = 1 << Art.ATLAS_MAX_MIP;
        int left = region.left, top = region.top;
        int right = left + region.width, bottom = top + region.height;
        // Bilinear sampling may touch both neighboring mip texels at each cut edge.
        int firstX = (int)Math.floor(left / (double)stride - .5) * stride;
        int firstY = (int)Math.floor(top / (double)stride - .5) * stride;
        int endX = ((int)Math.floor(right / (double)stride - .5) + 2) * stride;
        int endY = ((int)Math.floor(bottom / (double)stride - .5) + 2) * stride;
        check(firstX >= 0 && firstY >= 0 && endX <= image.getWidth() && endY <= image.getHeight(),
            region.name + " fits its mip sample footprint away from page edges");
        for (int y = firstY; y < endY; y++) {
            for (int x = firstX; x < endX; x++) {
                int edgeX = Math.max(left, Math.min(right - 1, x)), edgeY = Math.max(top, Math.min(bottom - 1, y));
                if (image.getRGB(x, y) != image.getRGB(edgeX, edgeY)) {
                    throw new AssertionError(region.name + " guard contains unrelated pixels at " + x + "," + y);
                }
            }
        }
    }

    private static void fishAndPickaxe(TextureAtlas atlas) {
        Sprite fish = Art.sprite(atlas, "fish", -1);
        Art.transform(fish, 40, 50, 26, -1, 15);
        float[] vertices = fish.getVertices();
        float[] fishQuads = new float[40];
        Art.fishTail(vertices, fishQuads, 15, 2);
        check(fishQuads[0] > fishQuads[35] && fishQuads[1] != vertices[1], "mirrored, rolled fish flicks its tail on the facing side");
        for (int component = 0; component < 5; component++) {
            check(fishQuads[15 + component] == fishQuads[20 + component] && fishQuads[10 + component] == fishQuads[25 + component],
                "fish UV and position interpolation stay continuous at the tail seam");
        }
        check(fishQuads[3] == vertices[3] && fishQuads[4] == vertices[4], "fish tail deformation retains its packed UVs");

        Sprite pickaxe = Art.sprite(atlas, "pickaxe", -1);
        Art.transform(pickaxe, 12, 17, 14, 1, 57);
        float[] right = pickaxe.getVertices().clone();
        Art.transform(pickaxe, 12, 17, 14, -1, -57);
        float[] left = pickaxe.getVertices();
        for (int i = 0; i < 20; i += 5) {
            check(close(right[i] + left[i], 24) && close(right[i + 1], left[i + 1]), "pickaxe swings around its logical center when mirrored");
            check(right[i + 3] == left[i + 3] && right[i + 4] == left[i + 4], "pickaxe mirrors geometry while retaining rotated UVs");
        }
    }

    private static boolean close(float a, float b) { return Math.abs(a - b) < .002f; }

    private static void check(boolean valid, String label) {
        if (!valid) throw new AssertionError(label);
    }
}
