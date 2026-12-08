package com.epicness.ancientplace;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.Random;

import static com.badlogic.gdx.Input.Keys.*;

class BattleScreen extends ScreenAdapter {
    private static final float OVERVIEW = 2.78f;
    private final Art art = new Art();
    private final Sound clunk = Gdx.audio.newSound(Gdx.files.internal("market-clunk.wav"));
    private final Battlefield field = new Battlefield(art);
    private final Hud overlay = new Hud(art);
    private Match match = new Match(new Random());
    private float pending;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport world = new FitViewport(1280, 720, camera);
    private final FitViewport hud = new FitViewport(1280, 720);
    private final Vector2 last = new Vector2();
    private final Vector2 mouse = new Vector2();
    private boolean panning;

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean scrolled(float amountX, float amountY) {
            world.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
            float old = camera.zoom;
            zoom(amountY * .13f * old);
            float factor = 1 - camera.zoom / old;
            camera.translate((mouse.x - camera.position.x) * factor, (mouse.y - camera.position.y) * factor);
            return true;
        }

        @Override
        public boolean touchDown(int x, int y, int pointer, int button) {
            if (pointer != 0) return false;
            if (button == Input.Buttons.LEFT) {
                hud.unproject(mouse.set(x, y));
                if (match.finished) {
                    if (Math.abs(mouse.x - 640) <= 134 && Math.abs(mouse.y - 239) <= 20) restart();
                    return true;
                }
                if (!match.at(Side.SOUTH).alive()) return true;
                int slot = Hud.handSlot(mouse.x, mouse.y);
                if (!match.started) {
                    if (Hud.button(mouse.x, mouse.y, Hud.START_Y)) match.start();
                    else if (slot >= 0) match.toggle(slot);
                } else {
                    if (Hud.button(mouse.x, mouse.y, Hud.START_Y)) {
                        match.at(Side.SOUTH).route = null;
                        return true;
                    }
                    if (slot >= 0) {
                        match.at(Side.SOUTH).take(slot);
                        return true;
                    }
                    world.unproject(mouse.set(x, y));
                    for (int i = 0; i < Rules.OFFERS; i++) {
                        if (Math.abs(mouse.x - Battlefield.offerX(i)) <= Battlefield.OFFER_WIDTH / 2
                            && Math.abs(mouse.y - Battlefield.offerY(i)) <= Battlefield.OFFER_HEIGHT / 2) {
                            match.shop.buy(match.at(Side.SOUTH), i);
                            return true;
                        }
                    }
                    Road selected = field.pick(match.player, mouse.x, mouse.y);
                    if (selected != null) match.at(Side.SOUTH).route = selected;
                }
            }
            if (button == Input.Buttons.RIGHT) {
                last.set(x, y);
                panning = true;
            }
            return true;
        }

        @Override
        public boolean touchDragged(int x, int y, int pointer) {
            if (panning) {
                float scale = camera.zoom * world.getWorldWidth() / world.getScreenWidth();
                camera.translate((last.x - x) * scale, (y - last.y) * scale);
                last.set(x, y);
            }
            return true;
        }

        @Override
        public boolean touchUp(int x, int y, int pointer, int button) {
            if (pointer != 0) return false;
            if (button == Input.Buttons.LEFT && !match.finished) {
                world.unproject(mouse.set(x, y));
                match.at(Side.SOUTH).place(mouse.x, mouse.y);
            }
            if (button == Input.Buttons.RIGHT) panning = false;
            return true;
        }
    };

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
        overview();
    }

    private void restart() {
        match = new Match(new Random());
        pending = 0;
        overview();
    }

    private void overview() {
        camera.position.set(0, -190, 0);
        camera.zoom = OVERVIEW;
    }

    private void zoom(float change) {
        camera.zoom = MathUtils.clamp(camera.zoom + change, .42f, OVERVIEW);
    }

    private void moveCamera(float delta) {
        Input keys = Gdx.input;
        float step = 540 * delta * camera.zoom;
        if (keys.isKeyPressed(A) || keys.isKeyPressed(LEFT)) camera.translate(-step, 0);
        if (keys.isKeyPressed(D) || keys.isKeyPressed(RIGHT)) camera.translate(step, 0);
        if (keys.isKeyPressed(W) || keys.isKeyPressed(UP)) camera.translate(0, step);
        if (keys.isKeyPressed(S) || keys.isKeyPressed(DOWN)) camera.translate(0, -step);
        if (keys.isKeyPressed(Q)) zoom(delta);
        if (keys.isKeyPressed(E)) zoom(-delta);
        if (keys.isKeyJustPressed(SPACE)) overview();
        camera.position.x = MathUtils.clamp(camera.position.x, -1550, 1550);
        camera.position.y = MathUtils.clamp(camera.position.y, -740, 700);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(ENTER)) {
            if (match.finished) restart();
            else match.start();
        }
        if (match.started && !match.finished) {
            int cycle = match.ticks / Rules.CYCLE;
            pending += delta * Rules.HZ;
            while (pending >= 1) {
                match.step();
                pending--;
            }
            if (!match.finished && match.ticks / Rules.CYCLE != cycle) clunk.play(.65f);
        }
        moveCamera(delta);
        ScreenUtils.clear(0, 0, 0, 1);
        world.apply();
        art.batch.setProjectionMatrix(camera.combined);
        art.batch.begin();
        world.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean canOrder = match.started && !match.finished && match.at(Side.SOUTH).alive();
        Faction player = match.at(Side.SOUTH);
        Site preview = canOrder && player.paid != null && player.paid.building()
            ? player.preview(mouse.x, mouse.y) : null;
        boolean fallback = preview != null && preview.sector != player.side.sector(mouse.x, mouse.y);
        Road hover = canOrder && player.paid == null ? field.pick(player, mouse.x, mouse.y) : null;
        field.draw(match, hover, camera.zoom, preview);
        art.batch.end();
        hud.apply();
        art.batch.setProjectionMatrix(hud.getCamera().combined);
        art.batch.begin();
        hud.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        overlay.draw(match, mouse.x, mouse.y, preview, fallback);
        art.batch.end();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        world.update(width, height);
        hud.update(width, height, true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        clunk.dispose();
        art.dispose();
    }
}
