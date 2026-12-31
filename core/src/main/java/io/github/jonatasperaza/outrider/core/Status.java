package io.github.jonatasperaza.outrider.core;

/**
 * @param limit    chunks allowed in flight right now
 * @param finished chunks reported as finished since the start
 */
public record Status(Brake brake, int limit, int inFlight, long finished, int travellers) {
    /** Why the limit is not growing. */
    public enum Brake { NONE, LONG_TICKS, FREEZE, MEMORY }
}
