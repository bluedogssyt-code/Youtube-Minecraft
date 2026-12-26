package com.example.ytcraft;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

public class SettingsScreen extends Screen {
    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Component.literal("YTCraft Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = YTCraft.config;
        int x = width / 2 - 100;
        addRenderableWidget(Button.builder(onOff("Mod enabled", true), b -> {
            YTCraft.setEnabled(false);
            minecraft.gui.setScreen(null);   // turn it back on with the toggle key
        }).bounds(x, 40, 200, 20).build());
        addRenderableWidget(Button.builder(onOff("Keep playing when closed", c.keepPlaying), b -> {
            c.keepPlaying = !c.keepPlaying;
            b.setMessage(onOff("Keep playing when closed", c.keepPlaying));
        }).bounds(x, 64, 200, 20).build());
        addRenderableWidget(new Slider(x, 88, (c.windowPercent - 40) / 60.0,
                v -> c.windowPercent = 40 + (int) Math.round(v * 60),
                v -> "Browser size: " + (40 + (int) Math.round(v * 60)) + "%"));
        addRenderableWidget(new Slider(x, 112, (c.resolution - 1) / 3,
                v -> c.resolution = 1 + v * 3,
                v -> String.format(Locale.ROOT, "Page resolution: %.1fx", 1 + v * 3)));
        addRenderableWidget(Button.builder(side(), b -> {
            c.miniOnLeft = !c.miniOnLeft;
            b.setMessage(side());
        }).bounds(x, 136, 200, 20).build());
        addRenderableWidget(new Slider(x, 160, (c.miniPercent - 15) / 35.0,
                v -> c.miniPercent = 15 + (int) Math.round(v * 35),
                v -> "Mini player size: " + (15 + (int) Math.round(v * 35)) + "%"));
        addRenderableWidget(Button.builder(onOff("Auto Shorts", c.autoScrollShorts), b -> {
            c.autoScrollShorts = !c.autoScrollShorts;
            b.setMessage(onOff("Auto Shorts", c.autoScrollShorts));
        }).bounds(x, 184, 98, 20).build());
        addRenderableWidget(Button.builder(onOff("Skip ads", c.skipAds), b -> {
            c.skipAds = !c.skipAds;
            b.setMessage(onOff("Skip ads", c.skipAds));
        }).bounds(x + 102, 184, 98, 20).build());
        addRenderableWidget(Button.builder(onOff("Auto update", c.autoUpdate), b -> {
            c.autoUpdate = !c.autoUpdate;
            b.setMessage(onOff("Auto update", c.autoUpdate));
        }).bounds(x, 208, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(x + 102, 208, 98, 20).build());
    }

    private static Component side() {
        return Component.literal("Mini player side: " + (YTCraft.config.miniOnLeft ? "LEFT" : "RIGHT"));
    }

    private static Component onOff(String label, boolean on) {
        return Component.literal(label + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        g.centeredText(font, title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        YTCraft.config.save();
    }

    private static class Slider extends AbstractSliderButton {
        private final DoubleConsumer apply;
        private final DoubleFunction<String> label;

        Slider(int x, int y, double start, DoubleConsumer apply, DoubleFunction<String> label) {
            super(x, y, 200, 20, Component.literal(label.apply(start)), start);
            this.apply = apply;
            this.label = label;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label.apply(value)));
        }

        @Override
        protected void applyValue() {
            apply.accept(value);
        }
    }
}
