package io.github.jonatasperaza.outrider.core;

/**
 * Where a player is likely to leave for, judged by where they have been looking lately. Close to zero for someone who
 * looks around or down, close to one for someone who keeps facing the same way.
 */
final class Heading {
    private static final double MEMORY_MILLIS = 30_000;

    private double x;
    private double z;
    private long lastTime;
    private boolean started;

    void follow(PlayerView player, long now) {
        double weight = started ? 1 - Math.exp((lastTime - now) / MEMORY_MILLIS) : 0;
        x += (player.lookX() - x) * weight;
        z += (player.lookZ() - z) * weight;
        lastTime = now;
        started = true;
    }

    double x() {
        return x;
    }

    double z() {
        return z;
    }
}
