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
import com.badlogic.gdx.utils.IntSet;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.epicness.ancientplace.Buttons.Button;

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
    private static final Button ENABLE_AUDIO = new Button(640, 246, 180, 40);
    private static final Button DISMISS_DISCOVERY = new Button(640, 360, 1280, 720);
    private final Art art = new Art();
    private final Buttons buttons = new Buttons();
    private final GameAudio audio;
    private final Controls controls;
    private final Codex codex;
    private final CodexView codexView = new CodexView(art);
    private final Battlefield field = new Battlefield(art);
    private final Hud overlay = new Hud(art, buttons);
    private final Setup setup;
    private final HueProfile profile;
    private final Random random = new Random();
    private final Match backdrop = new Match(new Random(39), false);
    private Match match;
    private Site selectedBuilding;
    private float pending, introTime, deliveryTime, welcomeTime, postMatchTicks;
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
    private boolean controlsOpen, codexOpen, appPaused, skipDelta;
    private final IntSet consumedKeys = new IntSet();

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
            if (appPaused || consumedKeys.contains(keycode)) return true;
            boolean confirm = isConfirmKey(keycode);
            if (confirm) consumedKeys.add(keycode);
            if (setup.hue.active()) return true;
            if (welcome) {
                showSetup();
                return true;
            }
            audio.gesture();
            if (discovery != null) {
                if ((confirm || keycode == SPACE || keycode == ESCAPE) && discovery.ready()) {
                    consumedKeys.add(keycode);
                    dismissDiscovery();
                }
                return true;
            }
            if (codexOpen) {
                if (keycode == ESCAPE) {
                    consumedKeys.add(keycode);
                    closeCodex();
                }
                return true;
            }
            if (controlsOpen) {
                if (keycode == ESCAPE || confirm) {
                    consumedKeys.add(keycode);
                    setControls(false);
                }
                return true;
            }
            if (keycode == ESCAPE && (match == null || !opening())) {
                consumedKeys.add(keycode);
                openControls(Controls.Panel.SETTINGS);
                return true;
            }
            if (!confirm) return false;
            if (match == null) startMatch();
            else if (match.finished) {
                if (showResults()) showSetup();
            } else if (match.defeatChoice()) showSetup();
            else if (!opening()) confirmOpening();
            return true;
        }

        @Override
        public boolean keyUp(int keycode) {
            return consumedKeys.remove(keycode);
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
                hud.unproject(mouse.set(x, y));
                layoutButtons();
                if (buttons.press(mouse.x, mouse.y)) {
                    if (!welcome) audio.gesture();
                    return true;
                }
            }
            if (welcome) {
                showSetup();
                return true;
            }
            audio.gesture();
            if (discovery != null || codexOpen) return true;
            if (controlsOpen) {
                if (left) controls.beginSlider(mouse.x, mouse.y);
                return true;
            }
            if (match != null && opening()) return true;
            if (match == null) {
                if (!left) return false;
                setup.beginHue(mouse.x, mouse.y);
                return true;
            }
            if (left) {
                if (match.finished) return true;
                Faction player = match.player;
                if (!player.alive() || player.held != null) return true;
                int slot = overlay.hand.slotAt(mouse.x, mouse.y, player.hand);
                if (!match.started) {
                    if (slot >= 0) match.toggle(slot);
                } else {
                    if (Hud.purchaseSlot(mouse.x, mouse.y)) {
                        if (deliveryTime >= DELIVERY && player.takePurchase()) beginDrag();
                        return true;
                    }
                    if (slot >= 0) {
                        if (player.take(slot)) beginDrag();
                        return true;
                    }
                    if (overlay.blocksPlacement(mouse.x, mouse.y)) return true;
                    world.unproject(mouse.set(x, y));
                    Site previous = selectedBuilding;
                    selectedBuilding = player.buildingAt(mouse.x, mouse.y);
                    if (selectedBuilding != null && selectedBuilding != previous) audio.play(SELECT);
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
            if (pointer != 0 || appPaused) return true;
            hud.unproject(mouse.set(x, y));
            buttons.move(mouse.x, mouse.y);
            if (controlsOpen && !codexOpen) controls.dragSlider(mouse.x);
            if (controlsOpen || codexOpen || discovery != null) return true;
            if (setup.hue.active()) {
                setup.hue.drag(Setup.hueFraction(mouse.x));
                return true;
            }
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
            if (appPaused) return true;
            if (setup.hue.active()) {
                if (button == Input.Buttons.LEFT) {
                    hud.unproject(mouse.set(x, y));
                    setup.hue.release(Setup.hueFraction(mouse.x));
                }
                return true;
            }
            if (!welcome || !audio.needsGesture()) audio.gesture();
            if (button == Input.Buttons.LEFT) {
                hud.unproject(mouse.set(x, y));
                controls.endSlider();
                layoutButtons();
                if (buttons.release(mouse.x, mouse.y)) return true;
            }
            if (controlsOpen || codexOpen || discovery != null) {
                if (match != null && button == Input.Buttons.LEFT) match.player.cancelPlacement();
                return true;
            }
            if (button == Input.Buttons.LEFT && match != null && match.started && !match.finished && match.player.held != null) {
                boolean allowed = dropOnBattlefield(x, y);
                world.unproject(mouse.set(x, y));
                Card card = match.player.held;
                boolean returns = match.player.canReturnHeld();
                Placement placement = match.player.release(mouse.x, mouse.y, allowed);
                GameAudio.Cue cue = releaseCue(card, placement.status, returns);
                if (cue != null) audio.play(cue);
            }
            if (button == Input.Buttons.RIGHT) panning = false;
            return true;
        }

        @Override
        public boolean touchCancelled(int x, int y, int pointer, int button) {
            if (pointer == 0 && button == Input.Buttons.LEFT) {
                buttons.cancel();
                controls.endSlider();
            }
            if (pointer == 0 && setup.hue.active()) {
                setup.hue.cancel();
                return true;
            }
            if (pointer == 0 && button == Input.Buttons.LEFT && match != null && match.player.held != null) {
                if (match.player.canReturnHeld()) audio.play(RETURN);
                match.player.cancelPlacement();
                return true;
            }
            return false;
        }
    };

    private void beginDrag() {
        selectedBuilding = null;
        audio.play(PICKUP);
    }

    static boolean isConfirmKey(int keycode) { return keycode == ENTER || keycode == NUMPAD_ENTER; }

    static GameAudio.Cue releaseCue(Card card, Placement.Status status, boolean returns) {
        if (status == Placement.Status.GOLD) return NO_GOLD;
        if (status == Placement.Status.OUTSIDE) return returns ? RETURN : null;
        if (status != Placement.Status.VALID) return BLOCKED;
        if (card == Card.PICKAXE) return PICKAXE;
        if (card == Card.CAMP) return IGNITE;
        if (card.building()) return BUILD;
        return card.targeted() ? EQUIP : PLACE;
    }

    private void layoutButtons() {
        buttons.clearLayout();
        if (appPaused) return;
        if (welcome) {
            if (audio.needsGesture()) buttons.add(ENABLE_AUDIO, audio::gesture);
        } else if (discovery != null) {
            if (discovery.ready()) buttons.add(DISMISS_DISCOVERY, this::dismissDiscovery);
        } else if (codexOpen) {
            buttons.add(CodexView.BACK, this::closeCodex);
        } else if (controlsOpen) {
            controls.layoutButtons(buttons, this::openCodex, () -> setControls(false));
        } else if (match == null || !opening()) {
            if (setup.hue.active()) return;
            buttons.add(Controls.GEAR, () -> openControls(Controls.Panel.SETTINGS));
            buttons.add(Controls.HELP, () -> openControls(Controls.Panel.CONTROLS));
            if (match == null) {
                buttons.add(CodexView.SETUP, this::openCodex);
                setup.layoutButtons(buttons, this::startMatch);
            } else if (match.finished) {
                if (showResults()) buttons.add(Hud.PLAY_AGAIN, this::showSetup);
            } else if (!match.started) {
                buttons.add(Hud.KEEP, this::confirmOpening);
            } else if (match.defeatChoice()) {
                buttons.add(Hud.EARLY_PLAY_AGAIN, this::showSetup);
                buttons.add(Hud.KEEP_SPECTATING, () -> match.spectating = true);
            } else if (match.player.alive() && match.player.held == null) {
                Faction player = match.player;
                if (player.route != null) buttons.add(Hud.HOLD, () -> {
                    player.route = null;
                    audio.play(HOLD);
                });
                if (selectedBuilding != null && selectedBuilding.type != null) buttons.add(Hud.DEMOLISH, () -> {
                    if (player.demolish(selectedBuilding)) audio.play(DEMOLISH);
                    selectedBuilding = null;
                });
            }
        }
    }

    private void updateButtonHover() {
        layoutButtons();
        buttons.move(mouse.x, mouse.y);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    private void startMatch() {
        List<Card> bag = setup.startingCards();
        if (bag == null) return;
        match = new Match(random, setup.side(), bag, codex);
        selectedBuilding = null;
        audio.newMatch();
        match.events = audio;
        match.onComplete = profile::completeMatch;
        art.playerHue(setup.side(), profile.hue());
        field.clearDeliveries();
        match.shop.purchases = this::purchased;
        pending = 0;
        postMatchTicks = 0;
        overlay.hand.clear();
        buttons.cancel();
        deliveryTime = DELIVERY;
        introTime = -1;
        camera.position.set(0, OPEN_Y, 0);
        camera.zoom = OVERVIEW;
        audio.score.opening();
    }

    private void showSetup() {
        welcome = false;
        match = null;
        selectedBuilding = null;
        panning = false;
        overlay.hand.clear();
        buttons.cancel();
        audio.quietField();
        audio.score.setup();
        audio.gesture();
    }

    private void setControls(boolean open) {
        controlsOpen = open;
        if (match != null) audio.score.pauseMenu(open);
        panning = false;
        buttons.cancel();
        overlay.hand.clear();
        controls.endSlider();
        if (open) {
            if (match != null) match.player.cancelPlacement();
            audio.quietField();
        }
        else skipDelta = true;
    }

    private void openControls(Controls.Panel panel) {
        controls.open(panel);
        setControls(true);
    }

    private void openCodex() {
        buttons.cancel();
        codexOpen = true;
        audio.beginInterlude(true);
    }

    private void closeCodex() {
        buttons.cancel();
        codexOpen = false;
        audio.endInterlude();
    }

    private void beginDiscovery() {
        buttons.cancel();
        overlay.hand.clear();
        returnCamera.set(camera.position.x, camera.position.y);
        returnZoom = camera.zoom;
        panning = false;
        pending = 0;
        audio.beginInterlude(false);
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
            audio.score.battle(0);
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
            && !Controls.isButton(mouse.x, mouse.y) && !overlay.blocksPlacement(mouse.x, mouse.y)
            && (selectedBuilding == null || !Hud.DEMOLISH.contains(mouse.x, mouse.y));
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
        float limit = Rules.BATTLEFIELD_EDGE;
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
            updateButtonHover();
            setup.draw(mouse.x, mouse.y, buttons);
            controls.drawButtons(buttons);
            codexView.drawButton(CodexView.SETUP, buttons);
            drawModal();
            art.batch.end();
            return;
        }

        boolean advancing = !controlsOpen && !codexOpen && discovery == null && !appPaused;
        if (advancing) {
            updateMatch(skipDelta ? 0 : delta);
            if (match.finished) {
                audio.score.finish();
                if (discovery == null && showResults()) audio.score.results(match.winner, match.player);
            } else if (match.started) {
                audio.score.battle(match.ticks);
            }
            skipDelta = false;
        }
        if (discovery != null) {
            if (!appPaused) {
                discovery.advance(skipDelta ? 0 : delta, camera, audio);
                skipDelta = false;
            }
            beginWorld();
            field.draw(match, null, camera.zoom, null, 0, match.ticks);
            discovery.drawWorld(art, camera);
            art.batch.end();
            beginHud();
            hud.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
            updateButtonHover();
            discovery.drawEntry(art, buttons.highlight(DISMISS_DISCOVERY));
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
        boolean equipping = canOrder && player.held != null && player.held.targeted();
        field.draw(match, hover, camera.zoom, preview, uiOpacity, visualTick());
        if (equipping) field.drawEquipTargets(match, placement.target);
        if (placement != null && player.held == Card.CAMP && onBattlefield) {
            field.drawCampfire(placement.x, placement.y, placement.legal() ? GOLD : Art.color(Side.NORTH), true);
        } else if (placement != null && placement.legal() && player.held.creature()) {
            field.drawCreaturePreview(player, placement);
        }
        if (canOrder && selectedBuilding != null) field.drawSelectedBuilding(selectedBuilding);
        art.batch.end();
        if (uiOpacity <= 0) return;
        beginHud();
        hud.unproject(mouse.set(pointerX, pointerY));
        updateButtonHover();
        if (advancing && player.held == null && player.alive() && !match.finished) overlay.hand.hover(mouse.x, mouse.y, player.hand);
        else overlay.hand.clear();
        Vector2 delivery = null;
        if (deliveryTime < DELIVERY) {
            float t = Interpolation.smooth.apply(deliveryTime / DELIVERY);
            delivery = deliveryPosition.set(MathUtils.lerp(deliveryOrigin.x, Hud.PURCHASE_X, t),
                MathUtils.lerp(deliveryOrigin.y, Hud.PURCHASE_Y, t));
        }
        art.opacity = uiOpacity;
        overlay.draw(match, mouse.x, mouse.y, placement, fallback, delivery, selectedBuilding, showResults());
        controls.drawButtons(buttons);
        art.opacity = 1;
        drawModal();
        art.batch.end();
    }

    private void drawModal() {
        if (codexOpen) codexView.draw(codex, buttons);
        else if (controlsOpen) controls.draw(codexView, buttons);
    }

    private void updateMatch(float delta) {
        if (opening()) animateOpening(delta);
        else moveCamera(delta);
        audio.listenAt(camera.position.x, camera.position.y, camera.zoom);
        field.advanceDeliveries(delta);
        if (match.finished) {
            postMatchTicks = Math.min(Rules.SKULL_TICKS, postMatchTicks + delta * Rules.HZ);
            return;
        }
        if (!match.started) return;
        pending += delta * Rules.HZ;
        while (pending >= 1 && !match.finished && match.discovery() == null) {
            match.step();
            audio.afterTick(match);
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

    private float visualTick() {
        return match.ticks + (match.finished ? postMatchTicks : pending);
    }

    private boolean showResults() {
        if (!match.finished) return false;
        List<DeathEffect> deaths = match.combat.deaths;
        return deaths.isEmpty() || visualTick() - deaths.get(deaths.size() - 1).tick >= Rules.SKULL_TICKS;
    }

    private void drawWelcome(float delta) {
        welcomeTime += delta;
        camera.position.set(240 * MathUtils.sin(welcomeTime * .19f),
            125 * MathUtils.sin(welcomeTime * .14f), 0);
        camera.zoom = OVERVIEW * .88f;
        beginWorld();
        field.draw(backdrop, null, camera.zoom, null, 0, 0);
        art.batch.end();
        beginHud();
        art.shapes.filledRectangle(0, 0, 1280, 720, WELCOME_SHADE);
        art.heading(AncientPlaceGame.TITLE, 640, 446, PAPER, 6.4f);
        art.opacity = .75f + .25f * MathUtils.cos(welcomeTime * 2.25f);
        art.label("Press any button", 640, 319, GOLD, 1.65f);
        art.opacity = 1;
        if (audio.needsGesture()) {
            hud.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
            updateButtonHover();
            buttons.draw(art, ENABLE_AUDIO, GOLD, 2);
            art.label("Enable audio", ENABLE_AUDIO.x, ENABLE_AUDIO.y, PAPER, 1.1f);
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
        buttons.cancel();
        controls.endSlider();
        setup.hue.cancel();
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void pause() {
        buttons.cancel();
        controls.endSlider();
        setup.hue.cancel();
        if (match != null) match.player.cancelPlacement();
        appPaused = true;
        panning = false;
        consumedKeys.clear();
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
