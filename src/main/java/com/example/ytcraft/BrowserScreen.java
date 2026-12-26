package com.example.ytcraft;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFApi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

public class BrowserScreen extends Screen {
    private EditBox address;
    private EditBox keyboard;          // hidden; keeps typing switched on while the page is selected
    private int bx, by, bw, bh;       // browser rectangle in GUI units
    private boolean pageFocused = true;
    private boolean openingSettings;

    public BrowserScreen() {
        super(Component.literal("YouTube"));
    }

    @Override
    protected void init() {
        openingSettings = false;
        bw = width * YTCraft.config.windowPercent / 100;
        bh = (height - 28) * YTCraft.config.windowPercent / 100;
        bx = (width - bw) / 2;
        by = 28 + (height - 28 - bh) / 2;

        button("<", 4, 20, () -> { if (YTCraft.browser != null) YTCraft.browser.getCefBrowser().goBack(); });
        button(">", 26, 20, () -> { if (YTCraft.browser != null) YTCraft.browser.getCefBrowser().goForward(); });
        button("Home", 48, 40, () -> load(YTCraft.config.homeUrl));
        address = new EditBox(font, 92, 4, width - 206, 20, Component.literal("Search or URL"));
        address.setMaxLength(2048);
        addRenderableWidget(address);
        button("Go", width - 110, 30, this::submit);
        button("Settings", width - 76, 72, () -> {
            openingSettings = true;
            minecraft.gui.setScreen(new SettingsScreen(this));
        });
        keyboard = new EditBox(font, -200, -200, 100, 20, Component.literal("Page typing"));
        addWidget(keyboard);
        if (pageFocused) setFocused(keyboard);
        createOrResize();
    }

    private void button(String label, int x, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, 4, w, 20).build());
    }

    // Never block the game while the browser is downloading or starting up
    private void createOrResize() {
        if (YTCraft.browser == null) {
            CompletableFuture<MCEFApi> future = MCEFApi.getInstanceFuture();
            if (!future.isDone() || future.isCompletedExceptionally()) return;
            YTCraft.browser = future.join().createBrowser(YTCraft.config.homeUrl, false);
        }
        MiniPlayer.restore();
        YTCraft.browser.resize((int) (bw * YTCraft.config.resolution), (int) (bh * YTCraft.config.resolution));
        YTCraft.browser.setFocus(pageFocused);
    }

    @Override
    public void tick() {
        super.tick();
        if (YTCraft.browser == null) createOrResize();
    }

    private void submit() {
        String text = address.getValue().trim();
        if (text.isEmpty()) return;
        if (text.startsWith("http://") || text.startsWith("https://")) load(text);
        else if (text.startsWith("youtube.com") || text.startsWith("www.youtube.com") || text.startsWith("youtu.be")) load("https://" + text);
        else load("https://www.youtube.com/results?search_query=" + URLEncoder.encode(text, StandardCharsets.UTF_8));
    }

    private void load(String url) {
        if (YTCraft.browser != null) YTCraft.browser.getCefBrowser().loadURL(url);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        g.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0xFF202020);
        if (YTCraft.browser == null) {
            MCEFApi.Initialization init = MCEFApi.initialize();
            String status = init.getFuture().isCompletedExceptionally()
                    ? "Browser failed to start, check the game log"
                    : "Starting browser: " + init.getStage().name();
            g.centeredText(font, status, width / 2, height / 2, 0xFFFFFFFF);
            return;
        }
        GpuTextureView view = YTCraft.browser.getTextureView();
        if (view != null) {
            g.guiRenderState.addGuiElement(new BlitRenderState(
                    GuiPipeline.TEXTURED,
                    TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                    new Matrix3x2f(g.pose()),
                    bx, by, bx + bw, by + bh,
                    0.0F, 1.0F, 0.0F, 1.0F,
                    0xFFFFFFFF,
                    g.scissorStack.peek()));
        }
        if (inside(mouseX, mouseY)) g.requestCursor(YTCraft.browser.getCursorType());
    }

    private double mouseX, mouseY;

    private boolean inside(double x, double y) {
        return x >= bx && x < bx + bw && y >= by && y < by + bh;
    }

    private int pageX(double x) { return (int) ((x - bx) * YTCraft.config.resolution); }
    private int pageY(double y) { return (int) ((y - by) * YTCraft.config.resolution); }

    private MouseButtonEvent toPage(MouseButtonEvent e) {
        return new MouseButtonEvent(pageX(e.x()), pageY(e.y()), e.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        pageFocused = inside(event.x(), event.y());
        if (YTCraft.browser != null) YTCraft.browser.setFocus(pageFocused);
        if (pageFocused && YTCraft.browser != null) {
            setFocused(keyboard);
            YTCraft.browser.onMouseClicked(toPage(event), doubled);
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (pageFocused && YTCraft.browser != null) YTCraft.browser.onMouseReleased(toPage(event));
        return super.mouseReleased(event);
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = x;
        mouseY = y;
        if (YTCraft.browser != null) YTCraft.browser.onMouseMoved(pageX(x), pageY(y));
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (inside(x, y) && YTCraft.browser != null) {
            YTCraft.browser.onMouseScrolled(pageX(x), pageY(y), vertical);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (address.isFocused() && event.key() == InputConstants.KEY_RETURN) {
            submit();
            return true;
        }
        if (pageFocused && YTCraft.browser != null) {
            YTCraft.browser.onKeyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (pageFocused && YTCraft.browser != null) YTCraft.browser.onKeyReleased(event);
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (pageFocused && YTCraft.browser != null) {
            YTCraft.browser.onCharTyped(event);
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean isInputCaptured() {
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        if (!openingSettings && !YTCraft.config.keepPlaying && !YTCraft.config.miniPlayer) YTCraft.closeBrowser();
        else if (YTCraft.browser != null) YTCraft.browser.setFocus(false);
    }
}
