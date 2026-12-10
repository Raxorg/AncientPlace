package com.epicness.ancientplace;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.List;
import java.util.Random;

import static com.badlogic.gdx.Input.Keys.*;
import static com.epicness.ancientplace.Art.GOLD;
import static com.epicness.ancientplace.Art.PAPER;
import static com.epicness.ancientplace.GameAudio.Cue.*;
import static com.epicness.ancientplace.Rules.MAP_SCALE;

class BattleScreen extends ScreenAdapter {
    private static final float OVERVIEW = 4.65f;
    private static final float OPEN_Y = -190 * MAP_SCALE, BASE_ZOOM = 1.85f;
    private static final float CAMERA_MOVE = 1.25f, HUD_FADE = .42f, DELIVERY = .48f;
    private static final Color WELCOME_SHADE = new Color(0, 0, 0, .42f);
    private static final int AUDIO_X = 640, AUDIO_Y = 246, AUDIO_W = 180, AUDIO_H = 40;
    private final Art art = new Art();
    private final GameAudio audio;
    private final Controls controls;
    private final Codex codex;
    private final CodexView codexView = new CodexView(art);
    private final Battlefield field = new Battlefield(art);
    private final Hud overlay = new Hud(art);
    private final Setup setup;
    private final HueProfile profile;
    private final Random random = new Random();
    private final Match backdrop = new Match(new Random(39), false);
    private Match match;
    private Site selectedBuilding;
    private float pending, introTime, deliveryTime, welcomeTime;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport world = new FitViewport(1280, 720, camera);
    private final FitViewport hud = new FitViewport(1280, 720);
    private final Vector2 last = new Vector2();
    private final Vector2 mouse = new Vector2();
    private final Vector2 deliveryOrigin = new Vector2();
    private final Vector2 deliveryPosition = new Vector2();
    private final Vector2 returnCamera = new Vector2();
    private float returnZoom;
    private DiscoveryScene discovery;
    private boolean panning, welcome = true;
    private boolean controlsOpen, codexOpen, appPaused, skipDelta, consumeRelease;
    private int consumeKey = -1;

    BattleScreen(GameAudio audio, Codex codex, HueProfile profile) {
        this.audio = audio;
        this.codex = codex;
        this.profile = profile;
        setup = new Setup(art, profile);
        controls = new Controls(art, audio);
    }

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            if (appPaused || keycode == consumeKey) return true;
            if (setup.hue.active()) return true;
            if (welcome) {
                showSetup();
                return true;
            }
            audio.gesture();
            if (discovery != null) {
                if ((keycode == ENTER || keycode == SPACE || keycode == ESCAPE) && discovery.ready()) {
                    consumeKey = keycode;
                    dismissDiscovery();
                }
                return true;
            }
            if (codexOpen) {
                if (keycode == ESCAPE) {
                    consumeKey = keycode;
                    closeCodex();
                }
                return true;
            }
            if (controlsOpen) {
                if (keycode == ESCAPE || keycode == ENTER) {
                    consumeKey = keycode;
                    setControls(false);
                }
                return true;
            }
            if (keycode == ESCAPE && (match == null || !opening())) {
                consumeKey = keycode;
                setControls(true);
                return true;
            }
            if (keycode != ENTER) return false;
            if (match == null) startMatch();
            else if (match.finished) showSetup();
            else if (!opening()) confirmOpening();
            return true;
        }

        @Override
        public boolean keyUp(int keycode) {
            if (keycode != consumeKey) return false;
            consumeKey = -1;
            return true;
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            if (controlsOpen || codexOpen || discovery != null || appPaused) return true;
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
            if (appPaused) return true;
            if (setup.hue.active()) return true;
            boolean left = button == Input.Buttons.LEFT;
            if (left) {
                consumeRelease = false;
                hud.unproject(mouse.set(x, y));
            }
            if (welcome) {
                if (left && audio.needsGesture() && Math.abs(mouse.x - AUDIO_X) <= AUDIO_W / 2f
                    && Math.abs(mouse.y - AUDIO_Y) <= AUDIO_H / 2f) audio.gesture();
                else showSetup();
                return true;
            }
            audio.gesture();
            if (discovery != null) {
                if (left) {
                    consumeRelease = true;
                    if (discovery.ready()) dismissDiscovery();
                }
                return true;
            }
            if (codexOpen) {
                if (left) {
                    consumeRelease = true;
                    if (codexView.back(mouse.x, mouse.y)) closeCodex();
                }
                return true;
            }
            if (controlsOpen) {
                if (left) {
                    consumeRelease = true;
                    Controls.Action action = controls.click(mouse.x, mouse.y);
                    if (action == Controls.Action.RESUME) setControls(false);
                    else if (action == Controls.Action.CODEX) openCodex();
                }
                return true;
            }
            if (match != null && opening()) return true;
            if (left && controls.isButton(mouse.x, mouse.y)) {
                consumeRelease = true;
                setControls(true);
                return true;
            }
            if (match == null) {
                if (!left) return false;
                if (codexView.setupButton(mouse.x, mouse.y)) {
                    consumeRelease = true;
                    openCodex();
                } else if (!setup.beginHue(mouse.x, mouse.y) && setup.click(mouse.x, mouse.y)) startMatch();
                return true;
            }
            if (left) {
                if (match.finished) {
                    if (Math.abs(mouse.x - 640) <= 134 && Math.abs(mouse.y - 239) <= 20) showSetup();
                    return true;
                }
                Faction player = match.player;
                if (!player.alive() || player.held != null) return true;
                int slot = Hud.handSlot(mouse.x, mouse.y, player.hand);
                if (!match.started) {
                    if (Hud.button(mouse.x, mouse.y, Hud.START_Y)) confirmOpening();
                    else if (slot >= 0) match.toggle(slot);
                } else {
                    if (Hud.button(mouse.x, mouse.y, Hud.START_Y)) {
                        if (player.route != null) {
                            player.route = null;
                            audio.play(HOLD);
                        }
                        return true;
                    }
                    if (Hud.purchaseSlot(mouse.x, mouse.y)) {
                        if (deliveryTime >= DELIVERY && player.takePurchase()) selectedBuilding = null;
                        return true;
                    }
                    if (slot >= 0) {
                        if (player.take(slot)) selectedBuilding = null;
                        return true;
                    }
                    if (selectedBuilding != null && Hud.demolishButton(mouse.x, mouse.y)) {
                        player.demolish(selectedBuilding);
                        selectedBuilding = null;
                        return true;
                    }
                    if (Hud.blocksPlacement(mouse.x, mouse.y)) return true;
                    world.unproject(mouse.set(x, y));
                    selectedBuilding = player.buildingAt(mouse.x, mouse.y);
                    if (selectedBuilding != null) return true;
                    int offer = match.shop.layout.offerAt(mouse.x, mouse.y);
                    if (offer >= 0) {
                        buyOffer(player, offer);
                        return true;
                    }
                    Road selected = field.pick(player, mouse.x, mouse.y);
                    if (selected != null && selected != player.route) {
                        player.route = selected;
                        audio.play(ROAD);
                    }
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
            if (controlsOpen || codexOpen || discovery != null || appPaused) return true;
            if (pointer == 0 && setup.hue.active()) {
                hud.unproject(mouse.set(x, y));
                setup.hue.drag(Setup.hueFraction(mouse.x));
                return true;
            }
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
            if (appPaused) return true;
            if (setup.hue.active()) {
                if (button == Input.Buttons.LEFT) {
                    hud.unproject(mouse.set(x, y));
                    setup.hue.release(Setup.hueFraction(mouse.x));
                }
                return true;
            }
            if (!welcome || !audio.needsGesture()) audio.gesture();
            if (button == Input.Buttons.LEFT && consumeRelease) {
                consumeRelease = false;
                return true;
            }
            if (controlsOpen || codexOpen || discovery != null) {
                if (match != null && button == Input.Buttons.LEFT) match.player.cancelPlacement();
                return true;
            }
            if (button == Input.Buttons.LEFT && match != null && match.started && !match.finished && match.player.held != null) {
                boolean allowed = dropOnBattlefield(x, y);
                world.unproject(mouse.set(x, y));
                Card card = match.player.held;
                Placement placement = match.player.release(mouse.x, mouse.y, allowed);
                if (placement.legal()) audio.play(card.tool() ? EQUIP : PLACE);
                else if (placement.status == Placement.Status.GOLD) audio.play(NO_GOLD);
            }
            if (button == Input.Buttons.RIGHT) panning = false;
            return true;
        }

        @Override
        public boolean touchCancelled(int x, int y, int pointer, int button) {
            if (pointer == 0 && setup.hue.active()) {
                setup.hue.cancel();
                return true;
            }
            if (pointer == 0 && button == Input.Buttons.LEFT && match != null && match.player.held != null) {
                match.player.cancelPlacement();
                return true;
            }
            return false;
        }
    };

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    private void startMatch() {
        List<Card> bag = setup.startingCards();
        if (bag == null) return;
        match = new Match(random, setup.side(), bag, codex);
        selectedBuilding = null;
        match.events = audio;
        match.onComplete = profile::completeMatch;
        art.playerHue(setup.side(), profile.hue());
        field.clearDeliveries();
        match.shop.purchases = this::purchased;
        pending = 0;
        deliveryTime = DELIVERY;
        introTime = -1;
        camera.position.set(0, OPEN_Y, 0);
        camera.zoom = OVERVIEW;
        audio.theme(GameAudio.Theme.BATTLE);
    }

    private void showSetup() {
        welcome = false;
        match = null;
        selectedBuilding = null;
        panning = false;
        audio.quietField();
        audio.theme(GameAudio.Theme.SETUP);
        audio.gesture();
    }

    private void setControls(boolean open) {
        controlsOpen = open;
        panning = false;
        if (open) {
            if (match != null) match.player.cancelPlacement();
            controls.open();
            audio.quietField();
        }
        else skipDelta = true;
    }

    private void openCodex() {
        codexOpen = true;
        audio.browseCodex();
    }

    private void closeCodex() {
        codexOpen = false;
        audio.endInterlude();
    }

    private void beginDiscovery() {
        returnCamera.set(camera.position.x, camera.position.y);
        returnZoom = camera.zoom;
        panning = false;
        pending = 0;
        audio.beginInterlude();
        discovery = new DiscoveryScene(match.discovery(), camera);
    }

    private void dismissDiscovery() {
        match.dismissDiscovery();
        if (match.discovery() != null) {
            discovery = new DiscoveryScene(match.discovery(), camera);
            return;
        }
        discovery = null;
        camera.position.set(returnCamera.x, returnCamera.y, 0);
        camera.zoom = returnZoom;
        camera.update();
        skipDelta = true;
        audio.endInterlude();
    }

    private void confirmOpening() {
        if (!match.started) {
            match.start();
            audio.play(CONFIRM);
        }
    }

    private void buyOffer(Faction player, int offer) {
        Shop.OfferState state = match.shop.state(player, offer);
        if (state == Shop.OfferState.SLOT_FULL) audio.play(SLOT_FULL);
        else if (state == Shop.OfferState.NO_GOLD) audio.play(NO_GOLD);
        else match.shop.buy(player, offer);
    }

    private void purchased(Card card, Side buyer, int x, int y) {
        if (buyer == match.player.side) {
            audio.play(PURCHASE);
            startDelivery(x, y);
        } else {
            field.animatePurchase(card, buyer, x, y);
            audio.rivalPurchase(x, y);
        }
    }

    private boolean opening() {
        return introTime < CAMERA_MOVE + HUD_FADE;
    }

    private void animateOpening(float delta) {
        introTime = introTime < 0 ? 0 : introTime + delta;
        float move = Interpolation.smooth.apply(Math.min(1, introTime / CAMERA_MOVE));
        Side side = match.player.side;
        MarketLayout market = match.shop.layout;
        float focusX = MathUtils.lerp(side.x, market.x, .28f);
        float focusY = MathUtils.lerp(side.y, market.y, market.y < side.y ? .70f : .50f);
        camera.position.set(move * focusX, MathUtils.lerp(OPEN_Y, focusY, move), 0);
        camera.zoom = MathUtils.lerp(OVERVIEW, BASE_ZOOM, move);
    }

    private void startDelivery(int x, int y) {
        world.project(deliveryOrigin.set(x, y));
        // Projection is bottom-up, while viewport unprojection accepts input coordinates.
        deliveryOrigin.y = Gdx.graphics.getHeight() - deliveryOrigin.y;
        hud.unproject(deliveryOrigin);
        deliveryTime = 0;
    }

    private boolean dropOnBattlefield(int screenX, int screenY) {
        hud.unproject(mouse.set(screenX, screenY));
        return mouse.x >= 0 && mouse.x < hud.getWorldWidth() && mouse.y >= 0 && mouse.y < hud.getWorldHeight()
            && !controls.isButton(mouse.x, mouse.y) && !Hud.blocksPlacement(mouse.x, mouse.y);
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
        if (delta > 0 && keys.isKeyJustPressed(SPACE)) overview();
        float limit = Rules.BASE_DISTANCE + 300 * MAP_SCALE;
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
            hud.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
            setup.draw(mouse.x, mouse.y);
            controls.drawButton();
            codexView.drawSetupButton();
            drawModal();
            art.batch.end();
            return;
        }

        boolean advancing = !controlsOpen && !codexOpen && discovery == null && !appPaused;
        if (advancing) {
            updateMatch(skipDelta ? 0 : delta);
            skipDelta = false;
        }
        if (discovery != null) {
            if (!appPaused) {
                discovery.advance(skipDelta ? 0 : delta, camera, audio);
                skipDelta = false;
            }
            beginWorld();
            field.draw(match, null, camera.zoom, null, 0);
            discovery.drawWorld(art, camera);
            art.batch.end();
            beginHud();
            discovery.drawEntry(art);
            art.batch.end();
            return;
        }
        float uiOpacity = MathUtils.clamp((introTime - CAMERA_MOVE) / HUD_FADE, 0, 1);
        beginWorld();
        int pointerX = Gdx.input.getX(), pointerY = Gdx.input.getY();
        boolean onBattlefield = dropOnBattlefield(pointerX, pointerY);
        world.unproject(mouse.set(pointerX, pointerY));
        Faction player = match.player;
        boolean canOrder = advancing && match.started && !match.finished && player.alive();
        Placement placement = canOrder && player.held != null ? player.resolve(mouse.x, mouse.y, onBattlefield) : null;
        Site preview = placement == null ? null : placement.site;
        boolean fallback = preview != null && preview.sector != player.side.sector(mouse.x, mouse.y);
        Road hover = canOrder && onBattlefield && player.held == null ? field.pick(player, mouse.x, mouse.y) : null;
        boolean equipping = canOrder && player.held != null && player.held.tool();
        field.draw(match, hover, camera.zoom, preview, uiOpacity);
        if (equipping) field.drawEquipTargets(match, placement.target);
        if (placement != null && placement.legal() && !player.held.building() && !player.held.tool()) {
            field.drawCreaturePreview(player, placement);
        }
        if (canOrder && selectedBuilding != null) field.drawSelectedBuilding(selectedBuilding);
        art.batch.end();
        if (uiOpacity <= 0) return;
        beginHud();
        hud.unproject(mouse.set(pointerX, pointerY));
        Vector2 delivery = null;
        if (deliveryTime < DELIVERY) {
            float t = Interpolation.smooth.apply(deliveryTime / DELIVERY);
            delivery = deliveryPosition.set(MathUtils.lerp(deliveryOrigin.x, Hud.PURCHASE_X, t),
                MathUtils.lerp(deliveryOrigin.y, Hud.HAND_Y, t));
        }
        art.opacity = uiOpacity;
        overlay.draw(match, mouse.x, mouse.y, placement, fallback, delivery, selectedBuilding);
        controls.drawButton();
        art.opacity = 1;
        drawModal();
        art.batch.end();
    }

    private void drawModal() {
        if (codexOpen) codexView.draw(codex);
        else if (controlsOpen) controls.draw(codexView);
    }

    private void updateMatch(float delta) {
        if (opening()) animateOpening(delta);
        else moveCamera(delta);
        audio.listenAt(camera.position.x, camera.position.y, camera.zoom);
        field.advanceDeliveries(delta);
        if (!match.started || match.finished) return;
        pending += delta * Rules.HZ;
        while (pending >= 1 && !match.finished && match.discovery() == null) {
            match.step();
            pending--;
        }
        if (match.discovery() != null) {
            beginDiscovery();
            return;
        }
        if (deliveryTime < DELIVERY && !match.finished && match.player.alive()) {
            deliveryTime = Math.min(DELIVERY, deliveryTime + delta);
            if (deliveryTime == DELIVERY) audio.play(SLOT);
        }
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
        if (audio.needsGesture()) {
            art.panel(AUDIO_X, AUDIO_Y, AUDIO_W, AUDIO_H, GOLD);
            art.label("Enable audio", AUDIO_X, AUDIO_Y, PAPER, 1.1f);
        }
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
        setup.hue.cancel();
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void pause() {
        setup.hue.cancel();
        if (match != null) match.player.cancelPlacement();
        appPaused = true;
        panning = false;
        consumeKey = -1;
    }

    @Override
    public void resume() {
        appPaused = false;
        skipDelta = true;
    }

    @Override
    public void dispose() {
        art.dispose();
    }
}
