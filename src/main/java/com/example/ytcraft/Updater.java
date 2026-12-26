package com.example.ytcraft;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

// Downloads newer builds from the GitHub releases page and swaps the jar after the game closes
public class Updater {
    private static final String LATEST = "https://api.github.com/repos/bluedogssyt-code/Youtube-Minecraft/releases/latest";
    static volatile String message;   // shown to the player once they are in a world

    static void start() {
        Thread thread = new Thread(Updater::check, "YTCraft updater");
        thread.setDaemon(true);
        thread.start();
    }

    private static void check() {
        try {
            ModContainer mod = FabricLoader.getInstance().getModContainer("ytcraft").orElseThrow();
            Path jar = mod.getOrigin().getPaths().get(0);
            if (!jar.toString().endsWith(".jar")) return;

            HttpClient http = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(10)).build();
            HttpResponse<String> info = http.send(HttpRequest.newBuilder(URI.create(LATEST)).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (info.statusCode() != 200) return;
            JsonObject release = JsonParser.parseString(info.body()).getAsJsonObject();
            String latest = release.get("tag_name").getAsString().substring(1);
            if (number(latest) <= number(mod.getMetadata().getVersion().getFriendlyString())) return;

            String url = release.getAsJsonArray("assets").get(0).getAsJsonObject()
                    .get("browser_download_url").getAsString();
            Path pending = FabricLoader.getInstance().getConfigDir().resolve("ytcraft-update.tmp");
            HttpResponse<Path> download = http.send(HttpRequest.newBuilder(URI.create(url)).build(),
                    HttpResponse.BodyHandlers.ofFile(pending));
            if (download.statusCode() != 200) return;

            // A second copy runs the swap, so the file being moved is not in use
            Path helper = Files.createTempFile("ytcraft-updater", ".jar");
            Files.copy(pending, helper, StandardCopyOption.REPLACE_EXISTING);
            String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    new ProcessBuilder(java, "-cp", helper.toString(), Swap.class.getName(),
                            pending.toString(), jar.toString())
                            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start();
                } catch (Exception e) {
                    System.err.println("[YTCraft] Could not install update: " + e);
                }
            }));
            message = "YTCraft " + latest + " downloaded. Restart the game to use it.";
        } catch (Exception e) {
            System.err.println("[YTCraft] Update check failed: " + e);
        }
    }

    private static long number(String version) {
        return Long.parseLong(version.substring(version.lastIndexOf('.') + 1));
    }
}
