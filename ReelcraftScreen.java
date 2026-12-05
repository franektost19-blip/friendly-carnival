package com.reelcraft;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ReelcraftScreen extends Screen {
    private final Screen parent;
    private int hintY;

    public ReelcraftScreen(Screen parent) {
        super(Text.literal("Reelcraft"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 220;
        int h = 20;
        int x = width / 2 - w / 2;
        int y = height / 4;

        addDrawableChild(ButtonWidget.builder(recLabel(), b -> {
            Recorder.toggle(client);
            close();
        }).dimensions(x, y, w, h).build());

        y += 30;
        addDrawableChild(ButtonWidget.builder(fpsLabel(), b -> {
            Config.fps = Config.next(Config.FPS_OPTIONS, Config.fps);
            Config.save();
            b.setMessage(fpsLabel());
        }).dimensions(x, y, w, h).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(widthLabel(), b -> {
            Config.maxWidth = Config.next(Config.WIDTH_OPTIONS, Config.maxWidth);
            Config.save();
            b.setMessage(widthLabel());
        }).dimensions(x, y, w, h).build());

        hintY = y + h + 6;

        y += 44;
        addDrawableChild(ButtonWidget.builder(Text.literal("Otwórz folder z nagraniami"), b -> {
            try {
                Path dir = Recorder.videosDir();
                Files.createDirectories(dir);
                Util.getOperatingSystem().open(dir.toUri());
            } catch (IOException ignored) {
            }
        }).dimensions(x, y, w, h).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(x, y, w, h).build());
    }

    private static Text recLabel() {
        return Recorder.isRecording()
                ? Text.literal("■ Zatrzymaj nagrywanie")
                : Text.literal("● Rozpocznij nagrywanie");
    }

    private static Text fpsLabel() {
        return Text.literal("Klatki na sekundę: " + Config.fps);
    }

    private static Text widthLabel() {
        return Text.literal("Maks. szerokość wideo: " + Config.maxWidth + " px");
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 4 - 20, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Zmiany jakości działają od następnego nagrania"),
                width / 2, hintY, 0xA0A0A0);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
