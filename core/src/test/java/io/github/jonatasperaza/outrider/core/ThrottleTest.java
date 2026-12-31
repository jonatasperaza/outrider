package io.github.jonatasperaza.outrider.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Someone is always travelling here, so the number of chunks in flight shows the limit. */
class ThrottleTest {
    private final Simulation server = new Simulation();

    @BeforeEach
    void someoneTravels() {
        server.player(20, 0);
        server.tickMillis = 40;
        server.run(8);
    }

    @Test
    void startsWithTwoChunksInFlight() {
        assertEquals(2, server.inFlight());
    }

    @Test
    void addsOneChunkPerSecondWhileTicksAreShort() {
        server.tickMillis = 20;
        server.run(5);
        assertEquals(7, server.inFlight());
    }

    /** With 32, chunks the game wanted for the player's view waited behind ours and showed up late. */
    @Test
    void neverPassesTheMaximum() {
        server.tickMillis = 20;
        server.run(60);
        assertEquals(16, server.inFlight());
    }

    @Test
    void stopsAskingWhenTicksGetLong() {
        server.tickMillis = 48;
        server.run(3);
        int before = server.requested.size();
        server.generatorSpeed = 1000;
        server.run(5);
        assertEquals(before, server.requested.size());
    }

    @Test
    void halvesTheLimitWhenTicksGetLong() {
        server.tickMillis = 20;
        server.run(14);
        assertEquals(16, server.inFlight());
        server.tickMillis = 48;
        server.run(1);
        server.tickMillis = 40;
        server.generatorSpeed = 1000;
        server.run(0.05);
        server.generatorSpeed = 0;
        server.run(0.5);
        assertEquals(8, server.inFlight());
    }

    @Test
    void pausesTenSecondsAfterAFreeze() {
        server.worstTickMillis = 3000;
        server.run(0.05);
        server.worstTickMillis = 20;
        server.generatorSpeed = 1000;
        int before = server.requested.size();
        server.run(9);
        assertEquals(before, server.requested.size());
        server.run(3);
        assertTrue(server.requested.size() > before);
    }

    /** With thousands of chunks left to write, the server froze for up to 43 seconds on a slow disk. */
    @Test
    void waitsForTheDiskToCatchUp() {
        server.generatorSpeed = 1000;
        server.unsavedChunks = 500;
        int before = server.requested.size();
        server.run(20);
        assertEquals(before, server.requested.size());
        server.unsavedChunks = 10;
        server.run(3);
        assertTrue(server.requested.size() > before);
    }

    @Test
    void ignoresAFewUnsavedChunks() {
        server.unsavedChunks = 40;
        server.tickMillis = 20;
        server.run(5);
        assertEquals(7, server.inFlight());
    }

    /** Busy modpacks hiccup like this on their own. */
    @Test
    void ignoresShortHiccups() {
        server.worstTickMillis = 400;
        server.run(1);
        assertEquals(2, server.inFlight());
        assertEquals(Status.Brake.NONE, server.outrider.status().brake());
    }

    @Test
    void waitsForMemoryToDropWellBelowThePausePoint() {
        server.heap = 0.9;
        server.run(1);
        server.generatorSpeed = 1000;
        int before = server.requested.size();
        server.heap = 0.8;
        server.run(5);
        assertEquals(before, server.requested.size());
        server.heap = 0.7;
        server.run(2);
        assertTrue(server.requested.size() > before);
    }
}
