package com.reelcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Powiadomienie w prawym dolnym rogu ekranu. */
public final class Toast {
    private static final long FADE_MS = 400;

    private static String title = "";
    private static String sub = "";
    private static int rgb;
    private static long startMs;
    private static long durationMs;

    private Toast() {}

    public static void show(String t, String s, int accentRgb, long ms) {
        title = t;
        sub = s;
        rgb = accentRgb;
        startMs = System.currentTimeMillis();
        durationMs = ms;
    }

    public static void render(DrawContext ctx) {
        if (title.isEmpty()) return;
        long elapsed = System.currentTimeMillis() - startMs;
        if (elapsed > durationMs) {
            title = "";
            return;
        }
        float a = elapsed > durationMs - FADE_MS ? (durationMs - elapsed) / (float) FADE_MS : 1f;
        int al = Math.max(8, (int) (a * 255));

        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int w = Math.max(tr.getWidth(title), tr.getWidth(sub)) + 22;
        int h = sub.isEmpty() ? 24 : 34;
        int x = ctx.getScaledWindowWidth() - w - 8;
        int y = ctx.getScaledWindowHeight() - h - 8;

        ctx.fill(x, y, x + w, y + h, (((int) (al * 0.8f)) << 24) | 0x101010);
        ctx.fill(x, y, x + 3, y + h, (al << 24) | rgb);
        ctx.drawText(tr, title, x + 10, y + 6, (al << 24) | 0xFFFFFF, false);
        if (!sub.isEmpty()) {
            ctx.drawText(tr, sub, x + 10, y + 19, (al << 24) | 0xAAAAAA, false);
        }
    }
}
