package io.github.jonatasperaza.outrider.core;

/** Measures how many chunks per second the server gets done, averaged over the last few seconds. */
final class Pace {
    private static final long WINDOW_MILLIS = 1000;

    private double perSecond;
    private int finished;
    private long windowStart = Long.MIN_VALUE;

    void finishedOne() {
        finished++;
    }

    double chunksPerSecond(long now) {
        if (windowStart == Long.MIN_VALUE) {
            windowStart = now;
        }
        long elapsed = now - windowStart;
        if (elapsed >= WINDOW_MILLIS) {
            perSecond = (perSecond + finished * 1000.0 / elapsed) / 2;
            finished = 0;
            windowStart = now;
        }
        return perSecond;
    }
}
