package com.example.ytcraft;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import org.joml.Matrix3x2f;

import java.util.concurrent.CompletableFuture;

// Small video window on the side of the screen while you play
class MiniPlayer {
    private static boolean applied;
    private static int ticks;
    private static boolean shorts;

    // Shorts: show only the video, cropped to fill the tall window
    private static final String SHORT_ONLY = """
            var v = Array.from(document.querySelectorAll('video')).find(x => !x.paused)
                || document.querySelector('#shorts-player video');
            var old = document.getElementById('ytcraft-mini');
            if (old && old.dataset.kind !== 'short') old.remove();
            if (v) {
              document.querySelectorAll('.ytcraft-v,.ytcraft-a').forEach(e => e.classList.remove('ytcraft-v', 'ytcraft-a'));
              v.classList.add('ytcraft-v');
              for (var p = v.parentElement; p && p !== document.body; p = p.parentElement) p.classList.add('ytcraft-a');
              if (!document.getElementById('ytcraft-mini')) {
                var s = document.createElement('style');
                s.id = 'ytcraft-mini';
                s.dataset.kind = 'short';
                s.textContent = 'html,body{overflow:hidden!important}body *{visibility:hidden!important}'
                  + '.ytcraft-a{transform:none!important;contain:none!important;filter:none!important;perspective:none!important;'
                  + 'will-change:auto!important;container-type:normal!important;clip-path:none!important}'
                  + 'video.ytcraft-v{visibility:visible!important;position:fixed!important;left:0!important;top:0!important;'
                  + 'width:100vw!important;height:100vh!important;object-fit:cover!important;transform:none!important;z-index:2147483647!important}';
                document.head.appendChild(s);
              }
            }""";

    // Makes the YouTube video fill the whole page, or puts the page back to normal
    private static final String VIDEO_ONLY = """
            if (!document.getElementById('ytcraft-mini') && document.querySelector('#movie_player video')) {
              var s = document.createElement('style');
              s.id = 'ytcraft-mini';
              s.textContent = '#movie_player{position:fixed!important;inset:0!important;width:100vw!important;height:100vh!important;z-index:999999!important;background:#000}'
                + '#movie_player video{width:100%!important;height:100%!important;left:0!important;top:0!important;object-fit:contain}'
                + '#masthead-container{display:none!important}';
              document.head.appendChild(s);
              window.dispatchEvent(new Event('resize'));
            }""";
    private static final String NORMAL = """
            var s = document.getElementById('ytcraft-mini');
            document.querySelectorAll('.ytcraft-v,.ytcraft-a').forEach(e => e.classList.remove('ytcraft-v', 'ytcraft-a'));
            if (s) { s.remove(); window.dispatchEvent(new Event('resize')); }""";

    static void tick(Minecraft client) {
        if (!YTCraft.config.enabled || !YTCraft.config.miniPlayer
                || client.gui.screen() instanceof BrowserScreen) return;
        if (YTCraft.browser == null) {
            CompletableFuture<MCEFApi> future = MCEFApi.getInstanceFuture();
            if (!future.isDone() || future.isCompletedExceptionally()) return;
            YTCraft.browser = future.join().createBrowser(YTCraft.config.homeUrl, false);
            applied = false;
        }
        boolean nowShorts = YTCraft.browser.getCefBrowser().getURL().contains("/shorts/");
        if (!applied || nowShorts != shorts) {
            if (applied) run(NORMAL);
            shorts = nowShorts;
            if (shorts) YTCraft.browser.resize(360, 640);
            else YTCraft.browser.resize(640, 360);
            YTCraft.browser.setFocus(false);
            applied = true;
            ticks = 0;
        }
        if (ticks++ % 5 == 0) run(shorts ? SHORT_ONLY : VIDEO_ONLY);   // again after page changes
    }

    static void restore() {
        applied = false;
        if (YTCraft.browser != null) run(NORMAL);
    }

    private static void run(String js) {
        var cef = YTCraft.browser.getCefBrowser();
        cef.executeJavaScript(js, cef.getURL(), 0);
    }

    static void render(GuiGraphicsExtractor g) {
        if (!YTCraft.config.enabled || !YTCraft.config.miniPlayer || YTCraft.browser == null
                || Minecraft.getInstance().gui.screen() instanceof BrowserScreen) return;
        GpuTextureView view = YTCraft.browser.getTextureView();
        if (view == null) return;
        int w = g.guiWidth() * YTCraft.config.miniPercent / 100;
        int h = w * 9 / 16;
        if (shorts) {
            h = Math.min(g.guiHeight() * YTCraft.config.miniPercent * 2 / 100, g.guiHeight() - 8);
            w = h * 9 / 16;
        }
        int x = YTCraft.config.miniOnLeft ? 4 : g.guiWidth() - w - 4;
        int y = (g.guiHeight() - h) / 2;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        g.guiRenderState.addGuiElement(new BlitRenderState(
                GuiPipeline.TEXTURED,
                TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(g.pose()),
                x, y, x + w, y + h,
                0.0F, 1.0F, 0.0F, 1.0F,
                0xFFFFFFFF,
                g.scissorStack.peek()));
    }
}
