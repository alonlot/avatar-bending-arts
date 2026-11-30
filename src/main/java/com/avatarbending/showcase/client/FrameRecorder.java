package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Grabs the finished frame (the main render target, after the whole frame was drawn and before it
 * is blitted to the window) with the vanilla screenshot path and writes it as a PNG on worker
 * threads. The render thread only does the pixel read; a full queue makes it wait (backpressure).
 */
final class FrameRecorder {
    /** One captured frame's timing, for meta.json. */
    record Frame(int index, long tick, float partial, long wallMs, int[] casterBox) {}

    private final Path dir;
    private final List<Frame> frames = new ArrayList<>();
    private final AtomicInteger written = new AtomicInteger();
    private final AtomicReference<Throwable> failure = new AtomicReference<>();
    private final long startNanos = System.nanoTime();
    private long grabNanos;
    private int width;
    private int height;

    private static final ThreadPoolExecutor WRITERS = new ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(48), r -> {
                Thread t = new Thread(r, "showcase-png-writer");
                t.setDaemon(true);
                return t;
            }, new ThreadPoolExecutor.CallerRunsPolicy());

    FrameRecorder(Path dir) throws IOException {
        this.dir = dir;
        if (Files.isDirectory(dir)) {
            try (var old = Files.list(dir)) {
                for (Path p : (Iterable<Path>) old::iterator) {
                    String n = p.getFileName().toString();
                    if (n.startsWith("frame_") || n.equals("meta.json")) Files.delete(p);
                }
            }
        }
        Files.createDirectories(dir);
    }

    /** Render thread, at the end of a frame. */
    void capture(long tick, float partial) {
        long t0 = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        width = image.getWidth();
        height = image.getHeight();
        int index = frames.size();
        frames.add(new Frame(index, tick, partial, (t0 - startNanos) / 1_000_000L,
                ShowcaseCamera.casterBox(partial, width, height)));
        grabNanos += System.nanoTime() - t0;
        Path file = dir.resolve(String.format("frame_%05d.png", index));
        WRITERS.execute(() -> {
            try (image) {
                image.writeToFile(file);
                written.incrementAndGet();
            } catch (Throwable e) {
                failure.compareAndSet(null, e);
            }
        });
    }

    /** Waits until every frame of this take is on disk. */
    void flush() throws IOException {
        long deadline = System.currentTimeMillis() + 120_000;
        while (written.get() + (failure.get() == null ? 0 : 1) < frames.size()) {
            if (failure.get() != null) break;
            if (System.currentTimeMillis() > deadline) throw new IOException("timed out writing frames to " + dir);
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("interrupted", e);
            }
        }
        if (failure.get() != null) throw new IOException("writing a frame failed", failure.get());
    }

    List<Frame> frames() { return frames; }

    Path dir() { return dir; }

    int width() { return width; }

    int height() { return height; }

    double grabMsPerFrame() { return frames.isEmpty() ? 0 : grabNanos / 1e6 / frames.size(); }

    static void log(String msg, Object... args) { AvatarBending.LOGGER.info("[showcase] " + msg, args); }
}
