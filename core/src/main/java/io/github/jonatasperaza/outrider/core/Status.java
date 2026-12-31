package io.github.jonatasperaza.outrider.core;

/**
 * @param limit    chunks allowed in flight right now
 * @param finished chunks reported as finished since the start
 * @param fullViewShare how much of their travel time players had every chunk in view, from 0 to 1. NaN before any trip
 */
public record Status(Brake brake, int limit, int inFlight, long finished, int travellers, double fullViewShare) {
    /** What holds it back. {@link #VIEW} means that somebody still waits for a chunk within their view. */
    public enum Brake { NONE, LONG_TICKS, VIEW, DISK, FREEZE, MEMORY }
}
