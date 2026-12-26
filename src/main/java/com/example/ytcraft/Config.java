package com.example.ytcraft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean enabled = true;
    public boolean keepPlaying = true;
    public int windowPercent = 80;     // size of the browser on screen
    public double resolution = 2.0;    // page pixels per GUI unit
    public boolean miniPlayer = false;
    public boolean miniOnLeft = false;
    public int miniPercent = 30;       // mini player width, % of screen
    public boolean autoScrollShorts = false;
    public boolean skipAds = true;
    public boolean autoUpdate = true;
    public String homeUrl = "https://www.youtube.com";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ytcraft.json");

    static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) {
                    c.windowPercent = Math.clamp(c.windowPercent, 40, 100);
                    c.resolution = Math.clamp(c.resolution, 1.0, 4.0);
                    c.miniPercent = Math.clamp(c.miniPercent, 15, 50);
                    return c;
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[YTCraft] Could not read config: " + e);
        }
        return new Config();
    }

    void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[YTCraft] Could not save config: " + e);
        }
    }
}
