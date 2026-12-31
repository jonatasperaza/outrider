package io.github.jonatasperaza.outrider.core;

import java.util.List;

/**
 * What Outrider needs to know about the server on each tick.
 *
 * @param timeMillis         monotonic clock
 * @param averageTickMillis  average tick over the last few seconds
 * @param worstTickMillis    slowest tick since the previous call
 * @param heapAfterGc        share of the heap still in use after the last collection, 0 to 1
 * @param unsavedChunks      chunks waiting to be written to disk
 */
public record ServerView(long timeMillis, double averageTickMillis, double worstTickMillis, double heapAfterGc,
                         int unsavedChunks, List<PlayerView> players) {
    public ServerView {
        players = List.copyOf(players);
    }
}
