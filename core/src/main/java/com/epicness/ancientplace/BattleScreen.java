package com.epicness.ancientplace;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.Random;

import static com.badlogic.gdx.Input.Keys.*;
import static com.epicness.ancientplace.Art.GOLD;
import static com.epicness.ancientplace.Art.PAPER;
import static com.epicness.ancientplace.Rules.MAP_SCALE;

class BattleScreen extends ScreenAdapter {
    private static final float OVERVIEW = 2.78f * MAP_SCALE;
    private static final float OPEN_Y = -190 * MAP_SCALE, BASE_ZOOM = 1.12f * MAP_SCALE;
    private static final float CAMERA_MOVE = 1.25f, HUD_FADE = .42f, DELIVERY = .48f;
    private static final Color WELCOME_SHADE = new Color(0, 0, 0, .42f);
    private final Art art = new Art();
    private final Sound clunk = Gdx.audio.newSound(Gdx.files.internal("market-clunk.wav"));
    private final Battlefield field = new Battlefield(art);
    private final Hud overlay = new Hud(art);
    private final Setup setup = new Setup(art);
    private final Random random = new Random();
    private final Match backdrop = new Match(new Random(39), false);
    private Match match;
    private float pending, introTime, deliveryTime, welcomeTime;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport world = new FitViewport(1280, 720, camera);
    private final FitViewport hud = new FitViewport(1280, 720);
    private final Vector2 last = new Vector2();
    private final Vector2 mouse = new Vector2();
    private final Vector2 deliveryOrigin = new Vector2();
    private final Vector2 deliveryPosition = new Vector2();
    private boolean panning, welcome = true;

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            if (welcome) {
                welcome = false;
                return true;
            }
            if (keycode != ENTER) return false;
            if (match == null) startMatch();
            else if (match.finished) showSetup();
            else if (!opening()) match.start();
            return true;
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            if (match == null || opening()) return false;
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
            if (welcome) {
                welcome = false;
                return true;
            }
            if (match == null) {
                if (button != Input.Buttons.LEFT) return false;
                hud.unproject(mouse.set(x, y));
                if (setup.click(mouse.x, mouse.y)) startMatch();
                return true;
            }
            if (opening()) return true;
            if (button == Input.Buttons.LEFT) {
                hud.unproject(mouse.set(x, y));
                if (match.finished) {
                    if (Math.abs(mouse.x - 640) <= 134 && Math.abs(mouse.y - 239) <= 20) showSetup();
                    return true;
                }
                Faction player = match.player;
                if (!player.alive()) return true;
                int slot = Hud.handSlot(mouse.x, mouse.y);
                if (!match.started) {
                    if (Hud.button(mouse.x, mouse.y, Hud.START_Y)) match.start();
                    else if (slot >= 0) match.toggle(slot);
                } else {
                    if (Hud.button(mouse.x, mouse.y, Hud.START_Y)) {
                        player.route = null;
                        return true;
                    }
                    if (Hud.purchaseSlot(mouse.x, mouse.y)) {
                        if (deliveryTime >= DELIVERY) player.takePurchase();
                        return true;
                    }
                    if (slot >= 0) {
                        player.take(slot);
                        return true;
                    }
                    world.unproject(mouse.set(x, y));
                    for (int i = 0; i < Rules.OFFERS; i++) {
                        if (Math.abs(mouse.x - Battlefield.offerX(i)) <= Battlefield.OFFER_WIDTH / 2
                            && Math.abs(mouse.y - Battlefield.offerY(i)) <= Battlefield.OFFER_HEIGHT / 2) {
                            if (match.shop.buy(player, i)) startDelivery(i);
                            return true;
                        }
                    }
                    Road selected = field.pick(player, mouse.x, mouse.y);
                    if (selected != null) player.route = selected;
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
            if (pointer == 0 && panning) {
                float scale = camera.zoom * world.getWorldWidth() / world.getScreenWidth();
                camera.translate((last.x - x) * scale, (y - last.y) * scale);
                last.set(x, y);
            }
            return true;
        }

        @Override
        public boolean touchUp(int x, int y, int pointer, int button) {
            if (pointer != 0) return false;
            if (button == Input.Buttons.LEFT && match != null && match.started && !match.finished) {
                world.unproject(mouse.set(x, y));
                match.player.place(mouse.x, mouse.y);
            }
            if (button == Input.Buttons.RIGHT) panning = false;
            return true;
        }
    };

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    private void startMatch() {
        if (!setup.complete()) return;
        match = new Match(random, setup.side, setup.bag);
        field.clearDeliveries();
        match.shop.aiPurchases = field::animatePurchase;
        pending = 0;
        deliveryTime = DELIVERY;
        introTime = -1;
        camera.position.set(0, OPEN_Y, 0);
        camera.zoom = OVERVIEW;
    }

    private void showSetup() {
        match = null;
        panning = false;
    }

    private boolean opening() {
        return introTime < CAMERA_MOVE + HUD_FADE;
    }

    private void animateOpening(float delta) {
        introTime = introTime < 0 ? 0 : introTime + delta;
        float move = Interpolation.smooth.apply(Math.min(1, introTime / CAMERA_MOVE));
        Side side = match.player.side;
        camera.position.set(move * (side.x + side.forwardX * 135 * MAP_SCALE),
            MathUtils.lerp(OPEN_Y, side.y + side.forwardY * 135 * MAP_SCALE, move), 0);
        camera.zoom = MathUtils.lerp(OVERVIEW, BASE_ZOOM, move);
    }

    private void startDelivery(int offer) {
        world.project(deliveryOrigin.set(Battlefield.offerX(offer), Battlefield.offerY(offer)));
        // Projection is bottom-up, while viewport unprojection accepts input coordinates.
        deliveryOrigin.y = Gdx.graphics.getHeight() - deliveryOrigin.y;
        hud.unproject(deliveryOrigin);
        deliveryTime = 0;
    }

    private void overview() {
        camera.position.set(0, 0, 0);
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
        float limit = Rules.BASE_DISTANCE + 150 * MAP_SCALE;
        camera.position.x = MathUtils.clamp(camera.position.x, -limit, limit);
        camera.position.y = MathUtils.clamp(camera.position.y, -limit, limit);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0, 0, 0, 1);
        if (welcome) {
            drawWelcome(delta);
            return;
        }
        if (match == null) {
            beginHud();
            setup.draw();
            art.batch.end();
            return;
        }

        if (opening()) animateOpening(delta);
        else moveCamera(delta);
        float uiOpacity = MathUtils.clamp((introTime - CAMERA_MOVE) / HUD_FADE, 0, 1);
        field.advanceDeliveries(delta);
        if (match.started && !match.finished) {
            deliveryTime = Math.min(DELIVERY, deliveryTime + delta);
            int cycle = match.ticks / Rules.CYCLE;
            pending += delta * Rules.HZ;
            while (pending >= 1) {
                match.step();
                pending--;
            }
            if (!match.finished && match.ticks / Rules.CYCLE != cycle) clunk.play(.65f);
        }
        beginWorld();
        world.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        Faction player = match.player;
        boolean canOrder = match.started && !match.finished && player.alive();
        Site preview = canOrder && player.held != null && player.held.building()
            ? player.preview(mouse.x, mouse.y) : null;
        boolean fallback = preview != null && preview.sector != player.side.sector(mouse.x, mouse.y);
        Road hover = canOrder && player.held == null ? field.pick(player, mouse.x, mouse.y) : null;
        Creature equipTarget = canOrder && player.held == Card.SWORD ? player.swordTarget(mouse.x, mouse.y) : null;
        field.draw(match, hover, camera.zoom, preview, uiOpacity);
        if (equipTarget != null) field.drawEquipTarget(equipTarget);
        art.batch.end();
        if (uiOpacity <= 0) return;
        beginHud();
        hud.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        Vector2 delivery = null;
        if (deliveryTime < DELIVERY) {
            float t = Interpolation.smooth.apply(deliveryTime / DELIVERY);
            delivery = deliveryPosition.set(MathUtils.lerp(deliveryOrigin.x, Hud.PURCHASE_X, t),
                MathUtils.lerp(deliveryOrigin.y, Hud.HAND_Y, t));
        }
        art.opacity = uiOpacity;
        overlay.draw(match, mouse.x, mouse.y, preview, fallback, equipTarget, delivery);
        art.opacity = 1;
        art.batch.end();
    }

    private void drawWelcome(float delta) {
        welcomeTime += delta;
        camera.position.set(240 * MathUtils.sin(welcomeTime * .19f),
            125 * MathUtils.sin(welcomeTime * .14f), 0);
        camera.zoom = OVERVIEW * .88f;
        beginWorld();
        field.draw(backdrop, null, camera.zoom, null, 0);
        art.batch.end();
        beginHud();
        art.shapes.filledRectangle(0, 0, 1280, 720, WELCOME_SHADE);
        art.heading(AncientPlaceGame.TITLE, 640, 446, PAPER, 6.4f);
        art.opacity = .75f + .25f * MathUtils.cos(welcomeTime * 2.25f);
        art.label("Press any button", 640, 319, GOLD, 1.65f);
        art.opacity = 1;
        art.batch.end();
    }

    private void beginWorld() {
        world.apply();
        art.batch.setProjectionMatrix(camera.combined);
        art.batch.begin();
    }

    private void beginHud() {
        hud.apply();
        art.batch.setProjectionMatrix(hud.getCamera().combined);
        art.batch.begin();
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
