package com.reelcraft;

import com.mojang.blaze3d.platform.GlStateManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public final class Recorder {
    /** Ile klatek moze czekac na zakodowanie; jak koder nie nadaza, nadmiar jest pomijany. */
    private static final int SLOTS = 8;
    /** Tyle trwa powiadomienie o starcie; nagrywanie zaczyna sie po nim, zeby nie wpadlo do wideo. */
    private static final long START_TOAST_MS = 2000;

    private static final class Slot {
        final Frame frame = new Frame();
        final ByteBuffer buf;
        long timeNs;

        Slot(int w, int h) {
            buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder());
            frame.imageWidth = w;
            frame.imageHeight = h;
            frame.imageDepth = Frame.DEPTH_UBYTE;
            frame.imageChannels = 4;
            frame.imageStride = w * 4;
            frame.image = new Buffer[]{buf};
        }
    }

    private static volatile boolean recording = false;
    private static BlockingQueue<Slot> full;
    private static BlockingQueue<Slot> free;
    private static Thread worker;
    private static long captureStartNs;
    private static long nextCaptureNs;
    private static int fps;
    private static int srcW;
    private static int srcH;

    private Recorder() {}

    public static boolean isRecording() {
        return recording;
    }

    public static Path videosDir() {
        return FabricLoader.getInstance().getGameDir().resolve("videos");
    }

    public static void toggle(MinecraftClient mc) {
        if (recording) {
            stop();
        } else {
            start(mc);
        }
    }

    public static void start(MinecraftClient mc) {
        if (recording) return;
        final Path file;
        try {
            Files.createDirectories(videosDir());
            String name = "minecraft_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".mp4";
            file = videosDir().resolve(name);
        } catch (IOException e) {
            Toast.show("Nie można zapisać nagrania", "Brak dostępu do folderu videos", 0xE03C3C, 4000);
            return;
        }

        Framebuffer fb = mc.getFramebuffer();
        final int w = fb.textureWidth;
        final int h = fb.textureHeight;
        int outW = w;
        int outH = h;
        if (outW > Config.maxWidth) {
            outH = Math.round(outH * (Config.maxWidth / (float) outW));
            outW = Config.maxWidth;
        }
        final int finalW = Math.max(16, outW & ~1);
        final int finalH = Math.max(16, outH & ~1);
        final int useFps = Config.fps;

        BlockingQueue<Slot> f = new ArrayBlockingQueue<>(SLOTS);
        BlockingQueue<Slot> q = new ArrayBlockingQueue<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) f.add(new Slot(w, h));

        final long t0 = System.nanoTime() + START_TOAST_MS * 1_000_000L;
        fps = useFps;
        srcW = w;
        srcH = h;
        free = f;
        full = q;
        captureStartNs = t0;
        nextCaptureNs = t0;
        recording = true;

        worker = new Thread(() -> encodeLoop(mc, file, q, f, w, h, finalW, finalH, useFps), "Reelcraft-Encoder");
        worker.start();

        Toast.show("Nagrywanie włączone", "Prawy Alt = zatrzymaj", 0xE03C3C, START_TOAST_MS);
    }

    public static void stop() {
        if (!recording) return;
        recording = false;
        Toast.show("Nagrywanie wyłączone", "Zapisywanie pliku...", 0xE0A030, 2500);
    }

    public static void stopAndWait() {
        recording = false;
        Thread w = worker;
        if (w != null) {
            try {
                w.join();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Wywolywane z watku renderowania po narysowaniu kazdej klatki. */
    public static void onFrameRendered(MinecraftClient mc) {
        if (!recording) return;

        long now = System.nanoTime();
        if (now < captureStartNs || now < nextCaptureNs) return;
        long step = 1_000_000_000L / fps;
        nextCaptureNs += step;
        if (nextCaptureNs < now) nextCaptureNs = now + step;

        Framebuffer fb = mc.getFramebuffer();
        if (fb.textureWidth != srcW || fb.textureHeight != srcH) return; // okno zmienilo rozmiar

        Slot s = free.poll();
        if (s == null) return; // koder nie nadaza - pomijamy klatke (czas w wideo zostaje poprawny)

        try {
            s.buf.clear();
            GlStateManager._bindTexture(fb.getColorAttachment());
            GlStateManager._getTexImage(GL11.GL_TEXTURE_2D, 0, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE,
                    MemoryUtil.memAddress(s.buf));
            s.timeNs = now;
            full.offer(s);
        } catch (Throwable t) {
            recording = false;
            Toast.show("Błąd nagrywania", t.getClass().getSimpleName(), 0xE03C3C, 4000);
        }
    }

    private static FFmpegFrameRecorder newRecorder(Path file, int w, int h, int fps, boolean gpu) throws Exception {
        FFmpegFrameRecorder r = new FFmpegFrameRecorder(file.toFile(), w, h, 0);
        r.setFormat("mp4");
        r.setFrameRate(fps);
        r.setGopSize(fps * 2);
        r.setPixelFormat(avutil.AV_PIX_FMT_YUV420P);
        if (gpu) {
            r.setVideoCodecName("h264_nvenc");
            r.setVideoBitrate(14_000_000);
            r.setVideoOption("preset", "p4");
        } else {
            r.setVideoCodec(avcodec.AV_CODEC_ID_H264);
            r.setVideoOption("preset", "veryfast");
            r.setVideoOption("crf", "20");
        }
        r.start();
        return r;
    }

    /** Tekstura z OpenGL jest "do gory nogami" - odwracamy wiersze w miejscu. */
    private static void flipRows(ByteBuffer buf, int w, int h) {
        int stride = w * 4;
        byte[] a = new byte[stride];
        byte[] b = new byte[stride];
        for (int y = 0; y < h / 2; y++) {
            int top = y * stride;
            int bottom = (h - 1 - y) * stride;
            buf.get(top, a, 0, stride);
            buf.get(bottom, b, 0, stride);
            buf.put(top, b, 0, stride);
            buf.put(bottom, a, 0, stride);
        }
    }

    private static void encodeLoop(MinecraftClient mc, Path file, BlockingQueue<Slot> q, BlockingQueue<Slot> f,
                                   int w, int h, int outW, int outH, int fps) {
        String error = null;
        FFmpegFrameRecorder rec = null;
        try {
            try {
                rec = newRecorder(file, outW, outH, fps, true);   // karta NVIDIA, jesli dziala
            } catch (Throwable gpuFail) {
                rec = newRecorder(file, outW, outH, fps, false);  // w przeciwnym razie procesor (x264)
            }

            long firstNs = -1;
            long lastUs = -1;
            while (true) {
                Slot s = q.poll(100, TimeUnit.MILLISECONDS);
                if (s == null) {
                    if (!recording) break;
                    continue;
                }
                if (firstNs < 0) firstNs = s.timeNs;
                long us = (s.timeNs - firstNs) / 1000L;
                if (us > lastUs) {
                    flipRows(s.buf, w, h);
                    s.buf.clear();
                    rec.setTimestamp(us);
                    rec.record(s.frame, avutil.AV_PIX_FMT_BGRA);
                    lastUs = us;
                }
                f.offer(s);
            }
            rec.stop();
            rec.release();
        } catch (Throwable t) {
            error = t.toString();
            try {
                if (rec != null) rec.release();
            } catch (Throwable ignored) {
            }
        }

        final String err = error;
        mc.execute(() -> {
            if (err != null) {
                Toast.show("Błąd kodowania", err.length() > 40 ? err.substring(0, 40) : err, 0xE03C3C, 5000);
            } else {
                Toast.show("Nagranie zapisane", file.getFileName().toString(), 0x4CAF50, 4000);
                Text link = Text.literal(file.toString()).setStyle(Style.EMPTY
                        .withUnderline(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, file.toString())));
                mc.inGameHud.getChatHud().addMessage(Text.literal("[Reelcraft] Zapisano: ").append(link));
            }
        });
    }
}
