package io.github.jonatasperaza.outrider.core;

/** Tunable numbers. {@link #defaults()} documents the starting point for each one. */
public record Settings(
        int startingLimit,
        int maxLimit,
        double speedUpBelowMillis,
        double slowDownAboveMillis,
        double freezeMillis,
        long freezePauseMillis,
        double heapPauseAbove,
        double heapResumeBelow,
        int maxUnsavedChunks,
        double travelSpeed,
        double lookAheadSeconds,
        int corridorHalfWidth,
        int idleRadius,
        int minIdleLimit,
        int maxIdleLimit,
        double idleBelowMillis) {

    public Settings withIdleRadius(int chunks) {
        return new Settings(startingLimit, maxLimit, speedUpBelowMillis, slowDownAboveMillis, freezeMillis,
                freezePauseMillis, heapPauseAbove, heapResumeBelow, maxUnsavedChunks, travelSpeed, lookAheadSeconds,
                corridorHalfWidth, chunks, minIdleLimit, maxIdleLimit, idleBelowMillis);
    }

    public static Settings defaults() {
        return new Settings(2, 32, 35, 45, 1000, 10_000, 0.85, 0.75, 64, 4, 30, 4, 32, 4, 16, 30);
    }
}
