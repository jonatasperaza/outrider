package io.github.jonatasperaza.outrider.core;

import io.github.jonatasperaza.outrider.core.Status.Brake;

/** Decides how many chunks may be in flight. Grows by one per second, halves when ticks get long, stops on trouble. */
final class Throttle {
    private static final long STEP_MILLIS = 1000;

    private final Settings settings;
    private int limit;
    private long nextStep = Long.MIN_VALUE;
    private long frozenUntil = Long.MIN_VALUE;
    private boolean heapFull;
    private Brake brake = Brake.NONE;

    Throttle(Settings settings) {
        this.settings = settings;
        this.limit = settings.startingLimit();
    }

    int limit(ServerView server) {
        long now = server.timeMillis();
        if (server.worstTickMillis() > settings.freezeMillis()) {
            frozenUntil = now + settings.freezePauseMillis();
            limit = settings.startingLimit();
        }
        heapFull = server.heapAfterGc() > (heapFull ? settings.heapResumeBelow() : settings.heapPauseAbove());
        if (heapFull || now < frozenUntil) {
            brake = heapFull ? Brake.MEMORY : Brake.FREEZE;
            return 0;
        }
        if (server.unsavedChunks() > settings.maxUnsavedChunks()) {
            brake = Brake.DISK;
            return 0;
        }
        brake = server.averageTickMillis() > settings.slowDownAboveMillis() ? Brake.LONG_TICKS : Brake.NONE;
        if (now >= nextStep) {
            nextStep = now + STEP_MILLIS;
            step(server.averageTickMillis());
        }
        return limit;
    }

    Brake brake() {
        return brake;
    }

    private void step(double tickMillis) {
        if (tickMillis > settings.slowDownAboveMillis()) {
            limit /= 2;
        } else if (tickMillis < settings.speedUpBelowMillis()) {
            limit = Math.min(limit + 1, settings.maxLimit());
        }
    }
}
