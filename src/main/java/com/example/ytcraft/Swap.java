package com.example.ytcraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

// Uses only plain Java, because it runs on its own after Minecraft closes
public class Swap {
    // Runs after the game exits: retry until Windows releases the old jar
    public static void main(String[] args) throws InterruptedException {
        for (int attempt = 0; attempt < 60; attempt++) {
            try {
                Files.move(Path.of(args[0]), Path.of(args[1]), StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (java.io.IOException e) {
                Thread.sleep(1000);
            }
        }
    }
}
