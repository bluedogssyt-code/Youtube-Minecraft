package com.example.ytcraft;

// Moves to the next YouTube Short when the current one finishes
class ShortsScroll {
    private static int ticks;

    private static final String SCRIPT = """
            window.__ytcAuto = %s;
            window.__ytcSkip = %s;
            if (!window.__ytcAds) {
              window.__ytcAds = setInterval(function () {
                if (!window.__ytcSkip) return;
                var skip = document.querySelector('.ytp-skip-ad-button, .ytp-ad-skip-button, .ytp-ad-skip-button-modern');
                if (skip) skip.click();
              }, 500);
            }
            if (!window.__ytcTimer) {
              var last = 0, src = '', wait = 0;
              window.__ytcTimer = setInterval(function () {
                if (!window.__ytcAuto || !location.pathname.startsWith('/shorts/')) return;
                var v = Array.from(document.querySelectorAll('video')).find(x => !x.paused && x.duration > 0);
                if (!v) return;
                if (location.pathname !== src) { src = location.pathname; last = 0; }
                var ended = v.duration - v.currentTime < 0.3
                    || (last > v.duration - 1.5 && v.currentTime < 1);
                last = v.currentTime;
                if (ended && Date.now() > wait) {
                  wait = Date.now() + 1500;
                  var next = document.querySelector('#navigation-button-down button');
                  if (next) next.click();
                }
              }, 200);
            }""";

    static void next() {
        if (YTCraft.browser == null) return;
        var cef = YTCraft.browser.getCefBrowser();
        cef.executeJavaScript("if (location.pathname.startsWith('/shorts/')) document.querySelector('#navigation-button-down button')?.click();", cef.getURL(), 0);
    }

    static void tick() {
        if (YTCraft.browser == null || ticks++ % 20 != 0) return;
        var cef = YTCraft.browser.getCefBrowser();
        cef.executeJavaScript(SCRIPT.formatted(YTCraft.config.autoScrollShorts, YTCraft.config.skipAds), cef.getURL(), 0);
    }
}
