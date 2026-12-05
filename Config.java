package com.reelcraft;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    public static final int[] FPS_OPTIONS = {24, 30, 60};
    public static final int[] WIDTH_OPTIONS = {854, 1280, 1920};

    public static int fps = 30;
    public static int maxWidth = 1280;

    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("reelcraft.properties");
    }

    public static void load() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
            fps = pick(p.getProperty("fps"), FPS_OPTIONS, 30);
            maxWidth = pick(p.getProperty("maxWidth"), WIDTH_OPTIONS, 1280);
        } catch (IOException ignored) {
            // pierwszy start - zostaja domyslne
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("fps", Integer.toString(fps));
        p.setProperty("maxWidth", Integer.toString(maxWidth));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Reelcraft");
        } catch (IOException ignored) {
        }
    }

    public static int next(int[] options, int current) {
        for (int i = 0; i < options.length; i++) {
            if (options[i] == current) return options[(i + 1) % options.length];
        }
        return options[0];
    }

    private static int pick(String raw, int[] options, int fallback) {
        try {
            int v = Integer.parseInt(raw);
            for (int o : options) if (o == v) return v;
        } catch (Exception ignored) {
        }
        return fallback;
    }
}
