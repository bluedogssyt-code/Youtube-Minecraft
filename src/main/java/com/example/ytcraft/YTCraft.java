package com.example.ytcraft;

import com.mojang.blaze3d.platform.InputConstants;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLScancode;

public class YTCraft implements ClientModInitializer {
    static Config config;
    static MCEFBrowser browser;   // kept here so audio can continue after closing the screen

    @Override
    public void onInitializeClient() {
        config = Config.load();
        if (config.autoUpdate) Updater.start();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("ytcraft", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ytcraft.open", InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_KP_2, category));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ytcraft.toggle", InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_INSERT, category));
        KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ytcraft.settings", InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_PAUSE, category));
        KeyMapping mini = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ytcraft.mini", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, category));
        KeyMapping nextShort = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ytcraft.next", InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_KP_3, category));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("ytcraft", "mini_player"), MiniPlayer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                setEnabled(!config.enabled);
                tell(client, "YTCraft: " + (config.enabled ? "ON" : "OFF"));
            }
            while (mini.consumeClick()) {
                if (!config.enabled) {
                    tell(client, "YTCraft is off. Press the toggle key to turn it on.");
                    continue;
                }
                config.miniPlayer = !config.miniPlayer;
                config.save();
                if (!config.miniPlayer) {
                    if (config.keepPlaying) MiniPlayer.restore();
                    else closeBrowser();
                }
                tell(client, "Mini player: " + (config.miniPlayer ? "ON" : "OFF"));
            }
            MiniPlayer.tick(client);
            ShortsScroll.tick();
            if (Updater.message != null && client.player != null) {
                tell(client, Updater.message);
                Updater.message = null;
            }
            while (nextShort.consumeClick()) {
                if (config.enabled) ShortsScroll.next();
            }
            while (settings.consumeClick()) {
                if (!config.enabled) tell(client, "YTCraft is off. Press the toggle key to turn it on.");
                else if (client.gui.screen() == null) client.gui.setScreen(new SettingsScreen(null));
            }
            while (open.consumeClick()) {
                if (!config.enabled) tell(client, "YTCraft is off. Press the toggle key to turn it on.");
                else if (client.gui.screen() == null) client.gui.setScreen(new BrowserScreen());
            }
        });
    }

    static void setEnabled(boolean enabled) {
        config.enabled = enabled;
        config.save();
        if (!enabled) closeBrowser();
    }

    static void closeBrowser() {
        if (browser != null) {
            browser.close();
            browser = null;
            MiniPlayer.restore();
        }
    }

    private static void tell(Minecraft client, String message) {
        if (client.player != null) client.player.sendOverlayMessage(Component.literal(message));
    }
}
